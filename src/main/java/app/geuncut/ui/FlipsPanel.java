package app.geuncut.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;
import java.util.function.UnaryOperator;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import app.geuncut.dto.ArchivedSell;
import app.geuncut.dto.DemandTrend;
import app.geuncut.dto.MarginCheck;
import app.geuncut.dto.Flip;
import app.geuncut.dto.GeOffer;
import app.geuncut.dto.MoverEntry;
import app.geuncut.dto.Movers;
import app.geuncut.dto.Position;
import app.geuncut.dto.PositionsResponse;
import app.geuncut.dto.PositionsSummary;
import app.geuncut.dto.ScanRequest;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.ImageUtil;

@Slf4j
public class FlipsPanel extends PluginPanel {
	/** Builds a flipped card's receipt lines; replaceable so a test can make it fail. */
	java.util.function.Function<Position, List<Receipt.Line>> receiptBuilder = Receipt::of;

	private static final NumberFormat GP = NumberFormat.getIntegerInstance();

	private static final int CONTENT_WIDTH = PANEL_WIDTH - 42;

	private final ItemIconLoader iconLoader;
	private final Runnable onRefresh;
	private final IntConsumer onOpenItem;
	private final LongConsumer onNotFlip;
	private final LongConsumer onRestore;
	private final LongConsumer onTrackPair;

	private final JLabel linkStatus = new JLabel();
	private final JLabel unlinkLink = text("Unlink", Theme.MUTED, Theme.SMALL);
	private final JLabel linkLink = text("Link", Theme.INFO, Theme.SMALL);
	private final JLabel webHint = text("Follow your flips on geuncut.app ↗", Theme.MUTED, Theme.SMALL);
	private final JLabel madeTodayValue = text("0", Theme.WHITE, Theme.NUM_HERO);
	private final JLabel allTimeValue = text("0", Theme.WHITE, Theme.NUM_LG);
	private final JLabel recordLabel = text("", Theme.FAINT, Theme.SMALL);

	private final JPanel moversSection = new JPanel();
	private final JPanel gainersGroup = new JPanel();
	private final JPanel losersGroup = new JPanel();
	private final JPanel spikesGroup = new JPanel();
	private final MoversRotator gainers;
	private final MoversRotator losers;
	private final MoversRotator spikes;

	private final JPanel offersSection = new JPanel();
	private final JPanel offersList = listPanel();
	private List<GeOffer> lastOffers = Collections.emptyList();
	private Map<Integer, String> lastOfferNames = Collections.emptyMap();
	private boolean gameActive = true;
	private final List<Runnable> offerAgeTicks = new ArrayList<>();
	private final javax.swing.Timer offerAgeTimer = new javax.swing.Timer(1_000, event -> {
		for (Runnable tick : offerAgeTicks) {
			tick.run();
		}
	});

	private final JPanel historySection = new JPanel();
	private final JPanel historyList = listPanel();
	private String loggedInAccount;
	private final JLabel accountBadge = text("", Theme.MUTED, Theme.SECTION);
	private static final int HISTORY_PAGE = 10;
	private PositionsResponse historyResponse;
	private int historyVisible = HISTORY_PAGE;
	private java.util.function.Consumer<String> onTabOpen;
	private java.util.function.Consumer<String> onOpenNews = slug -> {
	};
	private final JLabel flipsUpdated = text("", Theme.MUTED, Theme.SMALL);
	private final JLabel historyUpdated = text("", Theme.MUTED, Theme.SMALL);
	private JPanel flipsRefreshRow;
	private JPanel flipsSummary;
	private final JPanel flipsLinkBox = new JPanel();
	private final JLabel flipsPrompt = new JLabel("", SwingConstants.CENTER);
	private final JButton flipsLinkButton = styledButton("Link account");
	private static final String FLIPS_LINK_TEXT = "Link your account to track your flips";

	private final JPanel content = new JPanel(new CardLayout());
	private final Map<String, JLabel> tabButtons = new LinkedHashMap<>();
	private volatile String activeTab = "flips";
	private boolean linked = true;

	private List<Position> lastPositions = Collections.emptyList();

	private final JPanel settingsBody = new JPanel();
	private final JLabel settingsTitle = text("Settings", Theme.INK, Theme.SMALL_BOLD);
	private final JComponent settingsArrow = new JComponent() {
		@Override
		protected void paintComponent(java.awt.Graphics g) {
			java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
			g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setColor(Theme.FAINT);
			int cx = getWidth() / 2;
			int cy = getHeight() / 2;
			int dir = settingsBody.isVisible() ? -1 : 1;
			g2.fillPolygon(new int[] { cx - 4, cx + 4, cx }, new int[] { cy - 2 * dir, cy - 2 * dir, cy + 3 * dir }, 3);
			g2.dispose();
		}
	};
	private final JLabel settingsSummary = text("", Theme.FAINT, Theme.SMALL);
	private final FlatSelect scanPicker = new FlatSelect(
			new String[] { "Standard", "Swing", "High Volume" },
			new String[] { "standard", "swing", "value" }, 2);
	private final FlatSelect riskPicker = new FlatSelect(new String[] { "Conservative", "Balanced", "Aggressive" }, 1);
	// Only High Volume uses the risk level, so its row is hidden elsewhere rather than left as a knob that does nothing.
	// The risk is still sent: on Standard the server applies its fixed rule to signed-out players only when one is.
	private JPanel riskRow;
	private Component riskGap;
	private static final List<Long> CAPITAL_PRESETS = List.of(1_000_000L, 10_000_000L, 50_000_000L, 100_000_000L);

	private final FlatSelect capitalPicker = new FlatSelect(
			CAPITAL_PRESETS.stream().map(FlipsPanel::capitalLabel).toArray(String[]::new),
			CAPITAL_PRESETS.stream().map(String::valueOf).toArray(String[]::new), 0);
	/** The capital asked for (null = the one saved on the website). The picker shows at most the scan's limit. */
	private Long capital = CAPITAL_PRESETS.get(0);
	private boolean capitalTouched;
	private static final String[] MIN_PROFIT_PRESET_LABELS = { "Any profit", "100k+", "250k+", "1M+" };
	private static final String[] MIN_PROFIT_PRESET_VALUES = { "0", "100000", "250000", "1000000" };
	private static final String[] MIN_ROI_PRESET_LABELS = { "Any margin", "1%+", "3%+", "5%+" };
	private static final String[] MIN_ROI_PRESET_VALUES = { "0", "1", "3", "5" };
	private final FlatSelect minProfitPicker = new FlatSelect(
			prepend("Default profit bar", MIN_PROFIT_PRESET_LABELS),
			prepend("", MIN_PROFIT_PRESET_VALUES), 0);
	private final FlatSelect minRoiPicker = new FlatSelect(
			prepend("Default margin bar", MIN_ROI_PRESET_LABELS),
			prepend("", MIN_ROI_PRESET_VALUES), 0);
	/** The bars picked in this panel, by scan. */
	private final Map<String, String> pickedMinProfit = new HashMap<>();
	private final Map<String, String> pickedMinRoi = new HashMap<>();
	private final FlatSelect accountPicker = new FlatSelect(
			new String[] { "All items", "Members", "Free-to-play" },
			new String[] { "all", "members", "f2p" }, 0);
	private static final int[] OFFER_PERCENTS = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 15, 20, 25, 30, 40, 50 };
	private static final String[] OFFER_PERCENT_LABELS = offerPercentLabels();
	private static final String[] OFFER_PERCENT_VALUES = offerPercentValues();
	private final FlatToggle offerHelperToggle = new FlatToggle("Show GE price tips", true);
	private final FlatSelect offerPercentPicker = new FlatSelect(
			OFFER_PERCENT_LABELS, OFFER_PERCENT_VALUES, 2);

	private static String[] offerPercentLabels() {
		String[] labels = new String[OFFER_PERCENTS.length];
		for (int i = 0; i < OFFER_PERCENTS.length; i++) {
			labels[i] = OFFER_PERCENTS[i] == 0 ? "No adjustment" : "Offer ± " + OFFER_PERCENTS[i] + "%";
		}
		return labels;
	}

	private static String[] offerPercentValues() {
		String[] values = new String[OFFER_PERCENTS.length];
		for (int i = 0; i < OFFER_PERCENTS.length; i++) {
			values[i] = Integer.toString(OFFER_PERCENTS[i]);
		}
		return values;
	}
	private Runnable onOfferSettingsChange = () -> {
	};
	private Runnable onScanBarsChange = () -> {
	};
	private final JLabel finderStatus = new JLabel("", SwingConstants.CENTER);
	private final JPanel finderList = listPanel();
	private final JButton linkButton = styledButton("Link account");
	private final JButton upsell = styledButton("Link to unlock members flips");
	private List<Flip> lastFlips = Collections.emptyList();
	private boolean promptShowing;

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(PANEL_WIDTH, super.getPreferredSize().height);
	}

	public FlipsPanel(Runnable onRefresh, Runnable onLink, Runnable onUnlink, Runnable onOpenMovers,
			Runnable onOpenWeb, ItemIconLoader iconLoader, IntConsumer onOpenItem, LongConsumer onNotFlip,
			LongConsumer onRestore, LongConsumer onTrackPair) {
		this.onRefresh = onRefresh;
		this.iconLoader = iconLoader;
		this.onOpenItem = onOpenItem;
		this.onTrackPair = onTrackPair;
		this.onNotFlip = onNotFlip;
		this.onRestore = onRestore;
		gainers = new MoversRotator(Theme.NUM_SMALL, Theme.UP, iconLoader::sprite, onOpenItem);
		losers = new MoversRotator(Theme.NUM_SMALL, Theme.DOWN, iconLoader::sprite, onOpenItem);
		spikes = new MoversRotator(Theme.NUM_SMALL, Theme.MUTED, iconLoader::sprite, onOpenItem,
				entry -> entry.getVolumeRatio() != null
						? String.format("%.1f×", entry.getVolumeRatio())
						: String.format("%+.1f%%", entry.getChangePct()));

		setLayout(new BorderLayout());
		setBackground(Theme.SURFACE);
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setBackground(Theme.SURFACE);

		column.add(buildHeader());
		column.add(strut(10));
		column.add(buildTabBar());
		column.add(strut(10));
		accountBadge.setAlignmentX(Component.LEFT_ALIGNMENT);
		accountBadge.setBorder(BorderFactory.createEmptyBorder(0, 1, 8, 0));
		accountBadge.setVisible(false);
		column.add(accountBadge);

		content.setBackground(Theme.SURFACE);
		content.setAlignmentX(Component.LEFT_ALIGNMENT);
		content.add(topWrap(buildFlipsPane(onOpenWeb)), "flips");
		content.add(topWrap(buildFinderPane(onRefresh)), "finder");
		content.add(topWrap(buildMoversPane(onOpenMovers)), "movers");
		content.add(topWrap(buildHistoryPane()), "history");
		column.add(content);

		upsell.addActionListener(event -> onLink.run());
		flipsLinkButton.addActionListener(event -> onLink.run());
		linkButton.addActionListener(event -> onLink.run());
		unlinkLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		unlinkLink.setVisible(false);
		unlinkLink.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onUnlink.run();
			}
		});
		linkLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		linkLink.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onLink.run();
			}
		});
		scanPicker.setOnChange(() -> {
			// Bring back the new scan's own bars; the answer adds the ones saved to the account.
			setScanBars(false, null, null, null, null, 0, 0);
			syncRiskVisible();
			syncSettingsSummary();
			onRefresh.run();
		});
		riskPicker.setOnChange(onRefresh);
		capitalPicker.setOnChange(() -> {
			capitalTouched = true;
			String picked = capitalPicker.selectedValue();
			capital = picked.isEmpty() ? null : Long.valueOf(picked);
			syncSettingsSummary();
			onRefresh.run();
		});
		minProfitPicker.setOnChange(() -> {
			pickedMinProfit.put(selectedScan(), minProfitPicker.selectedValue());
			onScanBarsChange.run();
			onRefresh.run();
		});
		minRoiPicker.setOnChange(() -> {
			pickedMinRoi.put(selectedScan(), minRoiPicker.selectedValue());
			onScanBarsChange.run();
			onRefresh.run();
		});
		accountPicker.setOnChange(this::renderFlips);
		offerHelperToggle.setOnChange(() -> {
			syncOfferPercentEnabled();
			onOfferSettingsChange.run();
		});
		offerPercentPicker.setOnChange(() -> onOfferSettingsChange.run());
		syncOfferPercentEnabled();

		syncSettingsSummary();
		renderOffers();
		selectTab("flips");
		add(column, BorderLayout.NORTH);
		setLinked(true);
	}


	private JPanel pane() {
		JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setBackground(Theme.SURFACE);
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		return p;
	}

	private JPanel topWrap(JComponent pane) {
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setBackground(Theme.SURFACE);
		wrap.setAlignmentX(Component.LEFT_ALIGNMENT);
		wrap.add(pane, BorderLayout.NORTH);
		return wrap;
	}

	private JPanel buildTabBar() {
		JPanel bar = new JPanel(new GridLayout(1, 0));
		bar.setBackground(Theme.SURFACE);
		bar.setAlignmentX(Component.LEFT_ALIGNMENT);
		bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
		bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
		addTab(bar, "flips", "My Flips");
		addTab(bar, "finder", "Finder");
		addTab(bar, "movers", "Movers");
		addTab(bar, "history", "History");
		return bar;
	}

	private void addTab(JPanel bar, String key, String label) {
		JLabel tab = new JLabel(label, SwingConstants.CENTER);
		tab.setFont(Theme.BODY_BOLD.deriveFont(11f));
		tab.setForeground(Theme.MUTED);
		tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		tab.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				selectTab(key);
			}
		});
		tabButtons.put(key, tab);
		bar.add(tab);
	}

	void selectTab(String key) {
		activeTab = key;
		((CardLayout) content.getLayout()).show(content, key);
		syncAccountBadge();
		for (Map.Entry<String, JLabel> entry : tabButtons.entrySet()) {
			boolean active = entry.getKey().equals(key);
			JLabel tab = entry.getValue();
			tab.setForeground(active ? Theme.INK : Theme.MUTED);
			tab.setBorder(BorderFactory.createCompoundBorder(
					BorderFactory.createMatteBorder(0, 0, active ? 2 : 0, 0, Theme.INK),
					BorderFactory.createEmptyBorder(6, 0, active ? 6 : 8, 0)));
		}
		revalidate();
		repaint();
		if (onTabOpen != null) {
			onTabOpen.accept(key);
		}
	}

	public void setOnOpenNews(java.util.function.Consumer<String> onOpenNews) {
		this.onOpenNews = onOpenNews;
	}

	public void setOnTabOpen(java.util.function.Consumer<String> onTabOpen) {
		this.onTabOpen = onTabOpen;
	}

	public String activeTab() {
		return activeTab;
	}

	private JPanel refreshRow(String tab, JLabel status) {
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setBackground(Theme.SURFACE);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		row.add(status, BorderLayout.WEST);
		row.add(flatButton("↻", () -> {
			markRefreshPending(tab);
			if (onTabOpen != null) {
				onTabOpen.accept(tab);
			}
		}), BorderLayout.EAST);
		return row;
	}

	private JLabel refreshStatus(String tab) {
		return "history".equals(tab) ? historyUpdated : flipsUpdated;
	}

	private void markRefreshPending(String tab) {
		JLabel status = refreshStatus(tab);
		status.setForeground(Theme.MUTED);
		status.setText("Updating…");
	}

	private void markRefreshed(String tab) {
		JLabel status = refreshStatus(tab);
		status.setForeground(Theme.MUTED);
		status.setText("Updated " + java.time.LocalTime.now()
				.format(java.time.format.DateTimeFormatter.ofPattern("h:mm:ss a", java.util.Locale.ENGLISH)));
	}

	public void markRefreshFailed(String tab) {
		markFailed(tab, "Couldn't update");
	}

	/** Says on the tab that something the player asked for did not happen. */
	public void markFailed(String tab, String message) {
		JLabel status = refreshStatus(tab);
		status.setForeground(Theme.DOWN);
		status.setText(message);
	}

	public void clearRefreshStatus(String tab) {
		refreshStatus(tab).setText("");
	}

	private JPanel buildFinderPane(Runnable onRefresh) {
		JPanel pane = pane();
		pane.add(buildSettings(onRefresh));
		pane.add(strut(10));
		upsell.setAlignmentX(Component.LEFT_ALIGNMENT);
		upsell.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
		upsell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		upsell.setVisible(false);
		pane.add(upsell);
		pane.add(strut(10));
		finderStatus.setForeground(Theme.MUTED);
		finderStatus.setFont(Theme.BODY);
		finderStatus.setAlignmentX(Component.LEFT_ALIGNMENT);
		pane.add(finderStatus);
		pane.add(wrapList(finderList));
		return pane;
	}

	/** One collapsed row that names the scan and capital; tapping it opens every finder setting. */
	private JPanel buildSettings(Runnable onRefresh) {
		RoundedPanel box = new RoundedPanel(8, Theme.RAISED, Theme.LINE);
		box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
		box.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel header = new JPanel(new BorderLayout(0, 3));
		header.setOpaque(false);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		header.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
		JPanel topRow = new JPanel(new BorderLayout(8, 0));
		topRow.setOpaque(false);
		JPanel title = new JPanel(new BorderLayout(4, 0));
		title.setOpaque(false);
		title.add(settingsTitle, BorderLayout.WEST);
		settingsArrow.setPreferredSize(new Dimension(10, 10));
		title.add(settingsArrow, BorderLayout.CENTER);
		topRow.add(title, BorderLayout.WEST);
		syncSettingsSummary();
		settingsSummary.setMinimumSize(new Dimension(0, settingsSummary.getPreferredSize().height));
		header.add(settingsSummary, BorderLayout.CENTER);
		JLabel refresh = text("↻", Theme.MUTED, Theme.BODY);
		refresh.setToolTipText("Run the scan again");
		refresh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		refresh.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onRefresh.run();
			}
		});
		topRow.add(refresh, BorderLayout.EAST);
		header.add(topRow, BorderLayout.NORTH);
		header.setMaximumSize(new Dimension(Integer.MAX_VALUE, header.getPreferredSize().height));
		MouseAdapter toggle = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				settingsBody.setVisible(!settingsBody.isVisible());
				syncSettingsSummary();
				revalidate();
				repaint();
			}
		};
		for (Component part : new Component[] { header, topRow, title, settingsTitle, settingsArrow, settingsSummary }) {
			part.addMouseListener(toggle);
			part.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}
		box.add(header);

		settingsBody.setLayout(new BoxLayout(settingsBody, BoxLayout.Y_AXIS));
		settingsBody.setOpaque(false);
		settingsBody.setAlignmentX(Component.LEFT_ALIGNMENT);
		settingsBody.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
		settingsBody.add(buildFinderBar());
		settingsBody.setVisible(false);
		box.add(settingsBody);
		return box;
	}

	private void syncSettingsSummary() {
		settingsArrow.repaint();
		settingsSummary.setText(scanPicker.selectedLabel() + " · " + capitalShort(capitalPicker.selectedLabel()));
	}

	/** "100M gp" reads "100M"; the saved-capital choice "My capital (5M gp)" reads "5M". */
	static String capitalShort(String label) {
		String plain = label.replace(" gp", "");
		if (plain.startsWith("My capital (") && plain.endsWith(")")) {
			plain = plain.substring("My capital (".length(), plain.length() - 1);
		}
		return plain;
	}

	private JPanel buildFlipsPane(Runnable onOpenWeb) {
		JPanel pane = pane();
		flipsRefreshRow = refreshRow("flips", flipsUpdated);
		pane.add(flipsRefreshRow);
		pane.add(strut(6));
		flipsSummary = buildSummary();
		pane.add(flipsSummary);
		flipsLinkBox.setLayout(new BoxLayout(flipsLinkBox, BoxLayout.Y_AXIS));
		flipsLinkBox.setOpaque(false);
		flipsLinkBox.setAlignmentX(Component.LEFT_ALIGNMENT);
		flipsPrompt.setForeground(Theme.MUTED);
		flipsPrompt.setFont(Theme.SMALL);
		flipsPrompt.setAlignmentX(Component.LEFT_ALIGNMENT);
		flipsLinkButton.setAlignmentX(Component.LEFT_ALIGNMENT);
		flipsLinkButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
		flipsLinkButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		flipsLinkBox.add(flipsPrompt);
		flipsLinkBox.add(strut(8));
		flipsLinkBox.add(flipsLinkButton);
		flipsLinkBox.add(strut(4));
		showFlipsPrompt(FLIPS_LINK_TEXT, "Link account");
		pane.add(flipsLinkBox);
		pane.add(strut(14));

		offersSection.setLayout(new BorderLayout());
		offersSection.setBackground(Theme.SURFACE);
		offersSection.setAlignmentX(Component.LEFT_ALIGNMENT);
		offersSection.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
		offersSection.add(sectionHeader("In your GE now"), BorderLayout.NORTH);
		offersSection.add(wrapList(offersList), BorderLayout.CENTER);
		pane.add(offersSection);

		webHint.setAlignmentX(Component.LEFT_ALIGNMENT);
		webHint.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		webHint.setVisible(false);
		webHint.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onOpenWeb.run();
			}
		});
		pane.add(webHint);
		return pane;
	}

	private JPanel buildMoversPane(Runnable onOpenMovers) {
		JPanel pane = pane();
		moversSection.setLayout(new BorderLayout());
		moversSection.setBackground(Theme.SURFACE);
		moversSection.setAlignmentX(Component.LEFT_ALIGNMENT);
		moversSection.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
		buildMoverGroup(gainersGroup, "Rising today", gainers, 0);
		buildMoverGroup(losersGroup, "Falling today", losers, 10);
		buildMoverGroup(spikesGroup, "Trading more than usual", spikes, 10);
		JPanel moversBody = new JPanel();
		moversBody.setLayout(new BoxLayout(moversBody, BoxLayout.Y_AXIS));
		moversBody.setBackground(Theme.SURFACE);
		moversBody.setAlignmentX(Component.LEFT_ALIGNMENT);
		moversBody.add(gainersGroup);
		moversBody.add(losersGroup);
		moversBody.add(spikesGroup);
		JLabel allMovers = text("All movers on geuncut.app ↗", Theme.MUTED, Theme.SMALL);
		allMovers.setAlignmentX(Component.LEFT_ALIGNMENT);
		allMovers.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
		allMovers.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		allMovers.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onOpenMovers.run();
			}
		});
		moversBody.add(allMovers);
		moversSection.add(moversBody, BorderLayout.CENTER);
		pane.add(moversSection);
		return pane;
	}

	private JPanel buildHistoryPane() {
		JPanel pane = pane();
		pane.add(refreshRow("history", historyUpdated));
		pane.add(strut(6));
		historySection.setLayout(new BorderLayout());
		historySection.setBackground(Theme.SURFACE);
		historySection.setAlignmentX(Component.LEFT_ALIGNMENT);
		historySection.add(wrapList(historyList), BorderLayout.CENTER);
		pane.add(historySection);
		return pane;
	}


	public String selectedScan() {
		return scanPicker.selectedValue();
	}

	public String selectedRisk() {
		return riskPicker.selectedValue().toLowerCase(java.util.Locale.ROOT);
	}

	public Long selectedCapital() {
		return capital;
	}

	/**
	 * Offers the same amounts as the website. A scan splits the capital over {@code flipsAtOnce} flips and puts at
	 * most {@code perFlipLimit} in each, so any capital above the two multiplied gives the same list: that is the
	 * last choice.
	 */
	public void applyCapital(boolean linked, Long myCapital, Long perFlipLimit, int flipsAtOnce) {
		boolean mine = linked && myCapital != null && myCapital > 0;
		long limit = perFlipLimit != null && perFlipLimit > 0 ? perFlipLimit * flipsAtOnce : Long.MAX_VALUE;
		Long previous = capital;
		if (!capitalTouched) {
			capital = mine ? null : CAPITAL_PRESETS.get(0);
		} else if (capital == null && !mine) {
			capital = CAPITAL_PRESETS.get(0);
		}
		TreeSet<Long> amounts = new TreeSet<>();
		for (long preset : CAPITAL_PRESETS) {
			amounts.add(Math.min(preset, limit));
		}
		if (capital != null) {
			amounts.add(Math.min(capital, limit));
		}
		String[] labels = amounts.stream().map(FlipsPanel::capitalLabel).toArray(String[]::new);
		String[] values = amounts.stream().map(String::valueOf).toArray(String[]::new);
		if (mine) {
			labels = prepend("My capital (" + capitalLabel(Math.min(myCapital, limit)) + ")", labels);
			values = prepend("", values);
		}
		capitalPicker.setOptions(labels, values, capital == null ? "" : Long.toString(Math.min(capital, limit)));
		syncSettingsSummary();
		capitalPicker.setToolTipText(flipsAtOnce > 1
				? scanPicker.selectedLabel() + " plans " + flipsAtOnce + " flips at once. More than "
						+ capitalLabel(limit) + " gives the same list."
				: limit < Long.MAX_VALUE
				? scanPicker.selectedLabel() + " puts up to " + capitalLabel(limit)
						+ " in each flip. With more gold, run several flips at once."
				: mine ? "My capital is the amount saved in your website settings - edit it on the Flip Finder page"
				: null);
		if (!Objects.equals(capital, previous)) {
			onRefresh.run();
		}
	}

	private static String capitalLabel(long amount) {
		return shortGp(amount).replace(".0", "") + " gp";
	}

	public Long selectedMinProfit() {
		String value = minProfitPicker.selectedValue();
		return value.isEmpty() ? null : Long.valueOf(value);
	}

	public Double selectedMinRoi() {
		String value = minRoiPicker.selectedValue();
		return value.isEmpty() ? null : Double.valueOf(value);
	}

	/** The profit bar picked here for this scan; null on Default and for one that came from the website account. */
	public Long pickedMinProfit() {
		String value = pickedMinProfit.getOrDefault(selectedScan(), "");
		return value.isEmpty() ? null : Long.valueOf(value);
	}

	public Double pickedMinRoi() {
		String value = pickedMinRoi.getOrDefault(selectedScan(), "");
		return value.isEmpty() ? null : Double.valueOf(value);
	}

	public ScanRequest scanRequest() {
		return ScanRequest.builder()
				.scanType(selectedScan())
				.risk(selectedRisk())
				.capital(selectedCapital())
				.minProfit(selectedMinProfit())
				.minRoi(selectedMinRoi())
				.build();
	}

	/** A bar below zero was never picked. */
	public void applySavedScanBars(String scan, long minProfit, double minRoi) {
		if (minProfit >= 0) {
			pickedMinProfit.put(scan, Long.toString(minProfit));
		}
		if (minRoi >= 0) {
			pickedMinRoi.put(scan, trimNum(minRoi));
		}
		setScanBars(false, null, null, null, null, 0, 0);
	}

	/**
	 * Each scan keeps its own bars, as on the website, where the ones saved to the account are for Standard only.
	 * A scan raises anything under its lowest bar to it, so lower presets are not offered.
	 */
	public void applyScanBars(boolean linked, Long myMinProfit, Double myMinRoi,
			Long profitFloor, Double roiFloor, long profitLowest, double roiLowest) {
		if (setScanBars(linked && "standard".equals(selectedScan()), myMinProfit, myMinRoi, profitFloor, roiFloor,
				profitLowest, roiLowest)) {
			onRefresh.run();
		}
	}

	private boolean setScanBars(boolean saved, Long myMinProfit, Double myMinRoi, Long profitFloor, Double roiFloor,
			double profitLowest, double roiLowest) {
		boolean changed = applyBar(minProfitPicker, pickedMinProfit.get(selectedScan()),
				value -> shortGp(Long.parseLong(value)).replace(".0", "") + "+",
				saved && myMinProfit != null && myMinProfit >= 0,
				myMinProfit == null ? "" : "My profit bar (" + barGp(myMinProfit) + ")",
				myMinProfit == null ? "" : Long.toString(myMinProfit),
				"Default profit bar", profitFloor == null ? null : barGp(profitFloor),
				MIN_PROFIT_PRESET_LABELS, MIN_PROFIT_PRESET_VALUES, profitLowest);
		changed |= applyBar(minRoiPicker, pickedMinRoi.get(selectedScan()),
				value -> value + "%+",
				saved && myMinRoi != null && myMinRoi >= 0,
				myMinRoi == null ? "" : "My margin bar (" + trimNum(myMinRoi) + "%)",
				myMinRoi == null ? "" : trimNum(myMinRoi),
				"Default margin bar", roiFloor == null ? null : trimNum(roiFloor) + "%",
				MIN_ROI_PRESET_LABELS, MIN_ROI_PRESET_VALUES, roiLowest);
		return changed;
	}

	private static boolean applyBar(FlatSelect picker, String picked, UnaryOperator<String> pickedLabel,
			boolean mine, String mineLabel, String mineValue, String defaultLabel, String floor,
			String[] presetLabels, String[] presetValues, double lowest) {
		int from = 0;
		while (from < presetValues.length && Double.parseDouble(presetValues[from]) < lowest) {
			from++;
		}
		// With a bar picked, the floor the server reports is that bar and not the default.
		boolean onDefault = picked == null || picked.isEmpty();
		String[] labels = prepend(floor == null || !onDefault ? defaultLabel : "Default (" + floor + ")",
				Arrays.copyOfRange(presetLabels, from, presetLabels.length));
		String[] values = prepend("", Arrays.copyOfRange(presetValues, from, presetValues.length));
		if (mine && indexOf(values, mineValue) < 0) {
			labels = prepend(mineLabel, labels);
			values = prepend(mineValue, values);
		}
		if (picked != null && indexOf(values, picked) < 0) {
			// A pick under the scan's lowest bar is raised to it, so name the bar in force.
			String inForce = Double.parseDouble(picked) < lowest ? trimNum(lowest) : picked;
			int preset = indexOf(presetValues, inForce);
			labels = prepend(preset < 0 ? pickedLabel.apply(inForce) : presetLabels[preset], labels);
			values = prepend(picked, values);
		}
		String previous = picker.selectedValue();
		picker.setOptions(labels, values, picked != null ? picked : (mine ? mineValue : ""));
		picker.setToolTipText(mine
				? "My bar is the value saved in your website settings - edit it on the Flip Finder page"
				: null);
		return !picker.selectedValue().equals(previous);
	}

	private static String barGp(long value) {
		return value == 0 ? "any" : shortGp(value) + " gp";
	}

	private static String[] prepend(String head, String[] rest) {
		String[] combined = new String[rest.length + 1];
		combined[0] = head;
		System.arraycopy(rest, 0, combined, 1, rest.length);
		return combined;
	}

	public void setLinked(boolean linked) {
		this.linked = linked;
		linkStatus.setText(linked
				? "<html><span style='color:" + hex(Theme.LINKED) + "'>&#9679;</span> <span style='color:"
						+ hex(Theme.FAINT) + "'>Linked</span></html>"
				: "<html><span style='color:" + hex(Theme.FAINT) + "'>Not linked</span></html>");
		unlinkLink.setVisible(linked);
		linkLink.setVisible(!linked);
		webHint.setVisible(linked);
		flipsSummary.setVisible(linked);
		flipsLinkBox.setVisible(!linked);
		JLabel historyTab = tabButtons.get("history");
		if (historyTab != null) {
			historyTab.setVisible(linked);
		}
		if (!linked && "history".equals(activeTab)) {
			selectTab("finder");
		}
	}

	public void showOffers(List<GeOffer> offers, Map<Integer, String> itemNames) {
		lastOffers = offers;
		lastOfferNames = itemNames;
		renderOffers();
		renderFlips();
	}

	public void setGameActive(boolean active) {
		if (gameActive == active) {
			return;
		}
		gameActive = active;
		if (active) {
			offerAgeTimer.restart();
		} else {
			offerAgeTimer.stop();
		}
	}

	private void renderOffers() {
		offerAgeTicks.clear();
		offersList.removeAll();
		List<GeOffer> bySlot = new ArrayList<>(lastOffers);
		bySlot.sort(java.util.Comparator.comparingInt(GeOffer::getSlot));
		for (GeOffer offer : bySlot) {
			String name = lastOfferNames.getOrDefault(offer.getItemId(), "Item " + offer.getItemId());
			addCard(offersList, offerCard(offer, name));
		}
		if (bySlot.isEmpty()) {
			JLabel none = text("Nothing in your GE right now", Theme.FAINT, Theme.SMALL);
			none.setAlignmentX(Component.LEFT_ALIGNMENT);
			offersList.add(none);
		}
		revalidate();
		repaint();
	}

	@Override
	public void addNotify() {
		super.addNotify();
		renderOffers();
		offerAgeTimer.start();
	}

	@Override
	public void removeNotify() {
		super.removeNotify();
		offerAgeTimer.stop();
	}

	public void showActiveFlips(PositionsResponse response) {
		markRefreshed("flips");
		PositionsSummary summary = response.getSummary() != null
				? response.getSummary() : PositionsSummary.builder().build();
		setStat(madeTodayValue, summary.getTodayRealized());
		setStat(allTimeValue, summary.getTotalRealized());
		recordLabel.setText(summary.getFlips() + (summary.getFlips() == 1 ? " flip" : " flips")
				+ (summary.getWinRate() != null ? " · " + Math.round(summary.getWinRate()) + "% won" : ""));
		lastPositions = response.getPositions() != null
				? response.getPositions() : Collections.emptyList();
		syncAccountBadge();
		renderOffers();
	}

	/**
	 * The open position this sell offer is working off: same item, same logged-in account, and only when
	 * exactly one fits. Anything less certain shows no position rather than the wrong one.
	 */
	private Position positionFor(GeOffer offer) {
		if (loggedInAccount == null) {
			return null;
		}
		Position match = null;
		for (Position position : lastPositions) {
			if (position.getItemId() == offer.getItemId() && loggedInAccount.equals(position.getAccountHash())) {
				if (match != null) {
					return null;
				}
				match = position;
			}
		}
		return match;
	}

	public void showHistory(PositionsResponse response) {
		historyResponse = response;
		historyVisible = HISTORY_PAGE;
		markRefreshed("history");
		renderHistory();
	}

	private void renderHistory() {
		PositionsResponse response = historyResponse;
		if (response == null) {
			return;
		}
		List<Position> completed = response.getCompleted() != null
				? response.getCompleted() : Collections.emptyList();
		List<Position> positions = response.getPositions() != null
				? response.getPositions() : Collections.emptyList();
		List<MarginCheck> checks = response.getMarginChecks() != null
				? response.getMarginChecks() : Collections.emptyList();
		List<ArchivedSell> sells = response.getArchivedSells() != null
				? response.getArchivedSells() : Collections.emptyList();
		List<HistoryRow> entries = new ArrayList<>();
		for (Position position : completed) {
			entries.add(new HistoryRow(
					position.getClosedAt() != null ? position.getClosedAt() : position.getOpenedAt(),
					position.getAccountHash(), historyCard(position, false)));
		}
		for (Position position : positions) {
			entries.add(new HistoryRow(
					position.getClosedAt() != null ? position.getClosedAt() : position.getOpenedAt(),
					position.getAccountHash(), historyCard(position, true)));
		}
		for (MarginCheck check : checks) {
			entries.add(new HistoryRow(check.getOccurredAt(), check.getAccountHash(), marginCheckCard(check)));
		}
		for (ArchivedSell sale : sells) {
			entries.add(new HistoryRow(sale.getOccurredAt(), sale.getAccountHash(), archivedSellCard(sale)));
		}
		entries.sort((a, b) -> b.when.compareTo(a.when));
		historyList.removeAll();

		List<String> order = accountOrder();
		List<HistoryRow> visible = new ArrayList<>();
		for (HistoryRow row : entries) {
			if (inScope(row.account)) {
				visible.add(row);
			}
		}
		int shown = Math.min(historyVisible, visible.size());

		if (loggedInAccount == null && order.size() > 1) {
			int drawn = 0;
			for (String hash : order) {
				drawn = addHistorySection("Account " + (order.indexOf(hash) + 1), hash, entries, drawn, shown);
			}
			addHistorySection("No account recorded", null, entries, drawn, shown);
		} else {
			for (int i = 0; i < shown; i++) {
				addCard(historyList, visible.get(i).card);
			}
		}

		syncAccountBadge();
		int hidden = visible.size() - shown;
		if (hidden > 0) {
			addCard(historyList, textButton("Show " + hidden + " more", () -> {
				historyVisible += HISTORY_PAGE;
				renderHistory();
			}));
		}
		revalidate();
		repaint();
	}

	public void setLoggedInAccount(String hash) {
		if (java.util.Objects.equals(hash, loggedInAccount)) {
			return;
		}
		loggedInAccount = hash;
		renderOffers();
		renderHistory();
	}

	private boolean inScope(String account) {
		return loggedInAccount == null || account == null || account.equals(loggedInAccount);
	}

	private void syncAccountBadge() {
		String text = null;
		if (loggedInAccount != null) {
			List<String> order = accountOrder();
			int index = order.indexOf(loggedInAccount);
			if (order.size() > 1 && index >= 0) {
				text = "ACCOUNT " + (index + 1);
			}
		}
		accountBadge.setText(text != null ? text : "");
		accountBadge.setVisible(text != null);
	}

	private List<String> accountOrder() {
		java.util.TreeSet<String> seen = new java.util.TreeSet<>();
		for (Position position : lastPositions) {
			if (position.getAccountHash() != null) {
				seen.add(position.getAccountHash());
			}
		}
		PositionsResponse response = historyResponse;
		if (response != null) {
			for (List<Position> group : java.util.Arrays.asList(
					response.getCompleted() != null ? response.getCompleted() : Collections.<Position>emptyList(),
					response.getPositions() != null ? response.getPositions() : Collections.<Position>emptyList())) {
				for (Position position : group) {
					if (position.getAccountHash() != null) {
						seen.add(position.getAccountHash());
					}
				}
			}
			if (response.getMarginChecks() != null) {
				for (MarginCheck check : response.getMarginChecks()) {
					if (check.getAccountHash() != null) {
						seen.add(check.getAccountHash());
					}
				}
			}
			if (response.getArchivedSells() != null) {
				for (ArchivedSell sale : response.getArchivedSells()) {
					if (sale.getAccountHash() != null) {
						seen.add(sale.getAccountHash());
					}
				}
			}
		}
		return new ArrayList<>(seen);
	}

	private int addHistorySection(String label, String hash, List<HistoryRow> entries, int drawn, int cap) {
		boolean any = false;
		for (int i = 0; i < cap && i < entries.size(); i++) {
			HistoryRow row = entries.get(i);
			boolean match = hash == null ? row.account == null : hash.equals(row.account);
			if (!match) {
				continue;
			}
			if (!any) {
				if (historyList.getComponentCount() > 0) {
					historyList.add(Box.createVerticalStrut(10));
				}
				JLabel heading = text(label.toUpperCase(java.util.Locale.ROOT), Theme.MUTED, Theme.SECTION);
				heading.setAlignmentX(Component.LEFT_ALIGNMENT);
				heading.setBorder(BorderFactory.createEmptyBorder(0, 1, 4, 0));
				historyList.add(heading);
				any = true;
			}
			addCard(historyList, row.card);
			drawn++;
		}
		return drawn;
	}

	private static final class HistoryRow {
		private final Instant when;
		private final String account;
		private final RoundedPanel card;

		private HistoryRow(String when, String account, RoundedPanel card) {
			Instant at = parseWhen(when);
			this.when = at != null ? at : Instant.EPOCH;
			this.account = account;
			this.card = card;
		}
	}

	public void clearAccountData() {
		showActiveFlips(PositionsResponse.builder().build());
	}

	public void showMovers(Movers movers) {
		List<MoverEntry> risers = movers != null ? movers.getRisers() : null;
		List<MoverEntry> fallers = movers != null ? movers.getFallers() : null;
		List<MoverEntry> volumeSpikes = movers != null ? movers.getVolumeSpikes() : null;
		gainers.setEntries(risers);
		losers.setEntries(fallers);
		spikes.setEntries(volumeSpikes);
		boolean hasGainers = risers != null && !risers.isEmpty();
		boolean hasLosers = fallers != null && !fallers.isEmpty();
		boolean hasSpikes = volumeSpikes != null && !volumeSpikes.isEmpty();
		gainersGroup.setVisible(hasGainers);
		losersGroup.setVisible(hasLosers);
		spikesGroup.setVisible(hasSpikes);
		moversSection.setVisible(hasGainers || hasLosers || hasSpikes);
		revalidate();
		repaint();
	}

	private void buildMoverGroup(JPanel group, String label, MoversRotator rotator, int topGap) {
		group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
		group.setBackground(Theme.SURFACE);
		group.setAlignmentX(Component.LEFT_ALIGNMENT);
		group.setBorder(BorderFactory.createEmptyBorder(topGap, 0, 0, 0));
		JLabel heading = text(label.toUpperCase(java.util.Locale.ROOT), Theme.FAINT, Theme.SECTION);
		heading.setAlignmentX(Component.LEFT_ALIGNMENT);
		heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
		group.add(heading);
		group.add(rotator);
	}

	public void showFlips(List<Flip> flips, boolean linked) {
		lastFlips = flips != null ? flips : Collections.emptyList();
		promptShowing = false;
		showFlipsPrompt(FLIPS_LINK_TEXT, "Link account");
		setLinked(linked);
		if (flipsRefreshRow != null) {
			flipsRefreshRow.setVisible(linked);
		}
		upsell.setVisible(!linked);
		renderFlips();
	}

	void renderFlips() {
		if (promptShowing) {
			return;
		}
		finderStatus.setText("");
		finderStatus.setVisible(false);
		finderList.removeAll();
		String account = accountPicker.selectedValue();
		java.util.Set<Integer> inGe = new java.util.HashSet<>();
		for (GeOffer offer : lastOffers) {
			inGe.add(offer.getItemId());
		}
		List<Flip> shown = new ArrayList<>();
		int tradable = 0;
		for (Flip flip : lastFlips) {
			if ("members".equals(account) && !Boolean.TRUE.equals(flip.getMembers())) {
				continue;
			}
			if ("f2p".equals(account) && !Boolean.FALSE.equals(flip.getMembers())) {
				continue;
			}
			tradable++;
			if (!inGe.contains(flip.getItemId())) {
				shown.add(flip);
			}
		}
		for (Flip flip : shown) {
			addCard(finderList, finderCard(flip));
		}
		if (shown.isEmpty()) {
			finderStatus.setVisible(true);
			if (lastFlips.isEmpty()) {
				finderStatus.setText("No flips match your settings right now");
			} else if (tradable == 0) {
				finderStatus.setText("No " + ("f2p".equals(account) ? "free-to-play" : "members")
						+ " flips in this scan right now");
			} else {
				finderStatus.setText("Everything in this scan is already in your GE");
			}
		}
		revalidate();
		repaint();
	}

	public void showStatus(String message) {
		promptShowing = true;
		upsell.setVisible(false);
		finderStatus.setVisible(true);
		finderStatus.setText(message);
		finderList.removeAll();
		revalidate();
		repaint();
	}

	private void showFlipsPrompt(String html, String buttonLabel) {
		flipsPrompt.setText(html.startsWith("<html>") ? html : "<html><div style='text-align:center'>" + html + "</div></html>");
		flipsLinkButton.setText(buttonLabel);
	}

	public void showLinkPrompt() {
		promptShowing = true;
		setLinked(false);
		upsell.setVisible(false);
		finderStatus.setVisible(true);
		finderStatus.setText("<html><div style='text-align:center'>Connect your geuncut.app account to see flips and track trades automatically.</div></html>");
		linkButton.setText("Link account");
		showFlipsPrompt(FLIPS_LINK_TEXT, "Link account");
		finderList.removeAll();
		addCard(finderList, linkButton);
		revalidate();
		repaint();
	}

	public void showLinkCode(String code) {
		promptShowing = true;
		upsell.setVisible(false);
		finderStatus.setVisible(true);
		finderStatus.setText("<html><div style='text-align:center'>Go to <b>geuncut.app/link</b> and enter<br>"
				+ "<span style='font-size:16px;letter-spacing:2px'><b>" + code + "</b></span><br>Waiting for you to confirm...</div></html>");
		linkButton.setText("Open geuncut.app/link");
		showFlipsPrompt(finderStatus.getText(), "Open geuncut.app/link");
		finderList.removeAll();
		addCard(finderList, linkButton);
		revalidate();
		repaint();
	}


	private JPanel buildHeader() {
		JPanel header = new JPanel(new BorderLayout());
		header.setBackground(Theme.SURFACE);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel brand = new JPanel(new BorderLayout(8, 0));
		brand.setBackground(Theme.SURFACE);
		BufferedImage emblem = ImageUtil.loadImageResource(FlipsPanel.class, "/geuncut_icon.png");
		JLabel logo = new JLabel(new ImageIcon(ImageUtil.resizeImage(emblem, 20, 20)));
		JLabel name = text("GE Uncut", Theme.WHITE, Theme.BODY_BOLD);
		brand.add(logo, BorderLayout.WEST);
		brand.add(name, BorderLayout.CENTER);

		linkStatus.setFont(Theme.SMALL);
		styleHeaderButton(unlinkLink, Theme.MUTED, Theme.LINE_STRONG);
		styleHeaderButton(linkLink, Theme.INFO, Theme.INFO);
		JPanel status = new JPanel();
		status.setLayout(new BoxLayout(status, BoxLayout.X_AXIS));
		status.setBackground(Theme.SURFACE);
		status.add(linkStatus);
		status.add(Box.createHorizontalStrut(8));
		status.add(unlinkLink);
		status.add(linkLink);
		header.add(brand, BorderLayout.WEST);
		header.add(status, BorderLayout.EAST);
		return header;
	}

	private static void styleHeaderButton(JLabel label, java.awt.Color fg, java.awt.Color border) {
		label.setForeground(fg);
		label.setOpaque(false);
		label.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(border, 1, true),
				BorderFactory.createEmptyBorder(3, 9, 3, 9)));
	}

	private JPanel buildSummary() {
		// Capped at its own current height, not the height it had when built: the record line starts empty.
		JPanel row = new JPanel(new BorderLayout(8, 0)) {
			@Override
			public Dimension getMaximumSize() {
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		row.setBackground(Theme.SURFACE);
		row.setAlignmentX(Component.LEFT_ALIGNMENT);

		JPanel today = new JPanel();
		today.setLayout(new BoxLayout(today, BoxLayout.Y_AXIS));
		today.setOpaque(false);
		addLeft(today, text("Made today", Theme.FAINT, Theme.SMALL));
		addLeft(today, madeTodayValue);
		row.add(today, BorderLayout.WEST);

		JPanel total = new JPanel();
		total.setLayout(new BoxLayout(total, BoxLayout.Y_AXIS));
		total.setOpaque(false);
		for (JComponent part : new JComponent[] { text("All time", Theme.FAINT, Theme.SMALL), allTimeValue, recordLabel }) {
			part.setAlignmentX(Component.RIGHT_ALIGNMENT);
			total.add(part);
		}
		row.add(total, BorderLayout.EAST);
		return row;
	}

	private static JPanel withHelp(JComponent picker, String tip) {
		Pill help = new Pill("?", Theme.MUTED, Theme.soft(Theme.MUTED), null);
		help.setFont(Theme.SMALL_BOLD);
		help.setToolTipText(tip);
		Dimension chip = help.getPreferredSize();
		help.setMinimumSize(chip);
		help.setMaximumSize(chip);
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setOpaque(false);
		row.setAlignmentX(picker.getAlignmentX());
		row.add(picker, BorderLayout.CENTER);
		JPanel chipBox = new JPanel(new GridBagLayout());
		chipBox.setOpaque(false);
		chipBox.add(help);
		row.add(chipBox, BorderLayout.EAST);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, picker.getPreferredSize().height));
		return row;
	}

	private JPanel buildFinderBar() {
		JPanel pickers = new JPanel();
		pickers.setLayout(new BoxLayout(pickers, BoxLayout.Y_AXIS));
		pickers.setOpaque(false);
		pickers.setAlignmentX(Component.LEFT_ALIGNMENT);
		pickers.add(withHelp(scanPicker,
				"Which scan to run. Standard holds out for more profit per flip, Swing buys "
						+ "the dips on items that keep moving up and down and plans to finish within a day and a half, "
						+ "High Volume stacks small margins on items that trade nonstop."));
		pickers.add(Box.createVerticalStrut(7));
		riskRow = withHelp(riskPicker,
				"Conviction against coverage. Conservative shows fewer, stronger setups; "
						+ "Aggressive puts more on the board, weaker ones included.");
		pickers.add(riskRow);
		riskGap = Box.createVerticalStrut(7);
		pickers.add(riskGap);
		syncRiskVisible();
		pickers.add(withHelp(capitalPicker,
				"The gold each suggestion is sized to, capped by the item's buy limit. Swing plans 8 flips "
						+ "at once, each at the largest size we test that fits: 250k, 1.25M or 6.25M. "
						+ "Under 2M, each gets an eighth of your gold."));
		pickers.add(Box.createVerticalStrut(7));
		pickers.add(withHelp(minProfitPicker,
				"The smallest total profit a flip has to make, after tax, to be listed. "
						+ "Each scan keeps its own. Default is that scan's usual bar, or on Standard the one saved to your account."));
		pickers.add(Box.createVerticalStrut(7));
		pickers.add(withHelp(minRoiPicker,
				"The same filter by percentage: the after-tax return on your buy price. "
						+ "It catches thin margins at any size, where the profit bar only catches small ones."));
		pickers.add(Box.createVerticalStrut(7));
		pickers.add(withHelp(accountPicker,
				"Limit the scan to items your account can trade. Free-to-play hides members items."));
		pickers.add(Box.createVerticalStrut(7));
		pickers.add(withHelp(offerHelperToggle,
				"Shows the item's live buy and sell price in the offer prompt, with how recently each last traded - click a price to enter it."));
		pickers.add(Box.createVerticalStrut(7));
		pickers.add(withHelp(offerPercentPicker,
				"Also offer this far above and below our price, so you can take a faster fill "
						+ "or hold out for a better one."));
		return pickers;
	}

	private boolean riskApplies() {
		return "value".equals(selectedScan());
	}

	private void syncRiskVisible() {
		if (riskRow == null) {
			return;
		}
		boolean show = riskApplies();
		riskRow.setVisible(show);
		riskGap.setVisible(show);
	}

	private void syncOfferPercentEnabled() {
		offerPercentPicker.setVisible(offerHelperEnabled());
	}

	public boolean offerHelperEnabled() {
		return offerHelperToggle.isOn();
	}

	public int offerAdjustPercent() {
		try {
			return Integer.parseInt(offerPercentPicker.selectedValue());
		} catch (NumberFormatException ignored) {
			return 0;
		}
	}

	public void setOnOfferSettingsChange(Runnable listener) {
		this.onOfferSettingsChange = listener;
	}

	public void setOnScanBarsChange(Runnable listener) {
		this.onScanBarsChange = listener;
	}

	public void applyOfferSettings(boolean enabled, int percent) {
		offerHelperToggle.set(enabled);
		int clamped = Math.max(OFFER_PERCENTS[0],
				Math.min(OFFER_PERCENTS[OFFER_PERCENTS.length - 1], percent));
		String[] labels = OFFER_PERCENT_LABELS;
		String[] values = OFFER_PERCENT_VALUES;
		String desired = Integer.toString(clamped);
		if (indexOf(values, desired) < 0) {
			labels = withPercentOption(OFFER_PERCENT_LABELS, "Offer ± " + clamped + "%", clamped);
			values = withPercentOption(OFFER_PERCENT_VALUES, desired, clamped);
		}
		offerPercentPicker.setOptions(labels, values, desired);
		syncOfferPercentEnabled();
	}

	private static int indexOf(String[] values, String wanted) {
		for (int i = 0; i < values.length; i++) {
			if (values[i].equals(wanted)) {
				return i;
			}
		}
		return -1;
	}

	private static String[] withPercentOption(String[] existing, String entry, int percent) {
		String[] merged = new String[existing.length + 1];
		int at = 0;
		while (at < OFFER_PERCENTS.length && OFFER_PERCENTS[at] < percent) {
			at++;
		}
		System.arraycopy(existing, 0, merged, 0, at);
		merged[at] = entry;
		System.arraycopy(existing, at, merged, at + 1, existing.length - at);
		return merged;
	}

	private RoundedPanel flatButton(String glyph, Runnable onClick) {
		RoundedPanel button = new RoundedPanel(7, Theme.RAISED, Theme.LINE);
		button.setLayout(new BorderLayout());
		button.setBorder(BorderFactory.createEmptyBorder(5, 11, 5, 11));
		JLabel label = new JLabel(glyph, SwingConstants.CENTER);
		label.setForeground(Theme.MUTED);
		label.setFont(Theme.BODY);
		button.add(label, BorderLayout.CENTER);
		installHoverClick(button, onClick);
		return button;
	}


	private static final long STUCK_OFFER_SECONDS = 30 * 60;

	private RoundedPanel offerCard(GeOffer offer, String name) {
		RoundedPanel card = new RoundedPanel(10, Theme.RAISED, Theme.LINE);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 11));

		boolean buy = "buy".equals(offer.getSide());
		boolean full = offer.getQuantityTotal() > 0
				&& offer.getQuantityFilled() >= offer.getQuantityTotal();

		JPanel head = new JPanel(new BorderLayout(8, 0));
		head.setOpaque(false);
		head.setAlignmentX(Component.LEFT_ALIGNMENT);
		head.add(icon(offer.getItemId(), name, 26), BorderLayout.WEST);
		JPanel nameCol = new JPanel();
		nameCol.setOpaque(false);
		nameCol.setLayout(new BoxLayout(nameCol, BoxLayout.Y_AXIS));
		JLabel nameHead = nameLabel(name, CONTENT_WIDTH - 26 - 8);
		nameHead.setAlignmentX(Component.LEFT_ALIGNMENT);
		nameCol.add(nameHead);
		Instant placed = parsePlacement(offer.getOccurredAt());
		JLabel state = text("", Theme.FAINT, Theme.SMALL);
		Runnable tick = () -> {
			long seconds = placed == null ? 0 : Math.max(0, Duration.between(placed, Instant.now()).getSeconds());
			state.setText(offerStateText(offer, placed == null ? null : seconds));
			state.setForeground(seconds >= STUCK_OFFER_SECONDS && !full ? Theme.AMBER
					: Theme.FAINT);
		};
		tick.run();
		if (!full && placed != null) {
			offerAgeTicks.add(tick);
		}
		state.setMinimumSize(new Dimension(0, state.getPreferredSize().height));
		state.setAlignmentX(Component.LEFT_ALIGNMENT);
		nameCol.add(state);
		head.add(nameCol, BorderLayout.CENTER);
		card.add(head);
		card.add(Box.createVerticalStrut(8));

		double fraction = offer.getQuantityTotal() > 0
				? (double) offer.getQuantityFilled() / offer.getQuantityTotal() : 0;
		FillBar progress = new FillBar(fraction, full ? Theme.UP : (buy ? Theme.INFO : Theme.AMBER));
		progress.setAlignmentX(Component.LEFT_ALIGNMENT);
		progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
		card.add(progress);
		card.add(Box.createVerticalStrut(6));

		Position position = buy ? null : positionFor(offer);
		Long each = OfferMath.pricePerItem(offer);
		String filled = GP.format(offer.getQuantityFilled()) + " of " + GP.format(offer.getQuantityTotal());
		String eachText = each == null ? "—" : GP.format(each);
		if (buy) {
			addLeft(card, detailRow("Bought", filled, Theme.INK));
			addLeft(card, detailRow("Price per item", eachText, each == null ? Theme.MUTED : Theme.INK));
			addLeft(card, detailRow("Spent", offer.getSpent() > 0 ? shortGp(offer.getSpent()) : "—",
					offer.getSpent() > 0 ? Theme.INK : Theme.MUTED));
		} else {
			if (position != null) {
				addLeft(card, detailRow("Bought", GP.format(position.getQuantity()), Theme.INK));
				addLeft(card, detailRow("Price per item", GP.format(position.getBuyPrice()), Theme.INK));
			}
			addLeft(card, detailRow("Sold", filled, Theme.INK));
			addLeft(card, detailRow("Price per item", eachText, each == null ? Theme.MUTED : Theme.INK));
			Long made = OfferMath.madeSoFar(offer, position, name);
			if (made != null) {
				addLeft(card, detailRow("Made so far, after tax", pnlText(made), made >= 0 ? Theme.UP : Theme.DOWN));
			}
		}

		clickable(card, offer.getItemId());
		if (position != null) {
			card.add(cardActions("Not a flip", () -> onNotFlip.accept(position.getId()), NOT_A_FLIP_TIP));
		}
		return card;
	}

	/** "Slot 2 · Selling · 34m": where the offer sits, what it is doing and how long it has been there. */
	static String offerStateText(GeOffer offer, Long ageSeconds) {
		String word;
		switch (offer.getState()) {
			case "buying":
				word = "Buying";
				break;
			case "selling":
				word = "Selling";
				break;
			case "bought":
				word = "Bought";
				break;
			case "sold":
				word = "Sold";
				break;
			default:
				word = "Cancelled";
		}
		String line = "Slot " + (offer.getSlot() + 1) + " · " + word;
		return ageSeconds == null ? line : line + " · " + formatAge(ageSeconds);
	}

	private static Instant parsePlacement(String occurredAt) {
		if (occurredAt == null) {
			return null;
		}
		try {
			return Instant.parse(occurredAt);
		} catch (RuntimeException unparseable) {
			return null;
		}
	}

	private static Instant parseWhen(String when) {
		Instant parsed = parsePlacement(when);
		if (parsed != null || when == null) {
			return parsed;
		}
		try {
			return java.time.OffsetDateTime.parse(when).toInstant();
		} catch (RuntimeException notOffset) {
			try {
				return java.time.LocalDateTime.parse(when).toInstant(java.time.ZoneOffset.UTC);
			} catch (RuntimeException unparseable) {
				return null;
			}
		}
	}

	private static String agoText(String when) {
		Instant at = parseWhen(when);
		if (at == null) {
			return null;
		}
		long seconds = Math.max(0, Duration.between(at, Instant.now()).getSeconds());
		if (seconds < 60) {
			return "just now";
		}
		if (seconds < 3_600) {
			return Math.round(seconds / 60.0) + "m ago";
		}
		if (seconds < 86_400) {
			return Math.round(seconds / 3_600.0) + "h ago";
		}
		return Math.round(seconds / 86_400.0) + "d ago";
	}

	static String formatAge(long seconds) {
		if (seconds < 60) {
			return seconds + "s";
		}
		if (seconds < 3_600) {
			return seconds / 60 + "m";
		}
		if (seconds < 86_400) {
			return seconds / 3_600 + "h " + (seconds % 3_600) / 60 + "m";
		}
		return seconds / 86_400 + "d " + (seconds % 86_400) / 3_600 + "h";
	}

	private RoundedPanel finderCard(Flip flip) {
		RoundedPanel card = new RoundedPanel(10, Theme.RAISED, Theme.LINE);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 11));

		JPanel head = new JPanel(new BorderLayout(8, 0));
		head.setOpaque(false);
		head.setAlignmentX(Component.LEFT_ALIGNMENT);
		head.add(icon(flip.getItemId(), flip.getName(), 26), BorderLayout.WEST);
		JLabel profit = text("+" + shortGp(flip.getTotalProfit()), Theme.UP, Theme.NUM_BOLD);
		head.add(nameLabel(flip.getName(), CONTENT_WIDTH - 26 - 18 - profit.getPreferredSize().width), BorderLayout.CENTER);
		profit.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, VALUE_INSET));
		head.add(profit, BorderLayout.EAST);
		card.add(head);
		card.add(Box.createVerticalStrut(8));

		addLeft(card, detailRow("Buy " + GP.format(flip.getQuantity()) + " at", GP.format(flip.getBuyPrice()), Theme.INK));
		addLeft(card, detailRow("Sell at", GP.format(flip.getTargetSellPrice()), Theme.INK));
		addLeft(card, detailRow("After tax, each", "+" + GP.format(flip.getProfitPerItem()), Theme.INK));
		card.add(Box.createVerticalStrut(4));
		addLeft(card, divider());
		card.add(Box.createVerticalStrut(4));
		addLeft(card, detailRow("ROI if filled", trimNum(flip.getRoi()) + "%", Theme.INK));
		DemandTrend trend = flip.getDemandTrend();
		String symbol = demandText(trend);
		if (symbol != null) {
			JPanel demand = detailRow("Demand", symbol, demandColor(trend));
			setTooltipDeep(demand, demandTip(trend));
			addLeft(card, demand);
		}

		// Added after clickable(): that installs the open-item click on everything already in the card.
		clickable(card, flip.getItemId());
		if (flip.getNews() != null) {
			card.add(Box.createVerticalStrut(2));
			addLeft(card, newsLine(flip.getNews()));
		}
		card.add(Box.createVerticalStrut(8));
		addLeft(card, textButton("Item details", () -> onOpenItem.accept(flip.getItemId())));
		return card;
	}

	/** "↑ 1.4×" rising, "↓ 0.7×" falling, "– 1.0×" steady (just the mark without a ratio); null when unknown. */
	static String demandText(DemandTrend trend) {
		if (trend == null || trend.getDirection() == null) {
			return null;
		}
		String mark;
		switch (trend.getDirection()) {
			case RISING:
				mark = "↑";
				break;
			case FALLING:
				mark = "↓";
				break;
			case STEADY:
				mark = "–";
				break;
			default:
				return null;
		}
		return trend.getRatio() == null ? mark
				: mark + " " + String.format(java.util.Locale.ROOT, "%.1f×", trend.getRatio());
	}

	private static java.awt.Color demandColor(DemandTrend trend) {
		switch (trend.getDirection()) {
			case RISING:
				return Theme.UP;
			case FALLING:
				return Theme.DOWN;
			default:
				return Theme.MUTED;
		}
	}

	/** "Trading 1.4× its usual volume (demand rising)". */
	static String demandTip(DemandTrend trend) {
		String word = trend.getDirection().name().toLowerCase(java.util.Locale.ROOT);
		return trend.getRatio() != null
				? "Trading " + trimNum(trend.getRatio()) + "× its usual volume (demand " + word + ")"
				: "Demand " + word;
	}

	/**
	 * The news headline on one line ("News: Title"), a link to the article when the server named one. The
	 * title is cut with an ellipsis, never the link arrow.
	 */
	private JLabel newsLine(app.geuncut.dto.NewsSignal news) {
		String slug = news.getArticleSlug();
		boolean linked = slug != null && !slug.isEmpty();
		JLabel label = text("", Theme.FAINT, Theme.SMALL);
		label.setText(newsText(news, CONTENT_WIDTH - 2, label.getFontMetrics(label.getFont())));
		label.setToolTipText(newsTip(news, linked));
		label.setMinimumSize(new Dimension(0, label.getPreferredSize().height));
		if (linked) {
			java.awt.Font plain = label.getFont();
			java.awt.Font underlined = plain.deriveFont(java.util.Collections.singletonMap(
					java.awt.font.TextAttribute.UNDERLINE, java.awt.font.TextAttribute.UNDERLINE_ON));
			label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			label.addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent event) {
					onOpenNews.accept(slug);
				}

				@Override
				public void mouseEntered(MouseEvent event) {
					label.setFont(underlined);
				}

				@Override
				public void mouseExited(MouseEvent event) {
					label.setFont(plain);
				}
			});
		}
		return label;
	}

	/** "News: Title ↗" (title cut with an ellipsis to keep the arrow), "News: Title" without a slug, "Recent news" without a title. */
	static String newsText(app.geuncut.dto.NewsSignal news, int available, java.awt.FontMetrics metrics) {
		boolean linked = news.getArticleSlug() != null && !news.getArticleSlug().isEmpty();
		String title = news.getArticleTitle() == null ? "" : news.getArticleTitle().trim();
		if (title.isEmpty()) {
			return linked ? "Recent news ↗" : "Recent news";
		}
		String text = "News: " + title;
		if (!linked) {
			return text;
		}
		// The arrow is reserved first: the title gives up characters (and gains an ellipsis) to keep it.
		String shown = title;
		while (!shown.isEmpty() && metrics.stringWidth("News: " + shown + (shown.equals(title) ? "" : "…") + " ↗") > available) {
			shown = shown.substring(0, shown.length() - 1).trim();
		}
		return "News: " + shown + (shown.equals(title) ? "" : "…") + " ↗";
	}

	static String newsTip(app.geuncut.dto.NewsSignal news, boolean linked) {
		String title = news.getArticleTitle() == null ? "" : news.getArticleTitle().trim();
		if (!title.isEmpty()) {
			String safe = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
			return "<html>" + safe + (linked ? "<br>Read it on geuncut.app" : "") + "</html>";
		}
		String tip = linked ? "Read the news on geuncut.app" : "Recent news";
		if (news.getDirection() != null) {
			tip += (linked ? " - " : ": ") + "points " + news.getDirection();
		}
		return news.getConfidence() != null ? tip + " (" + news.getConfidence() + "% confidence)" : tip;
	}

	private static void setTooltipDeep(JComponent component, String tip) {
		component.setToolTipText(tip);
		for (Component child : component.getComponents()) {
			if (child instanceof JComponent) {
				setTooltipDeep((JComponent) child, tip);
			}
		}
	}

	private JLabel textButton(String label, Runnable onClick) {
		JLabel button = text(label, Theme.MUTED, Theme.SMALL);
		button.setFont(Theme.SMALL.deriveFont(java.util.Collections.singletonMap(
				java.awt.font.TextAttribute.UNDERLINE, java.awt.font.TextAttribute.UNDERLINE_ON)));
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		button.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onClick.run();
			}
		});
		return button;
	}

	private static void addLeft(JPanel body, JComponent child) {
		child.setAlignmentX(Component.LEFT_ALIGNMENT);
		body.add(child);
	}

	private static JComponent divider() {
		JPanel line = new JPanel();
		line.setBackground(Theme.LINE);
		line.setPreferredSize(new Dimension(10, 1));
		line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
		return line;
	}

	private static final int MIN_LABEL_PX = 40;
	private static final int VALUE_INSET = 2;

	/**
	 * Gives a value the same breathing room on its right as the labels have on their left and keeps every
	 * digit: the label beside it is cut with an ellipsis first (it sits in the stretchy part of the row), and
	 * the number's font only shrinks when even a short label would not fit next to it.
	 */
	static void fitValue(JLabel number, int labelPx) {
		number.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, VALUE_INSET));
		java.awt.Font base = number.getFont();
		for (float size = base.getSize2D(); size > 8f
				&& number.getPreferredSize().width + labelPx + 8 > CONTENT_WIDTH; size -= 0.5f) {
			number.setFont(base.deriveFont(size));
		}
		number.setMinimumSize(number.getPreferredSize());
	}

	private JPanel detailRow(String label, String value, java.awt.Color valueColor) {
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setOpaque(false);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 19));
		row.setPreferredSize(new Dimension(10, 19));
		JLabel name = text(label, Theme.INK, Theme.SMALL);
		name.setMinimumSize(new Dimension(0, name.getPreferredSize().height));
		row.add(name, BorderLayout.CENTER);
		JLabel number = text(value, valueColor, Theme.NUM_SMALL);
		number.setHorizontalAlignment(SwingConstants.RIGHT);
		fitValue(number, Math.min(name.getPreferredSize().width, MIN_LABEL_PX));
		row.add(number, BorderLayout.EAST);
		return row;
	}

	private static final String NOT_A_FLIP_TIP = "Takes this out of your profit and win rate. Restore brings it back.";

	private RoundedPanel historyCard(Position position, boolean restorable) {
		Long soldPrice = position.getSoldQty() != null && position.getSoldQty() > 0
				&& position.getSoldAvgPrice() != null
						? position.getSoldAvgPrice() : position.getExitPrice();
		boolean flipped = soldPrice != null;
		String when = position.getClosedAt() != null ? position.getClosedAt() : position.getOpenedAt();
		RoundedPanel card = historyCardShell(position.getItemId(), position.getName(), flipped, when,
				flipped ? position.getRealizedProfit() : null);
		if (!(flipped && !restorable && addReceipt(card, position))) {
			addTradeRows(card, "Bought", position.getQuantity(), position.getBuyPrice());
			long soldQty = position.getSoldQty() != null && position.getSoldQty() > 0
					? position.getSoldQty() : position.getQuantity();
			addTradeRows(card, "Sold", soldPrice != null ? soldQty : null, soldPrice);
			if (flipped && position.getTaxPaid() != null) {
				addLeft(card, detailRow("Tax paid", shortGp(position.getTaxPaid()), Theme.INK));
			}
			if (position.getConversionFeeTotal() != null && position.getConversionFeeTotal() > 0) {
				addLeft(card, detailRow("Bond conversion", shortGp(position.getConversionFeeTotal()), Theme.INK));
			}
		}

		clickable(card, position.getItemId());
		if (restorable) {
			boolean completed = position.getClosedAt() != null
					|| (position.getSoldQty() != null && position.getSoldQty() > 0);
			card.add(cardActions(
					completed ? "Restore" : "Track as a flip", () -> onRestore.accept(position.getId()),
					completed ? "Puts this back in your flips under Completed. It counts again."
							: "Starts tracking this as a live open flip. It counts again."));
		} else {
			card.add(cardActions("Not a flip", () -> onNotFlip.accept(position.getId()), NOT_A_FLIP_TIP));
		}
		return card;
	}

	private static final String GE_TAX_TIP =
			"GE tax is 2% of the sale price per item, rounded down. Items sold under 50 gp pay none.";

	/**
	 * Adds the receipt, or nothing and false if building it failed, so the caller can draw the previous
	 * rows instead. Every row is built before any is added: a failure never leaves half a receipt.
	 */
	private boolean addReceipt(RoundedPanel card, Position position) {
		List<JComponent> rows = new ArrayList<>();
		try {
			for (Receipt.Line line : receiptBuilder.apply(position)) {
				if (line.kind == Receipt.Kind.MADE) {
					rows.add((JComponent) Box.createVerticalStrut(4));
					rows.add(divider());
					rows.add((JComponent) Box.createVerticalStrut(4));
				}
				rows.add(receiptRow(line));
			}
		} catch (RuntimeException failure) {
			log.warn("event=history_receipt_failed position={} reason=\"{}\"", position.getId(), failure.toString());
			return false;
		}
		for (JComponent row : rows) {
			addLeft(card, row);
		}
		return true;
	}

	/** One receipt line. The number keeps its full size; a long label shrinks, then is cut, before a number is. */
	private JPanel receiptRow(Receipt.Line line) {
		boolean sub = line.kind == Receipt.Kind.SUB;
		boolean made = line.kind == Receipt.Kind.MADE;
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setOpaque(false);
		int height = sub ? 16 : 19;
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		row.setPreferredSize(new Dimension(10, height));

		JLabel label = text(line.label, sub ? Theme.FAINT : Theme.INK,
				made ? Theme.SMALL_BOLD : (sub ? Theme.SMALL.deriveFont(10f) : Theme.SMALL));
		label.setMinimumSize(new Dimension(0, label.getPreferredSize().height));
		JPanel west = new JPanel();
		west.setLayout(line.taxHelp ? new BoxLayout(west, BoxLayout.X_AXIS) : new BorderLayout());
		west.setOpaque(false);
		west.setBorder(BorderFactory.createEmptyBorder(0, sub ? 10 : 0, 0, 0));
		if (line.taxHelp) {
			Pill help = new Pill("?", Theme.MUTED, Theme.soft(Theme.MUTED), null);
			help.setFont(Theme.SMALL_BOLD);
			help.setToolTipText(GE_TAX_TIP);
			label.setToolTipText(GE_TAX_TIP);
			west.add(label);
			west.add(Box.createHorizontalStrut(5));
			west.add(help);
			west.add(Box.createHorizontalGlue());
		} else {
			west.add(label, BorderLayout.CENTER);
		}
		row.add(west, BorderLayout.CENTER);

		java.awt.Color color = sub ? Theme.FAINT : Theme.INK;
		if (made) {
			color = line.amount == null ? Theme.MUTED : (line.amount >= 0 ? Theme.UP : Theme.DOWN);
		}
		JLabel number = text(line.value, color, made ? Theme.NUM_BOLD : (sub ? Theme.NUM_SMALL.deriveFont(10f) : Theme.NUM_SMALL));
		number.setHorizontalAlignment(SwingConstants.RIGHT);
		fitValue(number, Math.min(west.getPreferredSize().width, MIN_LABEL_PX));
		row.add(number, BorderLayout.EAST);
		return row;
	}

	/** A quantity row then a price-per-item row, or one dash row when that side never happened. */
	private void addTradeRows(RoundedPanel card, String label, Long quantity, Long price) {
		if (quantity == null) {
			addLeft(card, detailRow(label, "—", Theme.MUTED));
			return;
		}
		addLeft(card, detailRow(label, GP.format(quantity), Theme.INK));
		addLeft(card, detailRow("Price per item", price != null ? GP.format(price) : "—",
				price != null ? Theme.INK : Theme.MUTED));
	}

	private JPanel cardActions(String label, Runnable onClick, String tip) {
		JPanel actions = new JPanel();
		actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
		actions.setOpaque(false);
		actions.setAlignmentX(Component.LEFT_ALIGNMENT);
		actions.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
		actions.add(Box.createHorizontalGlue());
		JLabel button = textButton(label, onClick);
		button.setToolTipText(tip);
		actions.add(button);
		actions.add(Box.createHorizontalStrut(6));
		Pill help = new Pill("?", Theme.MUTED, Theme.soft(Theme.MUTED), null);
		help.setFont(Theme.SMALL_BOLD);
		help.setToolTipText(tip);
		actions.add(help);
		return actions;
	}

	private RoundedPanel historyCardShell(int itemId, String name, boolean flipped, String when, Long made) {
		RoundedPanel card = new RoundedPanel(10, Theme.RAISED, Theme.LINE);
		card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
		card.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 11));
		JPanel head = new JPanel(new BorderLayout(8, 0));
		head.setOpaque(false);
		head.setAlignmentX(Component.LEFT_ALIGNMENT);
		head.add(icon(itemId, name, 26), BorderLayout.WEST);
		JPanel nameCol = new JPanel();
		nameCol.setOpaque(false);
		nameCol.setLayout(new BoxLayout(nameCol, BoxLayout.Y_AXIS));
		JLabel madeLabel = made == null ? text("—", Theme.MUTED, Theme.NUM_BOLD)
				: text(pnlText(made), made >= 0 ? Theme.UP : Theme.DOWN, Theme.NUM_BOLD);
		JLabel nameHead = nameLabel(name, CONTENT_WIDTH - 26 - 18 - madeLabel.getPreferredSize().width);
		nameHead.setAlignmentX(Component.LEFT_ALIGNMENT);
		nameCol.add(nameHead);
		String ago = agoText(when);
		JLabel sub = text((flipped ? "Flipped" : "Regular trade") + (ago != null ? " · " + ago : ""),
				Theme.FAINT, Theme.SMALL);
		sub.setMinimumSize(new Dimension(0, sub.getPreferredSize().height));
		sub.setAlignmentX(Component.LEFT_ALIGNMENT);
		nameCol.add(sub);
		head.add(nameCol, BorderLayout.CENTER);
		madeLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, VALUE_INSET));
		head.add(madeLabel, BorderLayout.EAST);
		card.add(head);
		card.add(Box.createVerticalStrut(8));
		return card;
	}

	private RoundedPanel marginCheckCard(MarginCheck check) {
		RoundedPanel card = historyCardShell(check.getItemId(), check.getItemName(), true,
				check.getOccurredAt(), check.getProfit());
		addTradeRows(card, "Bought", 1L, check.getBuyPrice());
		addTradeRows(card, "Sold", 1L, check.getSellPrice());
		if (check.getTax() != null) {
			addLeft(card, detailRow("Tax paid", shortGp(check.getTax()), Theme.INK));
		}
		if (check.getConversionFee() != null && check.getConversionFee() > 0) {
			addLeft(card, detailRow("Bond conversion", shortGp(check.getConversionFee()), Theme.INK));
		}
		clickable(card, check.getItemId());
		card.add(cardActions("Restore", () -> onTrackPair.accept(check.getSellEventId()),
				"Puts this back in your flips under Completed. It counts again."));
		return card;
	}

	private RoundedPanel archivedSellCard(ArchivedSell sale) {
		RoundedPanel card = historyCardShell(sale.getItemId(), sale.getItemName(), false, sale.getOccurredAt(), null);
		addTradeRows(card, "Bought", null, null);
		addTradeRows(card, "Sold", (long) sale.getQuantity(), sale.getPriceEach());
		clickable(card, sale.getItemId());
		return card;
	}


	private JLabel icon(int itemId, String name, int size) {
		JLabel label = new JLabel();
		label.setPreferredSize(new Dimension(size + 2, size));
		label.setHorizontalAlignment(SwingConstants.CENTER);
		iconLoader.load(itemId, name, label, size);
		return label;
	}

	private void clickable(RoundedPanel card, int itemId) {
		installHoverClick(card, () -> onOpenItem.accept(itemId));
	}

	private static void installHoverClick(RoundedPanel panel, Runnable onClick) {
		MouseAdapter adapter = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onClick.run();
			}

			@Override
			public void mouseEntered(MouseEvent event) {
				panel.setFill(Theme.HOVER);
			}

			@Override
			public void mouseExited(MouseEvent event) {
				if (!panel.contains(SwingUtilities.convertPoint((Component) event.getSource(), event.getPoint(), panel))) {
					panel.setFill(Theme.RAISED);
				}
			}
		};
		installRecursively(panel, adapter);
	}

	private static void installRecursively(Component component, MouseAdapter adapter) {
		component.addMouseListener(adapter);
		component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		if (component instanceof Container) {
			for (Component child : ((Container) component).getComponents()) {
				installRecursively(child, adapter);
			}
		}
	}

	private JPanel sectionHeader(String title) {
		JPanel header = new JPanel();
		header.setLayout(new BoxLayout(header, BoxLayout.X_AXIS));
		header.setBackground(Theme.SURFACE);
		header.setAlignmentX(Component.LEFT_ALIGNMENT);
		header.setBorder(BorderFactory.createEmptyBorder(2, 0, 7, 0));
		header.add(text(title.toUpperCase(java.util.Locale.ROOT), Theme.FAINT, Theme.SECTION));
		return header;
	}

	private static String hex(java.awt.Color color) {
		return String.format("#%06x", color.getRGB() & 0xFFFFFF);
	}

	private JPanel wrapList(JPanel list) {
		JPanel wrapper = new JPanel(new BorderLayout());
		wrapper.setBackground(Theme.SURFACE);
		wrapper.setAlignmentX(Component.LEFT_ALIGNMENT);
		wrapper.add(list, BorderLayout.NORTH);
		return wrapper;
	}

	private static JPanel listPanel() {
		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		list.setBackground(Theme.SURFACE);
		return list;
	}

	private static void addCard(JPanel list, JComponent card) {
		if (list.getComponentCount() > 0) {
			list.add(Box.createVerticalStrut(6));
		}
		card.setAlignmentX(Component.LEFT_ALIGNMENT);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		list.add(card);
	}

	/** The item name at full size when it fits in {@code available} px, shrunk a little to fit, then cut with the full name as a tooltip. */
	private JLabel nameLabel(String name, int available) {
		JLabel label = text(name, Theme.WHITE, Theme.BODY_BOLD);
		label.setToolTipText(name);
		java.awt.Font base = label.getFont();
		for (float size = base.getSize2D(); size >= 10.5f && label.getPreferredSize().width > available; size -= 0.5f) {
			label.setFont(base.deriveFont(size));
		}
		int height = label.getPreferredSize().height;
		label.setMinimumSize(new Dimension(0, height));
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
		return label;
	}

	private static JLabel text(String value, java.awt.Color color, java.awt.Font font) {
		JLabel label = new JLabel(value);
		label.setForeground(color);
		label.setFont(font);
		return label;
	}

	private static JButton styledButton(String text) {
		JButton button = new JButton(text);
		button.setBackground(Theme.RAISED);
		button.setForeground(Theme.INK);
		button.setFont(Theme.BODY);
		button.setFocusPainted(false);
		button.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createLineBorder(Theme.LINE_STRONG),
				BorderFactory.createEmptyBorder(6, 12, 6, 12)));
		return button;
	}

	private static Component strut(int height) {
		return Box.createVerticalStrut(height);
	}

	private static void setStat(JLabel label, long value) {
		if (value == 0) {
			label.setText("0");
			label.setForeground(Theme.WHITE);
		} else if (value > 0) {
			label.setText("+" + shortGp(value));
			label.setForeground(Theme.UP);
		} else {
			label.setText("−" + shortGp(-value));
			label.setForeground(Theme.DOWN);
		}
	}

	private static String pnlText(long value) {
		return (value >= 0 ? "+" : "−") + shortGp(Math.abs(value));
	}

	private static String trimNum(double value) {
		double rounded = Math.round(value * 10) / 10.0;
		return rounded == Math.floor(rounded) ? Integer.toString((int) rounded) : Double.toString(rounded);
	}

	private static String shortGp(long value) {
		long magnitude = Math.abs(value);
		if (magnitude >= 1_000_000) {
			return String.format("%.1fM", value / 1_000_000.0);
		}
		if (magnitude >= 1_000) {
			return Math.round(value / 1000.0) + "k";
		}
		return Long.toString(value);
	}
}
