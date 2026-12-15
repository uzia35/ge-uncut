package app.geuncut.ui;

import java.util.ArrayList;
import java.util.List;

import app.geuncut.dto.Position;
import com.google.gson.Gson;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ReceiptTest {
	private static final String LONGBOW = "{\"id\":1,\"item_id\":849,\"item_name\":\"Willow longbow\",\"quantity\":18000,"
			+ "\"buy_price\":21,\"sold_qty\":18000,\"sold_avg_price\":28,\"realized_profit\":135099,\"tax_paid\":43,"
			+ "\"breakdown\":{\"sales\":[{\"quantity\":43,\"price\":53,\"tax_each\":1},"
			+ "{\"quantity\":12301,\"price\":19,\"tax_each\":0},{\"quantity\":5656,\"price\":49,\"tax_each\":0}],"
			+ "\"buys\":[{\"quantity\":18000,\"price\":21}],\"tax_free_reason\":\"under_50\"}}";

	private static List<String> texts(String json) {
		List<String> out = new ArrayList<>();
		for (Receipt.Line line : Receipt.of(new Gson().fromJson(json, Position.class))) {
			out.add(line.kind + "|" + line.label + "|" + line.value);
		}
		return out;
	}

	@Test
	public void theReceiptListsTheLargestGroupsFirstAndTotalsEachHeading() {
		List<String> lines = texts(LONGBOW);
		assertEquals("HEAD|Sold|513,142", lines.get(0));
		assertEquals("SUB|5,656 × 49|277,144", lines.get(1));
		assertEquals("SUB|12,301 × 19|233,719", lines.get(2));
		assertEquals("SUB|43 × 53|2,279", lines.get(3));
		assertEquals("HEAD|Bought|−378,000", lines.get(4));
		assertEquals("SUB|18,000 × 21|378,000", lines.get(5));
		assertEquals("HEAD|GE tax|−43", lines.get(6));
		assertEquals("SUB|43 × 1 gp|43", lines.get(7));
		assertEquals("SUB|17,957 under 50 gp|0", lines.get(8));
		assertEquals("MADE|Made|+135,099", lines.get(9));
		assertEquals(10, lines.size());
	}

	@Test
	public void aBondShowsItsConversionCostSoTheLinesAddUp() {
		List<String> lines = texts("{\"id\":1,\"item_id\":13190,\"quantity\":1,\"buy_price\":10000000,\"realized_profit\":900000,"
				+ "\"conversion_fee_total\":1100000,\"tax_paid\":0,"
				+ "\"breakdown\":{\"sales\":[{\"quantity\":1,\"price\":12000000,\"tax_each\":0}],"
				+ "\"buys\":[{\"quantity\":1,\"price\":10000000}],\"tax_free_reason\":\"exempt\"}}");
		assertEquals("HEAD|Bond conversion|−1,100,000", lines.get(lines.size() - 2));
		assertEquals("MADE|Made|+900,000", lines.get(lines.size() - 1));
		assertTrue("nothing about bonds on other items", texts(LONGBOW).stream().noneMatch(line -> line.contains("Bond")));
	}

	@Test
	public void theTaxHeadingCarriesTheHelpTip() {
		boolean found = false;
		for (Receipt.Line line : Receipt.of(new Gson().fromJson(LONGBOW, Position.class))) {
			if (line.taxHelp) {
				found = true;
				assertEquals("GE tax", line.label);
			}
		}
		assertTrue(found);
	}

	@Test
	public void aFlipThatPaidNoTaxShowsZeroWithOneCombinedLine() {
		List<String> lines = texts("{\"id\":1,\"quantity\":10,\"buy_price\":5,\"realized_profit\":40,"
				+ "\"breakdown\":{\"sales\":[{\"quantity\":6,\"price\":9,\"tax_each\":0},{\"quantity\":4,\"price\":10,\"tax_each\":0}],"
				+ "\"buys\":[{\"quantity\":10,\"price\":5}],\"tax_free_reason\":\"exempt\"}}");
		assertTrue(lines.contains("HEAD|GE tax|0"));
		assertTrue(lines.contains("SUB|10 tax-free item|0"));
		assertEquals(1, lines.stream().filter(l -> l.contains("tax-free")).count());
		assertEquals(0, lines.stream().filter(l -> l.contains(" gp|")).count());
	}

	@Test
	public void theZeroTaxLineIsLeftOutWhenEveryUnitPaidTax() {
		List<String> lines = texts("{\"id\":1,\"quantity\":10,\"buy_price\":50,\"realized_profit\":1,"
				+ "\"breakdown\":{\"sales\":[{\"quantity\":10,\"price\":100,\"tax_each\":2}],"
				+ "\"buys\":[{\"quantity\":10,\"price\":50}]}}");
		assertTrue(lines.contains("SUB|10 × 2 gp|20"));
		assertEquals(0, lines.stream().filter(l -> l.endsWith("|0")).count());
	}

	@Test
	public void anUnknownReasonStillNamesTheTaxFreeUnits() {
		List<String> lines = texts("{\"id\":1,\"quantity\":3,\"buy_price\":5,\"realized_profit\":1,"
				+ "\"breakdown\":{\"sales\":[{\"quantity\":3,\"price\":9}],\"buys\":[{\"quantity\":3,\"price\":5}]}}");
		assertTrue(lines.contains("SUB|3 tax-free|0"));
	}

	@Test
	public void aLossIsNegativeAndMadeComesFromTheRowsRealizedProfit() {
		List<Receipt.Line> lines = Receipt.of(new Gson().fromJson("{\"id\":1,\"quantity\":3,\"buy_price\":1000,"
				+ "\"realized_profit\":-1100,\"breakdown\":{\"sales\":[{\"quantity\":3,\"price\":600,\"tax_each\":12}],"
				+ "\"buys\":[{\"quantity\":3,\"price\":1000}],\"tax_free_reason\":null}}", Position.class));
		Receipt.Line made = lines.get(lines.size() - 1);
		assertEquals("−1,100", made.value);
		assertEquals(Long.valueOf(-1100), made.amount);
	}

	@Test
	public void withoutABreakdownTheCompactSummaryDoesNotRepeatItself() {
		List<String> lines = texts("{\"id\":1,\"quantity\":18000,\"buy_price\":21,\"sold_qty\":18000,"
				+ "\"sold_avg_price\":28,\"realized_profit\":135099,\"tax_paid\":43}");
		assertEquals(java.util.Arrays.asList("HEAD|Bought|18,000 × 21", "HEAD|Sold|18,000 × 28 avg",
				"HEAD|GE tax|−43", "MADE|Made|+135,099"), lines);
	}

	@Test
	public void compactSummaryUsesTheExitPriceWithoutAvgAndSkipsMissingTax() {
		List<String> lines = texts("{\"id\":1,\"quantity\":10,\"buy_price\":900,\"exit_price\":1100,\"realized_profit\":1780}");
		assertEquals(java.util.Arrays.asList("HEAD|Bought|10 × 900", "HEAD|Sold|10 × 1,100", "MADE|Made|+1,780"), lines);
	}

	@Test
	public void anEmptyBreakdownFallsBackAndMissingProfitReadsDash() {
		List<Receipt.Line> lines = Receipt.of(new Gson().fromJson("{\"id\":1,\"quantity\":2,\"buy_price\":5,\"exit_price\":6,"
				+ "\"breakdown\":{\"sales\":[],\"buys\":[]}}", Position.class));
		assertEquals("Bought", lines.get(0).label);
		assertEquals("—", lines.get(lines.size() - 1).value);
		assertNull(lines.get(lines.size() - 1).amount);
	}
}
