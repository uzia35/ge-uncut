package app.geuncut.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JLabel;

import app.geuncut.dto.FlipsResponse;
import app.geuncut.dto.PositionsResponse;
import app.geuncut.dto.ScanRequest;
import com.google.gson.Gson;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FlipsPanelRenderTest {
	private static final int PANEL_WIDTH = net.runelite.client.ui.PluginPanel.PANEL_WIDTH;
	private static final LongConsumer noopArchive = id -> {
	};

	private static final String ACTIVE_FLIPS_JSON = "{\"summary\":{\"total_realized\":0,\"today_realized\":0," +
			"\"open_unrealized\":506000,\"open_count\":2,\"flips\":0,\"win_rate\":null,\"avg_roi\":null}," +
			"\"positions\":[{\"id\":42,\"item_id\":22124,\"item_name\":\"Superior dragon bones\",\"quantity\":1097," +
			"\"buy_price\":20065,\"sold_qty\":400,\"sold_avg_price\":21010,\"realized_profit\":210000," +
			"\"unrealized_profit\":506000,\"roi\":2.3,\"phase\":\"sell\",\"sell_reason\":\"target_hit\",\"price_stale\":false," +
			"\"account_hash\":\"acct-a\",\"target_sell_price\":21500,\"alert_price\":21200," +
			"\"horizon_days\":3,\"opened_at\":\"2026-07-17T12:00:00\"}," +
			"{\"id\":43,\"item_id\":2,\"item_name\":\"Cannonball\",\"quantity\":5000,\"buy_price\":180," +
			"\"unrealized_profit\":null,\"roi\":null,\"phase\":\"exit\",\"price_stale\":true," +
			"\"account_hash\":\"acct-b\"}]}";

	private static final String ARCHIVED_JSON = "{\"positions\":[" +
			"{\"id\":7,\"item_id\":231,\"item_name\":\"Snape grass\",\"quantity\":600,\"buy_price\":480,\"opened_at\":\"2026-07-10T12:00:00\"}," +
			"{\"id\":9,\"item_id\":1637,\"item_name\":\"Sapphire ring\",\"quantity\":10,\"buy_price\":900," +
			"\"exit_price\":1100,\"realized_profit\":1780,\"tax_paid\":220,\"opened_at\":\"2026-07-15T09:00:00\",\"closed_at\":\"2026-07-18T10:00:00\"}]," +
			"\"completed\":[{\"id\":11,\"item_id\":22124,\"item_name\":\"Superior dragon bones\",\"quantity\":3200,\"buy_price\":19825," +
			"\"sold_qty\":3200,\"sold_avg_price\":20500,\"realized_profit\":848000,\"tax_paid\":1312000," +
			"\"opened_at\":\"2026-07-20T05:00:00\",\"closed_at\":\"2026-07-20T13:43:00\"}]," +
			"\"margin_checks\":[{\"sell_event_id\":501,\"item_id\":1623,\"item_name\":\"Uncut diamond\",\"buy_price\":2633,\"sell_price\":2633,\"profit\":-52,\"tax\":52,\"occurred_at\":\"2026-07-19T08:00:00\"}]," +
			"\"archived_sells\":[{\"item_id\":1601,\"item_name\":\"Diamond\",\"quantity\":8,\"price_each\":1640,\"occurred_at\":\"2026-07-19T09:00:00+00:00\"}]}";

	private static final String MOVERS_JSON = "{\"risers\":[" +
			"{\"item_id\":1,\"name\":\"Hueycoatl hide vambraces\",\"change_pct\":21.8,\"price\":38213,\"volume_day\":124000}," +
			"{\"item_id\":2,\"name\":\"Watermelon seed\",\"change_pct\":31.6,\"price\":52,\"volume_day\":2400000}]," +
			"\"fallers\":[" +
			"{\"item_id\":3,\"name\":\"Ghorrock teleport (tablet)\",\"change_pct\":-40.3,\"price\":11890,\"volume_day\":8100}]," +
			"\"volume_spikes\":[" +
			"{\"item_id\":4,\"name\":\"Wine of zamorak\",\"change_pct\":2.1,\"price\":1210,\"volume_day\":910000,\"volume_ratio\":4.2}]}";

	private static final String FLIPS_JSON = "{\"flips\":[" +
			"{\"item_id\":1623,\"name\":\"Uncut diamond\",\"buy_price\":2512,\"target_sell_price\":2617," +
			"\"quantity\":10000,\"total_profit\":530000,\"profit_per_item\":53,\"position_cost\":25120000," +
			"\"roi\":2.1,\"roi_per_day\":0.7,\"entry_discount_pct\":4.0,\"strategy\":\"value\",\"members\":false," +
			"\"horizon\":{\"recommended_days\":1,\"finish_by\":\"2026-12-04T15:45:00+00:00\"}," +
			"\"demand_trend\":{\"direction\":\"steady\",\"ratio\":0.8}," +
			"\"buy_fill\":{\"worst_case_hours\":0.23},\"sell_fill\":{\"worst_case_hours\":0.53}}," +
			"{\"item_id\":383,\"name\":\"Marlin\",\"buy_price\":3522,\"target_sell_price\":3927," +
			"\"quantity\":28392,\"total_profit\":9280000,\"profit_per_item\":327,\"position_cost\":100000000," +
			"\"roi\":9.3,\"roi_per_day\":3.1,\"entry_discount_pct\":10.3,\"strategy\":\"standard\",\"members\":true," +
			"\"horizon\":{\"recommended_days\":3}," +
			"\"demand_trend\":{\"direction\":\"rising\",\"ratio\":1.4}," +
			"\"news\":{\"direction\":\"up\",\"confidence\":80}," +
			"\"buy_fill\":{\"worst_case_hours\":108.0},\"sell_fill\":{\"worst_case_hours\":74.4}}" +
			"]}";

	private static ItemIconLoader stubIcons() {
		return new ItemIconLoader(null, null) {
			@Override
			Image sprite(int itemId, Runnable onLoaded) {
				return new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
			}

			@Override
			void load(int itemId, String name, javax.swing.JLabel label, int size) {
			}
		};
	}

	@Test
	public void rendersUnlinkedAndLinkedPanels() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsResponse response = new Gson().fromJson(FLIPS_JSON, FlipsResponse.class);

		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showFlips(response.getFlips(), false);
		BufferedImage unlinked = paint(panel);
		write(unlinked, "panel-unlinked.png");

		panel.showFlips(response.getFlips(), true);
		write(paint(panel), "panel-linked.png");

		assertTrue(countDistinctColors(unlinked) > 8);
	}

	@Test
	public void finderBarCarriesTheOfferTipControls() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsResponse response = new Gson().fromJson(FLIPS_JSON, FlipsResponse.class);
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showFlips(response.getFlips(), true);

		assertNotNull(findLabel(panel, "Show GE price tips"));
		assertNotNull(findLabel(panel,"Offer ± 2%"));
		assertTrue(panel.offerHelperEnabled());
		assertEquals(2, panel.offerAdjustPercent());
		write(paint(panel), "panel-offer-tips.png");

		int[] saves = { 0 };
		panel.setOnOfferSettingsChange(() -> saves[0]++);
		panel.applyOfferSettings(false, 5);
		assertTrue(!panel.offerHelperEnabled());
		assertEquals(5, panel.offerAdjustPercent());
		assertEquals("applying settings must not echo back as a save", 0, saves[0]);
		write(paint(panel), "panel-offer-tips-off.png");

		panel.applyOfferSettings(true, 0);
		assertEquals(0, panel.offerAdjustPercent());
		assertNotNull(findLabel(panel,"No adjustment"));

		panel.applyOfferSettings(true, 13);
		assertEquals("a percentage typed in RuneLite settings must survive, not snap to a preset",
				13, panel.offerAdjustPercent());
		assertNotNull(findLabel(panel,"Offer ± 13%"));

		panel.applyOfferSettings(true, 999);
		assertEquals("out-of-range percentages clamp rather than reaching the offer prompt",
				50, panel.offerAdjustPercent());
		assertNotNull(findLabel(panel,"Offer ± 50%"));
	}

	@Test
	public void finderBarCarriesTheProfitAndMarginBars() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsResponse response = new Gson().fromJson(FLIPS_JSON, FlipsResponse.class);
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showFlips(response.getFlips(), true);

		// Unset by default: the scan's own bar applies, so nothing is sent and the label
		// says so rather than showing a number the panel invented.
		assertNotNull(findLabel(panel, "Default profit bar"));
		assertNotNull(findLabel(panel, "Default margin bar"));
		assertNull(panel.selectedMinProfit());
		assertNull(panel.selectedMinRoi());

		// Both bars explain themselves through a "?" chip, the way the History actions do.
		// The chip has to be visible and carry a tooltip: an earlier layout squeezed it to
		// zero width, which left the two controls with no explanation at all.
		for (String bar : new String[] { "profit", "margin" }) {
			JLabel chip = helpChipFor(panel, bar);
			assertNotNull("no ? chip beside the " + bar + " bar", chip);
			assertNotNull("the " + bar + " chip has no tooltip", chip.getToolTipText());
			assertTrue("the " + bar + " chip rendered at zero width", chip.getPreferredSize().width > 6);
		}
		write(paint(panel), "panel-scan-bars.png");

		// Unlinked: presets only, and the Default entry picks up the real figure the
		// server reports for whichever scan is running.
		panel.applyScanBars(false, null, null, 1_000_000L, 3.0, 0, 0);
		assertNotNull(findLabel(panel, "Default (1.0M gp)"));
		assertNotNull(findLabel(panel, "Default (3%)"));
		assertNull("an unlinked panel has no saved value to fall back on", panel.selectedMinProfit());

		// Linked: the website's saved bars lead the list and are selected, the same way
		// capital already works. This is the logged-in half of matching the website.
		int[] saves = { 0 };
		panel.setOnScanBarsChange(() -> saves[0]++);
		pickScan(panel, 0);
		panel.applyScanBars(true, 750_000L, 1.5, 1_000_000L, 3.0, 0, 0);
		assertNotNull(findLabel(panel, "My profit bar (750k gp)"));
		assertNotNull(findLabel(panel, "My margin bar (1.5%)"));
		assertEquals(Long.valueOf(750_000L), panel.selectedMinProfit());
		assertEquals(Double.valueOf(1.5), panel.selectedMinRoi());
		assertEquals("hydrating from the server must not echo back as a save", 0, saves[0]);
		write(paint(panel), "panel-scan-bars-linked.png");
	}

	@Test
	public void theWebsitesSavedBarsApplyToStandardOnly() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		for (int scan : new int[] { 0, 1, 0, 2 }) {
			pickScan(panel, scan);
			assertNull("the bar of the scan just left is not sent", panel.scanRequest().getMinProfit());
			panel.applyScanBars(true, 250_000L, 1.0, 0L, 0.0, 0, 0);
			assertEquals(scan == 0 ? Long.valueOf(250_000L) : null, panel.selectedMinProfit());
			assertEquals(scan == 0 ? Double.valueOf(1.0) : null, panel.selectedMinRoi());
		}
	}

	private static FlatSelect picker(FlipsPanel panel, String name) throws ReflectiveOperationException {
		java.lang.reflect.Field field = FlipsPanel.class.getDeclaredField(name);
		field.setAccessible(true);
		return (FlatSelect) field.get(panel);
	}

	private static void pickBar(FlipsPanel panel, String name, String label) throws ReflectiveOperationException {
		FlatSelect picker = picker(panel, name);
		java.lang.reflect.Method select = FlatSelect.class.getDeclaredMethod("select", int.class);
		select.setAccessible(true);
		select.invoke(picker, java.util.List.of(picker.getLabelsForTest()).indexOf(label));
	}

	@Test
	public void eachScanKeepsTheBarsPickedForIt() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		pickScan(panel, 0);
		panel.applyScanBars(true, 250_000L, 1.0, 250_000L, 1.0, 0, 0);
		pickBar(panel, "minProfitPicker", "1M+");
		pickBar(panel, "minRoiPicker", "5%+");

		pickScan(panel, 1);
		assertNull(panel.scanRequest().getMinProfit());
		assertNull(panel.scanRequest().getMinRoi());
		pickBar(panel, "minProfitPicker", "100k+");
		panel.applyScanBars(true, 250_000L, 1.0, 100_000L, 0.0, 0, 0);
		assertEquals(Long.valueOf(100_000L), panel.selectedMinProfit());
		assertEquals("a picked bar is not named as the default", "Default profit bar",
				picker(panel, "minProfitPicker").getLabelsForTest()[0]);

		pickScan(panel, 2);
		assertNull(panel.scanRequest().getMinProfit());

		pickScan(panel, 0);
		assertEquals(Long.valueOf(1_000_000L), panel.scanRequest().getMinProfit());
		assertEquals(Double.valueOf(5), panel.scanRequest().getMinRoi());
		pickScan(panel, 1);
		assertEquals(Long.valueOf(100_000L), panel.scanRequest().getMinProfit());
	}

	@Test
	public void aBarFromTheWebsiteAccountIsNotSavedAsAPick() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		pickScan(panel, 0);
		panel.applyScanBars(true, 250_000L, 1.0, 250_000L, 1.0, 0, 0);
		pickBar(panel, "minRoiPicker", "3%+");
		assertEquals(Double.valueOf(3), panel.pickedMinRoi());
		assertEquals(Long.valueOf(250_000L), panel.selectedMinProfit());
		assertNull(panel.pickedMinProfit());
		pickBar(panel, "minRoiPicker", "Default (1%)");
		assertNull(panel.pickedMinRoi());
	}

	@Test
	public void aPickUnderTheLowestBarNamesTheBarInForce() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		pickBar(panel, "minProfitPicker", "Any profit");
		pickBar(panel, "minRoiPicker", "1%+");
		panel.applyScanBars(false, null, null, 20_000L, 3.0, 20_000, 3);
		assertEquals("20k+", picker(panel, "minProfitPicker").selectedLabel());
		assertEquals("3%+", picker(panel, "minRoiPicker").selectedLabel());
		panel.applyScanBars(false, null, null, 20_000L, 1.2, 20_000, 0.5);
		assertEquals("1%+", picker(panel, "minRoiPicker").selectedLabel());
	}

	@Test
	public void savedBarsComeBackOnTheScanTheyWerePickedFor() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		panel.applySavedScanBars("standard", 5_000_000L, 2.5);
		panel.applySavedScanBars("swing", -1, -1);
		panel.applySavedScanBars("value", 100_000L, -1);
		assertEquals(Long.valueOf(100_000L), panel.selectedMinProfit());
		pickScan(panel, 1);
		assertNull(panel.selectedMinProfit());
		pickScan(panel, 0);
		assertEquals(Long.valueOf(5_000_000L), panel.selectedMinProfit());
		assertEquals("5M+", picker(panel, "minProfitPicker").selectedLabel());
		assertEquals("2.5%+", picker(panel, "minRoiPicker").selectedLabel());
	}

	@Test
	public void barsUnderTheLowestAScanAcceptsAreNotOffered() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		panel.applyScanBars(false, null, null, 20_000L, 1.2, 20_000, 1.2);
		assertArrayEquals(new String[] { "Default (20k gp)", "100k+", "250k+", "1M+" },
				picker(panel, "minProfitPicker").getLabelsForTest());
		assertArrayEquals(new String[] { "Default (1.2%)", "3%+", "5%+" },
				picker(panel, "minRoiPicker").getLabelsForTest());
	}

	private static void pickScan(FlipsPanel panel, int index) throws ReflectiveOperationException {
		java.lang.reflect.Field field = FlipsPanel.class.getDeclaredField("scanPicker");
		field.setAccessible(true);
		java.lang.reflect.Method select = FlatSelect.class.getDeclaredMethod("select", int.class);
		select.setAccessible(true);
		select.invoke(field.get(panel), index);
	}

	@Test
	public void aBarChosenInThePanelSurvivesTheNextScan() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);

		// Restored from RuneLite config on startup, exactly as the plugin does it.
		panel.applySavedScanBars("value", 250_000L, 5.0);
		assertEquals(Long.valueOf(250_000L), panel.selectedMinProfit());
		assertEquals(Double.valueOf(5.0), panel.selectedMinRoi());

		// The regression this guards: every scan response calls applyScanBars, and if a
		// linked user's saved value overwrote the choice they just made in the panel, the
		// picker would snap back a second after they touched it.
		panel.applyScanBars(true, 5_000_000L, 0.5, 1_000_000L, 3.0, 0, 0);
		assertEquals(Long.valueOf(250_000L), panel.selectedMinProfit());
		assertEquals(Double.valueOf(5.0), panel.selectedMinRoi());
	}

	@Test
	public void theScanRequestCarriesEveryControlOnTheBar() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.applySavedScanBars("value", 0L, 0.0);

		ScanRequest request = panel.scanRequest();
		assertEquals(panel.selectedScan(), request.getScanType());
		assertEquals(panel.selectedRisk(), request.getRisk());
		assertEquals(panel.selectedCapital(), request.getCapital());
		// Any profit / Any margin, which must reach the API as 0 rather than as unset.
		assertEquals(Long.valueOf(0L), request.getMinProfit());
		assertEquals(Double.valueOf(0.0), request.getMinRoi());
	}

	@Test
	public void onlyHighVolumeShowsTheRiskPicker() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		java.lang.reflect.Field rowField = FlipsPanel.class.getDeclaredField("riskRow");
		rowField.setAccessible(true);
		Component riskRow = (Component) rowField.get(panel);
		assertTrue(riskRow.isVisible());

		pickScan(panel, 0);

		assertEquals("standard", panel.selectedScan());
		assertTrue(!riskRow.isVisible());
		// Still sent: the server needs it to apply Standard's fixed rule to signed-out players.
		assertEquals(panel.selectedRisk(), panel.scanRequest().getRisk());

		pickScan(panel, 1);
		assertEquals("swing", panel.selectedScan());
		assertTrue(!riskRow.isVisible());

		pickScan(panel, 2);
		assertEquals("value", panel.selectedScan());
		assertTrue(riskRow.isVisible());
	}

	@Test
	public void linkPromptSurvivesAccountFilterChanges() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showLinkPrompt();
		paint(panel);
		BufferedImage before = paint(panel);
		write(before, "panel-link-prompt.png");

		panel.renderFlips();
		BufferedImage after = paint(panel);
		assertTrue(pixelsEqual(before, after));
	}

	@Test
	public void rendersEachTab() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsResponse flips = new Gson().fromJson(FLIPS_JSON, FlipsResponse.class);
		PositionsResponse positions = new Gson().fromJson(ACTIVE_FLIPS_JSON, PositionsResponse.class);

		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showFlips(flips.getFlips(), true);
		panel.showActiveFlips(positions);

		java.util.List<app.geuncut.dto.GeOffer> offers = java.util.Arrays.asList(
				app.geuncut.dto.GeOffer.builder().slot(0).itemId(314).side("buy").state("bought")
						.quantityFilled(1000).quantityTotal(1000).priceEach(3).occurredAt("2020-01-01T00:00:00Z").build(),
				app.geuncut.dto.GeOffer.builder().slot(2).itemId(536).side("buy").state("buying")
						.quantityFilled(2550).quantityTotal(7500).priceEach(3100).occurredAt("2020-01-01T00:00:00Z").build());
		java.util.Map<Integer, String> names = new java.util.HashMap<>();
		names.put(314, "Feathers");
		names.put(536, "Dragon bones");
		panel.showOffers(offers, names);
		panel.showHistory(new Gson().fromJson(ARCHIVED_JSON, PositionsResponse.class));
		panel.showMovers(new Gson().fromJson(MOVERS_JSON, app.geuncut.dto.Movers.class));

		for (String tab : new String[] { "finder", "flips", "movers", "history" }) {
			panel.selectTab(tab);
			write(paint(panel), "panel-tab-" + tab + ".png");
		}
		panel.selectTab("flips");
		assertNotNull(findLabel(panel, "Made today"));
		assertNotNull(findLabel(panel, "IN YOUR GE NOW"));
		assertNotNull(findLabel(panel, "Follow your flips on geuncut.app ↗"));
		panel.selectTab("history");
		assertNotNull(findLabel(panel, "Track as a flip"));
		assertNotNull(findLabel(panel, "Not a flip"));
		assertNotNull(findLabel(panel, "Uncut diamond"));
		assertNotNull(findLabel(panel, "Diamond"));
		assertNotNull(findLabel(panel, "Restore"));
		assertNotNull(findLabel(panel, "2,633"));
		assertNotNull("a flip's sold row is the quantity, then its price per item", findLabel(panel, "1,100"));
		assertNotNull(findLabel(panel, "1,640"));
		assertNotNull(findLabel(panel, "+2k"));
		assertNotNull(findLabel(panel, "−52"));
		assertNotNull(findLabel(panel, "Tax paid"));
		assertNotNull(findLabel(panel, "220"));
		assertNotNull(findLabelStarting(panel, "Flipped · "));
		assertNotNull(findLabelStarting(panel, "Regular trade · "));
		assertNull("the separate When and Qty rows are gone", findLabel(panel, "When"));
		assertNotNull(findLabel(panel, "?"));
		panel.selectTab("movers");
		assertNotNull(findLabel(panel, "RISING TODAY"));
		assertNotNull(findLabel(panel, "FALLING TODAY"));
		assertNotNull(findLabel(panel, "TRADING MORE THAN USUAL"));
		assertNotNull(findLabel(panel, "All movers on geuncut.app ↗"));
	}

	@Test
	public void headerFitsLogoNameAndTheLinkControlInThePanelWidth() throws Exception {
		FlipsPanel panel = newPanel();
		for (boolean linked : new boolean[] { false, true }) {
			panel.setLinked(linked);
			paint(panel);
			Component header = findLabel(panel, "GE Uncut").getParent().getParent();
			assertTrue("header needs " + header.getPreferredSize().width + "px",
					header.getPreferredSize().width <= PANEL_WIDTH - 20);
		}
	}

	@Test
	public void summaryRowGrowsToHoldItsRecordLineAtAnyFont() throws Exception {
		FlipsPanel panel = newPanel();
		panel.showActiveFlips(new Gson().fromJson("{\"summary\":{\"total_realized\":21400000,"
				+ "\"today_realized\":638000,\"flips\":80,\"win_rate\":71.0}}", PositionsResponse.class));
		panel.selectTab("flips");
		paint(panel);
		JLabel record = findLabel(panel, "80 flips · 71% won");
		assertNotNull(record);
		JLabel allTime = findLabel(panel, "+21.4M");
		assertNotNull(allTime);
		Component row = record.getParent().getParent();
		assertTrue("record line is clipped: label " + record.getY() + "+" + record.getHeight()
				+ " in column " + record.getParent().getHeight(),
				record.getY() + record.getHeight() <= record.getParent().getHeight());
		assertTrue(row.getHeight() >= record.getParent().getHeight());
		assertTrue(row.getMaximumSize().height >= record.getParent().getPreferredSize().height);
		write(paint(panel), "panel-summary-real.png");
	}

	@Test
	public void emptyGeShowsTheHeadingWithAQuietLine() {
		FlipsPanel panel = newPanel();
		assertNotNull(findLabel(panel, "IN YOUR GE NOW"));
		assertNotNull(findLabel(panel, "Nothing in your GE right now"));
		panel.showOffers(java.util.Collections.singletonList(
				offer(0, 22124, "buy", "buying", 5, 10, 100, 500)),
				java.util.Collections.singletonMap(22124, "Dragon bones"));
		assertNull(findLabel(panel, "Nothing in your GE right now"));
		panel.showOffers(java.util.Collections.emptyList(), java.util.Collections.emptyMap());
		assertNotNull(findLabel(panel, "Nothing in your GE right now"));
	}

	@Test
	public void aRefusedRestoreIsSaidOnTheHistoryTab() {
		FlipsPanel panel = newPanel();
		panel.markFailed("history", "Couldn't restore");
		assertEquals(Theme.DOWN, findLabel(panel, "Couldn't restore").getForeground());
	}

	@Test
	public void rowLabelsUseTheNormalInkColour() {
		FlipsPanel panel = newPanel();
		panel.showFlips(new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips(), true);
		for (String label : new String[] { "Sell at", "After tax, each", "ROI if filled" }) {
			assertEquals(label, Theme.INK, findLabel(panel, label).getForeground());
		}
		assertTrue("the grey sub-lines stay grey",
				!Theme.INK.equals(findLabel(panel, "Recent news").getForeground()));
	}

	@Test
	public void tabsReadMyFlipsFinderMoversHistoryAndOpenOnMyFlips() {
		FlipsPanel panel = newPanel();
		assertEquals("flips", panel.activeTab());
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		int mine = texts.indexOf("My Flips");
		assertTrue(mine >= 0 && mine < texts.indexOf("Finder")
				&& texts.indexOf("Finder") < texts.indexOf("Movers")
				&& texts.indexOf("Movers") < texts.indexOf("History"));
	}

	private static FlipsPanel newPanel() {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		return new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
	}

	private static app.geuncut.dto.GeOffer offer(int slot, int itemId, String side, String state,
			int filled, int total, long price, long spent) {
		return app.geuncut.dto.GeOffer.builder().slot(slot).itemId(itemId).side(side).state(state)
				.quantityFilled(filled).quantityTotal(total).priceEach(price).spent(spent)
				.occurredAt("2020-01-01T00:00:00Z").build();
	}

	@Test
	public void myFlipsShowsOnlyWhatIsInTheGeWithRealPricesAndNoPredictions() throws Exception {
		FlipsPanel panel = newPanel();
		PositionsResponse positions = new Gson().fromJson("{\"summary\":{\"total_realized\":18800000,"
				+ "\"today_realized\":638000,\"open_unrealized\":412000,\"flips\":57,\"win_rate\":81.4,\"avg_roi\":4.2},"
				+ "\"positions\":[{\"id\":42,\"item_id\":22124,\"item_name\":\"Superior dragon bones\","
				+ "\"account_hash\":\"mine\",\"quantity\":1097,\"buy_price\":20065,\"sold_qty\":400,\"sold_avg_price\":21010,"
				+ "\"realized_profit\":210000,\"target_sell_price\":21500,\"opened_at\":\"2026-07-17T12:00:00\"}]}", PositionsResponse.class);
		panel.setLoggedInAccount("mine");
		panel.showActiveFlips(positions);
		java.util.Map<Integer, String> names = new java.util.HashMap<>();
		names.put(536, "Dragon bones");
		names.put(22124, "Superior dragon bones");
		panel.showOffers(java.util.Arrays.asList(
				offer(2, 536, "buy", "buying", 2550, 7500, 3100, 7_800_000),
				offer(1, 22124, "sell", "selling", 500, 1097, 21500, 10_500_000),
				offer(3, 314, "buy", "buying", 0, 100, 3, 0)), names);
		panel.selectTab("flips");
		write(paint(panel), "panel-my-flips.png");

		assertNotNull(findLabel(panel, "Made today"));
		assertNotNull(findLabel(panel, "+638k"));
		assertNotNull(findLabel(panel, "All time"));
		assertNotNull(findLabel(panel, "+18.8M"));
		assertNotNull(findLabel(panel, "57 flips · 81% won"));
		assertNotNull(findLabelStarting(panel, "Slot 2 · Selling · "));
		assertNotNull(findLabelStarting(panel, "Slot 3 · Buying · "));

		// Buy offer: the average actually paid, and the coins spent.
		assertNotNull(findLabel(panel, "2,550 of 7,500"));
		assertNotNull("average paid rounds half up", findLabel(panel, "3,059"));
		assertNotNull(findLabel(panel, "7.8M"));
		// Sell offer: the open position it works off, its own fills and the realized profit.
		assertNotNull(findLabel(panel, "1,097"));
		assertNotNull(findLabel(panel, "20,065"));
		assertNotNull(findLabel(panel, "500 of 1,097"));
		assertNotNull(findLabel(panel, "21,000"));
		assertNotNull(findLabel(panel, "Made so far, after tax"));
		assertNotNull("made so far is this offer's own fills after tax, not the booked profit", findLabel(panel, "+258k"));
		assertNotNull(findLabel(panel, "Not a flip"));
		// An offer with nothing filled yet has no price per item to show.
		assertNotNull(findLabel(panel, "0 of 100"));
		assertNotNull(findLabel(panel, "—"));

		// Facts, not predictions: none of the old active-flip or signal rows.
		for (String gone : new String[] { "Sell target", "Alert at", "Held", "Unrealized profit", "Avg ROI", "SELL",
				"EXIT", "BUY", "DONE", "ACTIVE FLIPS", "WORKING OFFERS", "OPEN PROFIT", "WIN RATE" }) {
			assertNull(gone + " should not appear on My Flips", findLabel(panel, gone));
		}
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertEquals("each working offer shows once", 1, texts.stream().filter("Superior dragon bones"::equals).count());
	}

	@Test
	public void offersAreListedBySlot() {
		FlipsPanel panel = newPanel();
		java.util.Map<Integer, String> names = new java.util.HashMap<>();
		names.put(1, "Third");
		names.put(2, "First");
		panel.showOffers(java.util.Arrays.asList(
				offer(5, 1, "buy", "buying", 1, 10, 100, 100),
				offer(0, 2, "buy", "buying", 1, 10, 100, 100)), names);
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertTrue(texts.indexOf("First") < texts.indexOf("Third"));
	}

	@Test
	public void aSellOfferWithoutBookedSalesWorksOutProfitFromItsOwnFills() {
		FlipsPanel panel = newPanel();
		panel.setLoggedInAccount("mine");
		panel.showActiveFlips(new Gson().fromJson("{\"positions\":[{\"id\":1,\"item_id\":22124,\"item_name\":\"Superior dragon bones\","
				+ "\"account_hash\":\"mine\",\"quantity\":1097,\"buy_price\":20065}]}", PositionsResponse.class));
		panel.showOffers(java.util.Collections.singletonList(
				offer(0, 22124, "sell", "selling", 500, 1097, 21500, 10_500_000)),
				java.util.Collections.singletonMap(22124, "Superior dragon bones"));
		assertNotNull(findLabel(panel, "+258k"));

		// No matching position: the profit row is left out rather than invented.
		panel.showActiveFlips(PositionsResponse.builder().build());
		assertNull(findLabel(panel, "Made so far, after tax"));
		assertNotNull(findLabel(panel, "500 of 1,097"));
	}

	@Test
	public void aSellOfferOnlyMatchesThePositionOnTheSameAccount() {
		FlipsPanel panel = newPanel();
		panel.showActiveFlips(new Gson().fromJson("{\"positions\":[{\"id\":1,\"item_id\":22124,\"item_name\":\"X\","
				+ "\"account_hash\":\"other\",\"quantity\":1097,\"buy_price\":20065}]}", PositionsResponse.class));
		panel.setLoggedInAccount("mine");
		panel.showOffers(java.util.Collections.singletonList(
				offer(0, 22124, "sell", "selling", 500, 1097, 21500, 10_500_000)),
				java.util.Collections.singletonMap(22124, "X"));
		assertNull(findLabel(panel, "Made so far, after tax"));
		assertNull(findLabel(panel, "20,065"));
	}

	private static PositionsResponse positionsFor(String... idsAndAccounts) {
		StringBuilder json = new StringBuilder("{\"positions\":[");
		for (int i = 0; i < idsAndAccounts.length; i += 2) {
			json.append(i > 0 ? "," : "").append("{\"id\":").append(idsAndAccounts[i])
					.append(",\"item_id\":22124,\"item_name\":\"X\",")
					.append(idsAndAccounts[i + 1] == null ? "" : "\"account_hash\":\"" + idsAndAccounts[i + 1] + "\",")
					.append("\"quantity\":1097,\"buy_price\":20065}");
		}
		return new Gson().fromJson(json.append("]}").toString(), PositionsResponse.class);
	}

	private static void sellSlot(FlipsPanel panel) {
		panel.showOffers(java.util.Collections.singletonList(
				offer(0, 22124, "sell", "selling", 500, 1097, 21500, 10_500_000)),
				java.util.Collections.singletonMap(22124, "X"));
	}

	@Test
	public void noPositionRowsWhenLoggedOutOrTheAccountIsUnknown() {
		FlipsPanel panel = newPanel();
		panel.showActiveFlips(positionsFor("1", "mine"));
		sellSlot(panel);
		assertNull("logged out: nothing can be matched", findLabel(panel, "20,065"));
		assertNull(findLabel(panel, "Not a flip"));

		panel.setLoggedInAccount("mine");
		assertNotNull(findLabel(panel, "20,065"));

		panel.showActiveFlips(positionsFor("1", null));
		assertNull("a position with no account hash is not matched", findLabel(panel, "20,065"));
	}

	@Test
	public void twoPositionsInTheSameItemMatchNeither() {
		FlipsPanel panel = newPanel();
		panel.setLoggedInAccount("mine");
		panel.showActiveFlips(positionsFor("1", "mine", "2", "mine"));
		sellSlot(panel);
		assertNull(findLabel(panel, "20,065"));
		assertNull(findLabel(panel, "Made so far, after tax"));
		assertNull(findLabel(panel, "Not a flip"));
		assertNotNull(findLabel(panel, "500 of 1,097"));
	}

	@Test
	public void notFlipOnAMatchedSlotCardCallsBackWithThePositionId() {
		long[] captured = { -1 };
		FlipsPanel panel = new FlipsPanel(() -> {
		}, () -> {
		}, () -> {
		}, () -> {
		}, () -> {
		}, stubIcons(), item -> {
		}, id -> captured[0] = id, noopArchive, noopArchive);
		panel.setLoggedInAccount("mine");
		panel.showActiveFlips(positionsFor("77", "mine"));
		sellSlot(panel);
		JLabel notFlip = findLabel(panel, "Not a flip");
		assertNotNull(notFlip);
		click(notFlip);
		assertEquals(77L, captured[0]);
		assertNotNull("the same ? tip as History", helpChipFor(panel, "profit and win rate"));
	}

	private static boolean effectivelyVisible(Component component) {
		for (Component c = component; c != null; c = c.getParent()) {
			if (!c.isVisible()) {
				return false;
			}
		}
		return true;
	}

	@Test
	public void unlinkedMyFlipsOffersTheLinkPromptAndTheCode() throws Exception {
		FlipsPanel panel = newPanel();
		panel.showFlips(new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips(), false);
		panel.selectTab("flips");
		JLabel prompt = findLabelContaining(panel, "Link your account to track your flips");
		assertNotNull(prompt);
		assertTrue(effectivelyVisible(prompt));
		assertTrue("the zero summary is hidden while unlinked", !effectivelyVisible(findLabel(panel, "Made today")));
		write(paint(panel), "panel-my-flips-unlinked.png");

		panel.showLinkCode("ABCD-1234");
		assertTrue(effectivelyVisible(prompt));
		assertTrue(prompt.getText().contains("ABCD-1234"));
		assertNotNull(findButton(panel, "Open geuncut.app/link"));

		panel.showLinkPrompt();
		assertTrue(prompt.getText().contains("Link your account to track your flips"));
		assertTrue(effectivelyVisible(prompt));

		panel.showFlips(new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips(), true);
		assertTrue("linking hides the prompt", !effectivelyVisible(prompt));
		assertTrue(effectivelyVisible(findLabel(panel, "Made today")));
	}

	@Test
	public void linkButtonOnMyFlipsRunsTheLinkAction() {
		int[] links = { 0 };
		FlipsPanel panel = new FlipsPanel(() -> {
		}, () -> links[0]++, () -> {
		}, () -> {
		}, () -> {
		}, stubIcons(), item -> {
		}, noopArchive, noopArchive, noopArchive);
		panel.showLinkPrompt();
		AbstractButton button = findButton(panel, "Link account");
		assertNotNull(button);
		java.util.List<AbstractButton> all = new java.util.ArrayList<>();
		collectButtons(panel, "Link account", all);
		for (AbstractButton b : all) {
			b.doClick();
		}
		assertEquals("both the Finder and My Flips buttons run it", 2, links[0]);
	}

	private static void collectButtons(Component component, String text, java.util.List<AbstractButton> out) {
		if (component instanceof AbstractButton && text.equals(((AbstractButton) component).getText())) {
			out.add((AbstractButton) component);
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				collectButtons(child, text, out);
			}
		}
	}

	private static JLabel findLabelContaining(Component component, String part) {
		if (component instanceof JLabel && ((JLabel) component).getText() != null
				&& ((JLabel) component).getText().contains(part)) {
			return (JLabel) component;
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				JLabel found = findLabelContaining(child, part);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	@Test
	public void historyKeepsHugeNumbersOnTheirOwnRows() throws Exception {
		FlipsPanel panel = newPanel();
		panel.showHistory(new Gson().fromJson("{\"completed\":[{\"id\":5,\"item_id\":22124,"
				+ "\"item_name\":\"Harmony island teleport (tablet)\",\"quantity\":2147483647,\"buy_price\":2147483647,"
				+ "\"sold_qty\":2147483647,\"sold_avg_price\":2147483647,\"realized_profit\":-9000000000,"
				+ "\"tax_paid\":5000000,\"closed_at\":\"2026-12-08T10:00:00\"}]}", PositionsResponse.class));
		panel.selectTab("history");
		write(paint(panel), "panel-history-huge.png");
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertEquals(1, texts.stream().filter("2,147,483,647 × 2,147,483,647 avg"::equals).count());
		assertEquals(1, texts.stream().filter("2,147,483,647 × 2,147,483,647"::equals).count());
		assertNotNull(findLabel(panel, "−5,000,000"));
		JLabel name = findLabel(panel, "Harmony island teleport (tablet)");
		assertNotNull(name);
		assertEquals("Harmony island teleport (tablet)", name.getToolTipText());
	}

	@Test
	public void finderLeavesOutItemsAlreadyInTheGe() {
		FlipsPanel panel = newPanel();
		FlipsResponse response = new Gson().fromJson(FLIPS_JSON, FlipsResponse.class);
		panel.showFlips(response.getFlips(), true);
		assertNotNull(findLabel(panel, "Marlin"));
		assertNotNull(findLabel(panel, "Uncut diamond"));

		panel.showOffers(java.util.Collections.singletonList(
				offer(0, 383, "buy", "buying", 1, 10, 3522, 3522)),
				java.util.Collections.singletonMap(383, "Marlin"));
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertEquals("Marlin shows only as the working offer, not again in the Finder",
				1, texts.stream().filter("Marlin"::equals).count());
		assertNotNull(findLabel(panel, "Uncut diamond"));

		panel.showOffers(java.util.Arrays.asList(
				offer(0, 383, "buy", "buying", 1, 10, 3522, 3522),
				offer(1, 1623, "sell", "sold", 10, 10, 2500, 25000)),
				java.util.Map.of(383, "Marlin", 1623, "Uncut diamond"));
		assertNotNull(findLabel(panel, "Everything in this scan is already in your GE"));

		panel.showOffers(java.util.Collections.emptyList(), java.util.Collections.emptyMap());
		texts.clear();
		collectAllLabelTexts(panel, texts);
		assertEquals("freeing the slots puts the flip back", 1, texts.stream().filter("Marlin"::equals).count());
		assertNotNull(findLabel(panel, "Uncut diamond"));
	}

	@Test
	public void finderCardShowsFullDetailsWithoutTimingsOrPills() throws Exception {
		FlipsPanel panel = newPanel();
		panel.showFlips(new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips(), true);
		panel.selectTab("finder");
		write(paint(panel), "panel-finder-cards.png");

		assertNotNull(findLabel(panel, "Buy 28,392 at"));
		assertNotNull(findLabel(panel, "3,522"));
		assertNotNull(findLabel(panel, "Sell at"));
		assertNotNull(findLabel(panel, "After tax, each"));
		assertNotNull(findLabel(panel, "+327"));
		assertNotNull(findLabel(panel, "+9.3M"));
		assertNotNull(findLabel(panel, "ROI if filled"));
		assertNotNull(findLabel(panel, "9.3%"));
		assertNotNull(findLabel(panel, "Item details"));
		for (String gone : new String[] { "Time to buy", "Time to sell", "Sell by", "Hold up to",
				"Item details ↗", "Profit" }) {
			assertNull(gone + " was removed from the cards", findLabel(panel, gone));
		}
	}

	@Test
	public void demandIsASymbolRowWithItsMeaningInATooltip() {
		FlipsPanel panel = newPanel();
		panel.showFlips(new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips(), true);
		java.util.List<app.geuncut.dto.Flip> flips = new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips();
		assertEquals("– 0.8×", FlipsPanel.demandText(flips.get(0).getDemandTrend()));
		assertEquals("↑ 1.4×", FlipsPanel.demandText(flips.get(1).getDemandTrend()));
		assertEquals("Trading 0.8× its usual volume (demand steady)", FlipsPanel.demandTip(flips.get(0).getDemandTrend()));
		assertEquals("Trading 1.4× its usual volume (demand rising)", FlipsPanel.demandTip(flips.get(1).getDemandTrend()));
		app.geuncut.dto.DemandTrend falling = new Gson().fromJson("{\"direction\":\"falling\"}", app.geuncut.dto.DemandTrend.class);
		assertEquals("↓", FlipsPanel.demandText(falling));
		assertEquals("↓ 0.7×", FlipsPanel.demandText(new Gson().fromJson("{\"direction\":\"falling\",\"ratio\":0.7}", app.geuncut.dto.DemandTrend.class)));
		assertEquals("– 1.0×", FlipsPanel.demandText(new Gson().fromJson("{\"direction\":\"steady\",\"ratio\":1}", app.geuncut.dto.DemandTrend.class)));
		assertEquals("Demand falling", FlipsPanel.demandTip(falling));
		assertNull(FlipsPanel.demandText(null));
		assertNull(FlipsPanel.demandText(new Gson().fromJson("{\"direction\":\"unknown\"}", app.geuncut.dto.DemandTrend.class)));

		assertNotNull(findLabel(panel, "Demand"));
		assertEquals(Theme.INK, findLabel(panel, "Demand").getForeground());
		JLabel rising = findLabel(panel, "↑ 1.4×");
		assertNotNull(rising);
		assertEquals(Theme.UP, rising.getForeground());
		assertEquals("Trading 1.4× its usual volume (demand rising)", rising.getToolTipText());
	}

	private static final int[] ITEM_OPENS = { 0 };

	private static FlipsPanel panelWithNews(String newsJson, java.util.List<String> opened) {
		ITEM_OPENS[0] = 0;
		Runnable noop = () -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), item -> ITEM_OPENS[0]++,
				noopArchive, noopArchive, noopArchive);
		panel.setOnOpenNews(opened::add);
		panel.showFlips(new Gson().fromJson("{\"flips\":[{\"item_id\":383,\"name\":\"Marlin\",\"buy_price\":1,"
				+ "\"target_sell_price\":2,\"quantity\":1,\"news\":" + newsJson + "}]}", FlipsResponse.class).getFlips(), true);
		return panel;
	}

	private static final String RECEIPT_JSON = "{\"completed\":[{\"id\":5,\"item_id\":849,\"item_name\":\"Willow longbow\","
			+ "\"quantity\":18000,\"buy_price\":21,\"sold_qty\":18000,\"sold_avg_price\":28,\"realized_profit\":135099,"
			+ "\"tax_paid\":43,\"closed_at\":\"2026-12-08T10:00:00\",\"breakdown\":{\"sales\":["
			+ "{\"quantity\":12301,\"price\":19,\"tax_each\":0},{\"quantity\":5656,\"price\":49,\"tax_each\":0},"
			+ "{\"quantity\":43,\"price\":53,\"tax_each\":1}],\"buys\":[{\"quantity\":18000,\"price\":21}],"
			+ "\"tax_free_reason\":\"under_50\"}},"
			+ "{\"id\":6,\"item_id\":1623,\"item_name\":\"Uncut diamond\",\"quantity\":100,\"buy_price\":2500,"
			+ "\"sold_qty\":100,\"sold_avg_price\":2700,\"realized_profit\":14600,\"tax_paid\":5400,"
			+ "\"closed_at\":\"2026-12-08T09:00:00\"},"
			+ "{\"id\":7,\"item_id\":1601,\"item_name\":\"Diamond\",\"quantity\":2147483647,\"buy_price\":2147483647,"
			+ "\"sold_qty\":2147483647,\"sold_avg_price\":1000,\"realized_profit\":-9000000000,\"tax_paid\":5000000,"
			+ "\"closed_at\":\"2026-12-08T08:00:00\",\"breakdown\":{\"sales\":[{\"quantity\":2147483647,\"price\":1000,"
			+ "\"tax_each\":20}],\"buys\":[{\"quantity\":2147483647,\"price\":2147483647}]}}]}";

	@Test
	public void flippedHistoryCardsShowTheReceiptAndNotTheRepeatedRows() throws Exception {
		FlipsPanel panel = newPanel();
		panel.showHistory(new Gson().fromJson(RECEIPT_JSON, PositionsResponse.class));
		panel.selectTab("history");
		write(paint(panel), "panel-history-receipt.png");
		assertNotNull(findLabel(panel, "513,142"));
		assertNotNull(findLabel(panel, "12,301 × 19"));
		assertNotNull(findLabel(panel, "−378,000"));
		assertNotNull(findLabel(panel, "17,957 under 50 gp"));
		assertNotNull(findLabel(panel, "GE tax"));
		assertNotNull(helpChipFor(panel, "2% of the sale price"));
		assertNotNull(findLabel(panel, "Made"));
		// The compact fallback card (no breakdown) and the huge loss both render without the old repetition.
		assertNull(findLabel(panel, "Price per item"));
		assertNull(findLabel(panel, "Tax paid"));
		assertNotNull(findLabel(panel, "100 × 2,500"));
		assertNotNull(findLabel(panel, "100 × 2,700 avg"));
		assertNotNull(findLabel(panel, "Not a flip"));
	}

	@Test
	public void aReceiptThatCannotBeBuiltFallsBackToTheOldRowsAndOtherRowsAreUntouched() {
		FlipsPanel panel = newPanel();
		panel.receiptBuilder = position -> {
			if (position.getId() == 5) {
				throw new IllegalStateException("bad breakdown");
			}
			return Receipt.of(position);
		};
		String json = "{\"completed\":[{\"id\":5,\"item_id\":849,\"item_name\":\"Willow longbow\",\"quantity\":18000,"
				+ "\"buy_price\":21,\"sold_qty\":18000,\"sold_avg_price\":28,\"realized_profit\":135099,\"tax_paid\":43,"
				+ "\"closed_at\":\"2026-12-08T10:00:00\"},{\"id\":6,\"item_id\":1623,\"item_name\":\"Uncut diamond\","
				+ "\"quantity\":100,\"buy_price\":2500,\"sold_qty\":100,\"sold_avg_price\":2700,\"realized_profit\":14600,"
				+ "\"tax_paid\":5400,\"closed_at\":\"2026-12-08T09:00:00\"}]}";
		panel.showHistory(new Gson().fromJson(json, PositionsResponse.class));
		assertNotNull("the failing row still renders", findLabel(panel, "Willow longbow"));
		assertNotNull("with the previous rows", findLabel(panel, "Tax paid"));
		assertNotNull(findLabel(panel, "Price per item"));
		java.util.List<JLabel> taxHeadings = new java.util.ArrayList<>();
		collectLabels(panel, "GE tax", taxHeadings);
		assertEquals("only the healthy row has a GE tax receipt line", 1, taxHeadings.size());
		java.util.List<JLabel> made = new java.util.ArrayList<>();
		collectLabels(panel, "Made", made);
		assertEquals("the other row shows its receipt", 1, made.size());
		assertNotNull(findLabel(panel, "100 × 2,500"));
	}

	/** Every number in the panel must be given at least the width it needs, inside its parent. */
	private static void assertNoNumberIsClipped(Component component, java.util.List<String> problems) {
		if (component instanceof JLabel && component.isVisible()) {
			JLabel label = (JLabel) component;
			if (label.getFont().getFamily().equals(Theme.NUM_SMALL.getFamily()) && label.getText() != null
					&& !label.getText().isEmpty() && label.getParent() != null) {
				if (label.getWidth() < label.getPreferredSize().width
						|| label.getX() + label.getWidth() > label.getParent().getWidth()) {
					problems.add(label.getText() + " got " + label.getWidth() + " needs " + label.getPreferredSize().width);
				}
			}
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				assertNoNumberIsClipped(child, problems);
			}
		}
	}

	@Test
	public void longNumbersAreNeverClippedOnAnyTab() throws Exception {
		FlipsPanel panel = newPanel();
		panel.setLoggedInAccount("mine");
		panel.showActiveFlips(new Gson().fromJson("{\"summary\":{\"total_realized\":2147483647000,\"today_realized\":-2147483647,"
				+ "\"flips\":99999,\"win_rate\":71.0},\"positions\":[{\"id\":1,\"item_id\":22124,\"item_name\":\"Superior dragon bones\","
				+ "\"account_hash\":\"mine\",\"quantity\":2147483647,\"buy_price\":2147483647}]}", PositionsResponse.class));
		panel.showOffers(java.util.Arrays.asList(
				offer(0, 22124, "sell", "selling", 2147483647, 2147483647, 2147483647L, 4_000_000_000_000L),
				offer(1, 536, "buy", "buying", 2147483647, 2147483647, 2147483647L, 4_000_000_000_000L)),
				java.util.Map.of(22124, "Superior dragon bones", 536, "Dragon bones"));
		panel.showFlips(new Gson().fromJson("{\"flips\":[{\"item_id\":1623,\"name\":\"Uncut diamond with a very long name\","
				+ "\"buy_price\":2147483647,\"target_sell_price\":2147483647,\"quantity\":2147483647,"
				+ "\"total_profit\":2147483647000,\"profit_per_item\":2147483647,\"roi_per_day\":1234.5,"
				+ "\"demand_trend\":{\"direction\":\"rising\",\"ratio\":1234.5}}]}", FlipsResponse.class).getFlips(), true);
		panel.showHistory(new Gson().fromJson(RECEIPT_JSON.replace("12301", "2147483647")
				.replace("\"quantity\":18000,\"price\":21", "\"quantity\":2147483647,\"price\":2147483647"),
				PositionsResponse.class));
		panel.showMovers(new Gson().fromJson(MOVERS_JSON, app.geuncut.dto.Movers.class));
		java.util.List<String> problems = new java.util.ArrayList<>();
		for (String tab : new String[] { "flips", "finder", "movers", "history" }) {
			panel.selectTab(tab);
			paint(panel);
			assertNoNumberIsClipped(panel, problems);
		}
		assertTrue("clipped numbers: " + problems, problems.isEmpty());
	}

	@Test
	public void newsWithASlugIsALinkThatOpensTheArticle() {
		java.util.List<String> opened = new java.util.ArrayList<>();
		FlipsPanel panel = panelWithNews("{\"direction\":\"up\",\"confidence\":80,\"article_slug\":\"marlin-boost\"}", opened);
		JLabel link = findLabel(panel, "Recent news ↗");
		assertNotNull(link);
		assertEquals(java.awt.Cursor.HAND_CURSOR, link.getCursor().getType());
		assertEquals("Read the news on geuncut.app - points up (80% confidence)", link.getToolTipText());
		click(link);
		assertEquals(java.util.Collections.singletonList("marlin-boost"), opened);
		assertEquals("a news click must not also open the item page", 0, ITEM_OPENS[0]);
	}

	@Test
	public void newsHeadlineIsOneLineAndLinksWhenItHasASlug() {
		java.util.List<String> opened = new java.util.ArrayList<>();
		FlipsPanel panel = panelWithNews("{\"direction\":\"up\",\"article_slug\":\"marlin-boost\","
				+ "\"article_title\":\"Marlin demand up\"}", opened);
		JLabel link = findLabel(panel, "News: Marlin demand up ↗");
		assertNotNull(link);
		assertEquals("<html>Marlin demand up<br>Read it on geuncut.app</html>", link.getToolTipText());
		assertEquals(java.awt.Cursor.HAND_CURSOR, link.getCursor().getType());
		click(link);
		assertEquals(java.util.Collections.singletonList("marlin-boost"), opened);
		assertEquals(0, ITEM_OPENS[0]);
	}

	@Test
	public void newsHeadlineWithoutASlugIsNotClickable() {
		java.util.List<String> opened = new java.util.ArrayList<>();
		FlipsPanel panel = panelWithNews("{\"article_title\":\"Marlin <demand> & more\"}", opened);
		JLabel plain = findLabel(panel, "News: Marlin <demand> & more");
		assertNotNull(plain);
		assertEquals("<html>Marlin &lt;demand&gt; &amp; more</html>", plain.getToolTipText());
		click(plain);
		assertTrue(opened.isEmpty());
		assertEquals(0, ITEM_OPENS[0]);
	}

	@Test
	public void newsArrowIsKeptAndTheTitleIsCutInsteadOfIt() {
		java.awt.FontMetrics metrics = new JLabel().getFontMetrics(Theme.SMALL);
		app.geuncut.dto.NewsSignal news = app.geuncut.dto.NewsSignal.builder()
				.articleSlug("s").articleTitle("A fairly long headline about prices").build();
		String full = "News: A fairly long headline about prices ↗";
		assertEquals(full, FlipsPanel.newsText(news, metrics.stringWidth(full), metrics));
		int tight = metrics.stringWidth(full) - 1;
		String cut = FlipsPanel.newsText(news, tight, metrics);
		assertTrue(cut, cut.endsWith("… ↗") && cut.startsWith("News: A fairly"));
		assertTrue(metrics.stringWidth(cut) <= tight);
		String tiny = FlipsPanel.newsText(news, 30, metrics);
		assertTrue("the arrow survives even a very narrow line: " + tiny, tiny.endsWith("↗"));
		app.geuncut.dto.NewsSignal noLink = app.geuncut.dto.NewsSignal.builder()
				.articleTitle("A fairly long headline about prices").build();
		assertEquals("no slug: no arrow, the label ellipsizes", "News: A fairly long headline about prices",
				FlipsPanel.newsText(noLink, 30, metrics));
		assertEquals("Recent news ↗", FlipsPanel.newsText(
				app.geuncut.dto.NewsSignal.builder().articleSlug("s").articleTitle("  ").build(), 200, metrics));
		assertEquals("Recent news", FlipsPanel.newsText(app.geuncut.dto.NewsSignal.builder().build(), 200, metrics));
	}

	@Test
	public void newsWithoutASlugStaysPlainText() {
		java.util.List<String> opened = new java.util.ArrayList<>();
		FlipsPanel panel = panelWithNews("{\"direction\":\"down\",\"confidence\":60}", opened);
		assertNull(findLabel(panel, "Recent news ↗"));
		JLabel plain = findLabel(panel, "Recent news");
		assertNotNull(plain);
		assertEquals("Recent news: points down (60% confidence)", plain.getToolTipText());
		click(plain);
		assertTrue(opened.isEmpty());
		assertEquals(0, ITEM_OPENS[0]);
	}

	@Test
	public void newsTooltipCopesWithMissingConfidence() {
		FlipsPanel panel = panelWithNews("{\"direction\":\"up\",\"confidence\":null,\"article_slug\":\"x\"}",
				new java.util.ArrayList<>());
		assertEquals("Read the news on geuncut.app - points up", findLabel(panel, "Recent news ↗").getToolTipText());
		FlipsPanel bare = panelWithNews("{\"article_slug\":\"x\"}", new java.util.ArrayList<>());
		assertEquals("Read the news on geuncut.app", findLabel(bare, "Recent news ↗").getToolTipText());
	}

	@Test
	public void finderCardsNoLongerSayMembersAndOnlyNewsGetsAGreyLine() {
		FlipsPanel panel = newPanel();
		panel.showFlips(new Gson().fromJson(FLIPS_JSON, FlipsResponse.class).getFlips(), true);
		for (String gone : new String[] { "Members", "Free-to-play" }) {
			assertNull(findLabelContaining(panel, gone));
		}
		assertNull(findLabelContaining(panel, "demand"));
		JLabel news = findLabel(panel, "Recent news");
		assertNotNull("Marlin has news", news);
		assertEquals("Recent news: points up (80% confidence)", news.getToolTipText());
		java.util.List<JLabel> all = new java.util.ArrayList<>();
		collectLabels(panel, "Recent news", all);
		assertEquals("only the flip with news shows the line", 1, all.size());
	}

	@Test
	public void finderSettingsStartFoldedAndOpenOnTap() throws Exception {
		FlipsPanel panel = newPanel();
		java.lang.reflect.Field bodyField = FlipsPanel.class.getDeclaredField("settingsBody");
		bodyField.setAccessible(true);
		Component body = (Component) bodyField.get(panel);
		assertTrue("settings must start collapsed", !body.isVisible());
		assertNotNull("the folded row names the scan and capital", findLabel(panel, "High Volume · 1M"));

		click(findLabel(panel, "Settings"));
		assertTrue(body.isVisible());
		assertNotNull(findLabel(panel, "Show GE price tips"));
		click(findLabel(panel, "Settings"));
		assertTrue(!body.isVisible());

		panel.applyCapital(true, 100_000_000L, null, 1);
		assertNotNull(findLabel(panel, "High Volume · 100M"));
	}

	@Test
	public void capitalStopsAtTheMostTheScanPutsInOneFlip() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		panel.applyCapital(true, 100_000_000L, 10_000_000L, 1);
		assertEquals(java.util.List.of("My capital (10M gp)", "1M gp", "10M gp"), capitalChoices(panel));
		assertNotNull(findLabel(panel, "High Volume · 10M"));
		assertNull("the saved capital is still what is asked for", panel.selectedCapital());

		panel.applyCapital(true, 5_000_000L, 2_000_000L, 1);
		assertEquals(java.util.List.of("My capital (2M gp)", "1M gp", "2M gp"), capitalChoices(panel));

		panel.applyCapital(false, null, null, 1);
		assertEquals(java.util.List.of("1M gp", "10M gp", "50M gp", "100M gp"), capitalChoices(panel));
		assertEquals(Long.valueOf(1_000_000L), panel.selectedCapital());
	}

	@Test
	public void capitalStopsAtAllTheFlipsAScanSplitsItOver() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		pickScan(panel, 1);
		panel.applyCapital(true, 100_000_000L, 6_250_000L, 8);
		assertNotNull(findLabel(panel, "Swing · 50M"));
		assertEquals(java.util.List.of("My capital (50M gp)", "1M gp", "10M gp", "50M gp"), capitalChoices(panel));
		assertEquals("Swing plans 8 flips at once. More than 50M gp gives the same list.",
				capitalPicker(panel).getToolTipText());
	}

	private static FlatSelect capitalPicker(FlipsPanel panel) throws ReflectiveOperationException {
		java.lang.reflect.Field field = FlipsPanel.class.getDeclaredField("capitalPicker");
		field.setAccessible(true);
		return (FlatSelect) field.get(panel);
	}

	private static java.util.List<String> capitalChoices(FlipsPanel panel) throws ReflectiveOperationException {
		return java.util.List.of(capitalPicker(panel).getLabelsForTest());
	}

	private static void pickCapital(FlipsPanel panel, int index) throws ReflectiveOperationException {
		java.lang.reflect.Method select = FlatSelect.class.getDeclaredMethod("select", int.class);
		select.setAccessible(true);
		select.invoke(capitalPicker(panel), index);
	}

	@Test
	public void aPickedCapitalSurvivesAScanWithALowerLimit() throws ReflectiveOperationException {
		FlipsPanel panel = newPanel();
		panel.applyCapital(false, null, null, 1);
		pickCapital(panel, 3);
		panel.applyCapital(false, null, 10_000_000L, 1);
		assertNotNull(findLabel(panel, "High Volume · 10M"));
		panel.applyCapital(false, null, null, 1);
		assertNotNull(findLabel(panel, "High Volume · 100M"));
		assertEquals(Long.valueOf(100_000_000L), panel.selectedCapital());
	}

	@Test
	public void aSavedProfitBarThatIsNoLongerAPresetIsKept() {
		FlipsPanel panel = newPanel();
		panel.applySavedScanBars("value", 5_000_000L, -1);
		panel.applyScanBars(true, 250_000L, 1.0, 250_000L, 1.0, 0, 0);
		assertEquals(Long.valueOf(5_000_000L), panel.selectedMinProfit());
	}

	@Test
	public void capitalReadsShortInTheFoldedRow() {
		assertEquals("100M", FlipsPanel.capitalShort("100M gp"));
		assertEquals("100M", FlipsPanel.capitalShort("My capital (100M gp)"));
		assertEquals("750k", FlipsPanel.capitalShort("My capital (750k gp)"));
	}

	@Test
	public void offerStateReadsSlotWhatItIsDoingAndHowLong() {
		app.geuncut.dto.GeOffer selling = offer(1, 1, "sell", "selling", 1, 2, 3, 3);
		assertEquals("Slot 2 · Selling · 34m", FlipsPanel.offerStateText(selling, 2_040L));
		assertEquals("Slot 2 · Selling", FlipsPanel.offerStateText(selling, null));
		assertEquals("Slot 1 · Buying · 5s", FlipsPanel.offerStateText(offer(0, 1, "buy", "buying", 1, 2, 3, 3), 5L));
		assertEquals("Slot 1 · Bought", FlipsPanel.offerStateText(offer(0, 1, "buy", "bought", 2, 2, 3, 3), null));
		assertEquals("Slot 1 · Sold", FlipsPanel.offerStateText(offer(0, 1, "sell", "sold", 2, 2, 3, 3), null));
		assertEquals("Slot 1 · Cancelled", FlipsPanel.offerStateText(offer(0, 1, "buy", "cancelled_buy", 1, 2, 3, 3), null));
		assertEquals("Slot 1 · Cancelled", FlipsPanel.offerStateText(offer(0, 1, "sell", "cancelled_sell", 1, 2, 3, 3), null));
		assertEquals("1h 1m", FlipsPanel.formatAge(3_700));
		assertEquals("1d 1h", FlipsPanel.formatAge(90_000));
	}

	@Test
	public void notFlipOnACompletedHistoryCardCallsBackWithItsPositionId() {
		long[] captured = { -1 };
		FlipsPanel panel = new FlipsPanel(() -> {
		}, () -> {
		}, () -> {
		}, () -> {
		}, () -> {
		}, stubIcons(), item -> {
		}, id -> captured[0] = id, noopArchive, noopArchive);
		panel.showHistory(new Gson().fromJson(ARCHIVED_JSON, PositionsResponse.class));
		JLabel notFlip = findLabel(panel, "Not a flip");
		assertNotNull(notFlip);
		click(notFlip);
		assertEquals(11L, captured[0]);
	}

	private static void click(JLabel label) {
		MouseEvent click = new MouseEvent(label, MouseEvent.MOUSE_CLICKED, 0L, 0, 1, 1, 1, false);
		for (MouseListener listener : label.getMouseListeners()) {
			listener.mouseClicked(click);
		}
	}

	private static JLabel findLabelStarting(Component component, String prefix) {
		if (component instanceof JLabel && ((JLabel) component).getText() != null
				&& ((JLabel) component).getText().startsWith(prefix)) {
			return (JLabel) component;
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				JLabel found = findLabelStarting(child, prefix);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	@Test
	public void historySortsNewestFirstAcrossCardTypes() {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showHistory(new Gson().fromJson(ARCHIVED_JSON, PositionsResponse.class));
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		int done = texts.indexOf("Superior dragon bones");
		int sell = texts.indexOf("Diamond");
		int pair = texts.indexOf("Uncut diamond");
		int flip = texts.indexOf("Sapphire ring");
		int buy = texts.indexOf("Snape grass");
		assertTrue(done >= 0 && sell > done && pair > sell && flip > pair && buy > flip);
	}

	@Test
	public void historySplitsByAccountWhenTwoAreLinked() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showHistory(PositionsResponse.builder()
				.archivedSells(java.util.Arrays.asList(
						app.geuncut.dto.ArchivedSell.builder().accountHash("bbb").itemId(1601)
								.itemName("Bones").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:03:00+00:00").build(),
						app.geuncut.dto.ArchivedSell.builder().accountHash("aaa").itemId(1602)
								.itemName("Feather").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:02:00+00:00").build(),
						// No account tag: must still show, under its own heading.
						app.geuncut.dto.ArchivedSell.builder().itemId(1603)
								.itemName("Rope").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:01:00+00:00").build()))
				.build());

		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertTrue("no per-account headings", texts.contains("ACCOUNT 1"));
		assertTrue(texts.contains("ACCOUNT 2"));
		assertTrue("an untagged trade was dropped from the record",
				texts.contains("NO ACCOUNT RECORDED"));

		// Sorted hashes decide the numbering, so 'aaa' leads regardless of the order
		// the rows arrived in, and every row sits under its own heading.
		assertTrue(texts.indexOf("ACCOUNT 1") < texts.indexOf("Feather"));
		assertTrue(texts.indexOf("Feather") < texts.indexOf("ACCOUNT 2"));
		assertTrue(texts.indexOf("ACCOUNT 2") < texts.indexOf("Bones"));
		assertTrue(texts.indexOf("Bones") < texts.indexOf("NO ACCOUNT RECORDED"));
		assertTrue(texts.indexOf("NO ACCOUNT RECORDED") < texts.indexOf("Rope"));

		panel.selectTab("history");
		write(paint(panel), "panel-history-accounts.png");
	}

	@Test
	public void loggingInNarrowsPastTheFoldCorrectly() {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		java.util.List<app.geuncut.dto.ArchivedSell> sells = new java.util.ArrayList<>();
		// Account 'aaa' alone overruns the ten-card page, so a naive filter that caps
		// before narrowing would show an empty view for the alt.
		for (int i = 0; i < 12; i++) {
			sells.add(app.geuncut.dto.ArchivedSell.builder().accountHash("aaa").itemId(1700 + i)
					.itemName("Main " + i).quantity(1).priceEach(100L)
					.occurredAt("2026-07-19T10:" + String.format("%02d", 30 + i) + ":00+00:00").build());
		}
		sells.add(app.geuncut.dto.ArchivedSell.builder().accountHash("bbb").itemId(1800)
				.itemName("Alt trade").quantity(1).priceEach(100L)
				.occurredAt("2026-07-19T09:00:00+00:00").build());
		panel.showHistory(PositionsResponse.builder().archivedSells(sells).build());

		java.util.List<String> before = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, before);
		assertTrue("the alt's row should be past the fold to begin with",
				!before.contains("Alt trade"));

		panel.setLoggedInAccount("bbb");
		java.util.List<String> after = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, after);
		assertTrue("logging into the alt did not surface its trade", after.contains("Alt trade"));
		assertTrue("logging into the alt still showed the main's trades", !after.contains("Main 0"));
	}

	private static PositionsResponse twoAccountHistory() {
		return PositionsResponse.builder()
				.archivedSells(java.util.Arrays.asList(
						app.geuncut.dto.ArchivedSell.builder().accountHash("aaa").itemId(1601)
								.itemName("Bones").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:03:00+00:00").build(),
						app.geuncut.dto.ArchivedSell.builder().accountHash("bbb").itemId(1602)
								.itemName("Feather").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:02:00+00:00").build()))
				.build();
	}

	@Test
	public void theViewFollowsTheAccountYouLogInto() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showHistory(twoAccountHistory());
		panel.selectTab("history");

		panel.setLoggedInAccount("bbb");
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertTrue("the logged-in account's trade is missing", texts.contains("Feather"));
		assertTrue("the other account's trade should not show", !texts.contains("Bones"));
		// The badge is the only thing saying whose data this is.
		assertTrue("nothing says which account is shown", texts.contains("ACCOUNT 2"));
		assertTrue(!texts.contains("ACCOUNT 1"));
		write(paint(panel), "panel-follows-login.png");

		// Switching characters swings the whole view with it, badge included.
		panel.setLoggedInAccount("aaa");
		texts.clear();
		collectAllLabelTexts(panel, texts);
		assertTrue(texts.contains("Bones"));
		assertTrue(!texts.contains("Feather"));
		assertTrue(texts.contains("ACCOUNT 1"));
		assertTrue(!texts.contains("ACCOUNT 2"));

		// The badge stays put across every tab, so you always know whose data
		// the panel is on.
		for (String tab : new String[] { "finder", "flips", "movers", "history" }) {
			panel.selectTab(tab);
			texts.clear();
			collectAllLabelTexts(panel, texts);
			assertTrue("the badge disappeared on the " + tab + " tab", texts.contains("ACCOUNT 1"));
		}
	}

	@Test
	public void anUntaggedTradeShowsWhicheverAccountIsLoggedIn() {
		// Rows from before fill tagging belong to somebody; hiding them from every
		// account's view would drop them from the record entirely.
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showHistory(PositionsResponse.builder()
				.archivedSells(java.util.Arrays.asList(
						app.geuncut.dto.ArchivedSell.builder().accountHash("bbb").itemId(1601)
								.itemName("Bones").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:03:00+00:00").build(),
						app.geuncut.dto.ArchivedSell.builder().itemId(1603)
								.itemName("Rope").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:01:00+00:00").build()))
				.build());
		panel.setLoggedInAccount("bbb");
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertTrue(texts.contains("Bones"));
		assertTrue("the untagged trade was dropped from the record", texts.contains("Rope"));
	}

	@Test
	public void historyStaysFlatForASingleAccount() {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showHistory(PositionsResponse.builder()
				.archivedSells(java.util.Arrays.asList(
						app.geuncut.dto.ArchivedSell.builder().accountHash("aaa").itemId(1601)
								.itemName("Bones").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:03:00+00:00").build(),
						app.geuncut.dto.ArchivedSell.builder().accountHash("aaa").itemId(1602)
								.itemName("Feather").quantity(1).priceEach(100L)
								.occurredAt("2026-07-19T09:02:00+00:00").build()))
				.build());
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertTrue("one account should not get a heading", !texts.contains("ACCOUNT 1"));
		assertTrue(texts.contains("Bones") && texts.contains("Feather"));
	}

	@Test
	public void historyFoldsPastTenCards() {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		java.util.List<app.geuncut.dto.ArchivedSell> sells = new java.util.ArrayList<>();
		for (int i = 0; i < 12; i++) {
			sells.add(app.geuncut.dto.ArchivedSell.builder()
					.itemId(1601 + i).itemName("Item " + i).quantity(1).priceEach(100L)
					.occurredAt("2026-07-19T09:" + String.format("%02d", i) + ":00+00:00").build());
		}
		panel.showHistory(PositionsResponse.builder().archivedSells(sells).build());
		java.util.List<String> texts = new java.util.ArrayList<>();
		collectAllLabelTexts(panel, texts);
		assertEquals(10, texts.stream().filter(t -> t != null && t.startsWith("Regular trade")).count());
		JLabel more = findLabel(panel, "Show 2 more");
		assertNotNull(more);

		MouseEvent click = new MouseEvent(more, MouseEvent.MOUSE_CLICKED, 0L, 0, 1, 1, 1, false);
		for (MouseListener listener : more.getMouseListeners()) {
			listener.mouseClicked(click);
		}
		texts.clear();
		collectAllLabelTexts(panel, texts);
		assertEquals(12, texts.stream().filter(t -> t != null && t.startsWith("Regular trade")).count());
	}

	@Test
	public void trackPairClickCallsBackWithSellEventId() {
		long[] captured = { -1 };
		LongConsumer capture = id -> captured[0] = id;
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, capture);
		panel.showHistory(new Gson().fromJson(ARCHIVED_JSON, PositionsResponse.class));
		java.util.List<JLabel> tracks = new java.util.ArrayList<>();
		collectLabels(panel, "Restore", tracks);
		assertTrue(tracks.size() >= 2);
		for (JLabel track : tracks) {
			MouseEvent click = new MouseEvent(track, MouseEvent.MOUSE_CLICKED, 0L, 0, 1, 1, 1, false);
			for (MouseListener listener : track.getMouseListeners()) {
				listener.mouseClicked(click);
			}
		}
		assertEquals(501L, captured[0]);
	}

	private static void collectLabels(Component component, String text, java.util.List<JLabel> found) {
		if (component instanceof JLabel && text.equals(((JLabel) component).getText())) {
			found.add((JLabel) component);
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				collectLabels(child, text, found);
			}
		}
	}

	@Test
	public void sparseFlipsPaneStaysAtTheTop() throws Exception {
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, noopArchive, noopArchive);
		panel.showActiveFlips(new Gson().fromJson("{\"summary\":{},\"positions\":[]}", PositionsResponse.class));
		panel.selectTab("flips");
		BufferedImage image = paint(panel);
		write(image, "panel-flips-sparse.png");

		int red = new Color(image.getRGB(image.getWidth() / 2, image.getHeight() - 30)).getRed();
		assertTrue("summary stretched to fill the pane (red=" + red + ")", red < 0x2E);
	}

	@Test
	public void restoreClickCallsBackWithPositionId() {
		long[] captured = { -1 };
		LongConsumer capture = id -> captured[0] = id;
		Runnable noop = () -> {
		};
		IntConsumer noopItem = item -> {
		};
		FlipsPanel panel = new FlipsPanel(noop, noop, noop, noop, noop, stubIcons(), noopItem, noopArchive, capture, noopArchive);
		panel.showHistory(new Gson().fromJson(ARCHIVED_JSON, PositionsResponse.class));
		JLabel restore = findLabel(panel, "Track as a flip");
		assertNotNull(restore);

		MouseEvent click = new MouseEvent(restore, MouseEvent.MOUSE_CLICKED, 0L, 0, 1, 1, 1, false);
		for (MouseListener listener : restore.getMouseListeners()) {
			listener.mouseClicked(click);
		}
		assertEquals(7L, captured[0]);
	}

	private static void collectAllLabelTexts(Component component, java.util.List<String> out) {
		if (component instanceof JLabel) {
			out.add(((JLabel) component).getText());
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				collectAllLabelTexts(child, out);
			}
		}
	}

	private static AbstractButton findButton(Component component, String text) {
		if (component instanceof AbstractButton && text.equals(((AbstractButton) component).getText())) {
			return (AbstractButton) component;
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				AbstractButton found = findButton(child, text);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static JLabel findLabel(Component component, String text) {
		if (component instanceof JLabel && text.equals(((JLabel) component).getText())) {
			return (JLabel) component;
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				JLabel found = findLabel(child, text);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static JLabel helpChipFor(Component component, String word) {
		if (component instanceof JLabel) {
			JLabel label = (JLabel) component;
			String tip = label.getToolTipText();
			if ("?".equals(label.getText()) && tip != null && tip.contains(word)) {
				return label;
			}
		}
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				JLabel found = helpChipFor(child, word);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	private static boolean pixelsEqual(BufferedImage a, BufferedImage b) {
		if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
			return false;
		}
		for (int y = 0; y < a.getHeight(); y++) {
			for (int x = 0; x < a.getWidth(); x++) {
				if (a.getRGB(x, y) != b.getRGB(x, y)) {
					return false;
				}
			}
		}
		return true;
	}

	private static BufferedImage paint(FlipsPanel panel) {
		panel.setSize(PANEL_WIDTH, Math.max(panel.getPreferredSize().height, 400));
		layoutTree(panel);
		panel.setSize(PANEL_WIDTH, Math.max(panel.getPreferredSize().height, 400));
		layoutTree(panel);
		BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
		Graphics2D g2 = image.createGraphics();
		panel.paint(g2);
		g2.dispose();
		return image;
	}

	private static void layoutTree(Component component) {
		component.doLayout();
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				layoutTree(child);
			}
		}
	}

	private static void write(BufferedImage image, String name) throws Exception {
		File out = new File("build/preview/" + name);
		out.getParentFile().mkdirs();
		ImageIO.write(image, "png", out);
	}

	private static int countDistinctColors(BufferedImage image) {
		java.util.Set<Integer> colors = new java.util.HashSet<>();
		for (int y = 0; y < image.getHeight(); y += 7) {
			for (int x = 0; x < image.getWidth(); x += 7) {
				colors.add(image.getRGB(x, y));
			}
		}
		return colors.size();
	}
}
