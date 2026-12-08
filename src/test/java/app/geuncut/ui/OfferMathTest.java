package app.geuncut.ui;

import app.geuncut.dto.GeOffer;
import app.geuncut.dto.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class OfferMathTest {
	private static GeOffer sell(int filled, long spent) {
		return GeOffer.builder().slot(1).itemId(22124).side("sell").state("selling")
				.quantityFilled(filled).quantityTotal(1_097).priceEach(21_500).spent(spent)
				.occurredAt("2026-12-08T10:00:00Z").build();
	}

	private static Position.PositionBuilder position() {
		return Position.builder().id(42).itemId(22124).quantity(1_097).buyPrice(20_065);
	}

	@Test
	public void geTaxIsTwoPercentRoundedDownCappedAndWaivedUnderFifty() {
		assertEquals(0, OfferMath.geTax(49));
		assertEquals(1, OfferMath.geTax(50));
		assertEquals(1, OfferMath.geTax(99));
		assertEquals(420, OfferMath.geTax(21_000));
		assertEquals(5_000_000, OfferMath.geTax(250_000_000));
		assertEquals(5_000_000, OfferMath.geTax(2_147_483_647L));
	}

	@Test
	public void pricePerItemIsWhatWasActuallySpentOverWhatFilled() {
		assertEquals(Long.valueOf(3_058), OfferMath.pricePerItem(sell(2_550, 7_800_000)));
		assertNull("nothing filled yet", OfferMath.pricePerItem(sell(0, 0)));
		assertNull("filled but no coins reported", OfferMath.pricePerItem(sell(10, 0)));
	}

	@Test
	public void madeSoFarPrefersTheBookedRealizedProfit() {
		Position booked = position().soldQty(400L).soldAvgPrice(21_010L).realizedProfit(210_000L).build();
		assertEquals(Long.valueOf(210_000), OfferMath.madeSoFar(sell(500, 10_500_000), booked));
	}

	@Test
	public void madeSoFarFallsBackToTheOffersOwnFillsAfterTax() {
		// 500 filled for 10.5M: 21,000 each, 420 tax each, 20,065 bought at => 515 each => 257,500.
		assertEquals(Long.valueOf(257_500), OfferMath.madeSoFar(sell(500, 10_500_000), position().build()));
		// A sale below the buy price is a loss, and the tax still comes off.
		assertEquals(Long.valueOf(-138_000),
				OfferMath.madeSoFar(sell(100, 1_900_000), position().buyPrice(20_000).build()));
	}

	@Test
	public void madeSoFarIsOmittedWhenItCannotBeWorkedOut() {
		assertNull("no matching position", OfferMath.madeSoFar(sell(500, 10_500_000), null));
		assertNull("nothing sold yet", OfferMath.madeSoFar(sell(0, 0), position().build()));
	}
}
