package app.geuncut;

import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;

import app.geuncut.api.GeUncutApi;
import app.geuncut.api.impl.HttpGeUncutApi;
import app.geuncut.config.GeUncutConfig;
import app.geuncut.dto.GeOffer;
import app.geuncut.dto.ItemPrice;
import app.geuncut.dto.ScanRequest;
import app.geuncut.tracker.ItemSinkTracker;
import app.geuncut.tracker.OfferAutofill;
import app.geuncut.tracker.PriceHint;
import app.geuncut.service.FlipsService;
import app.geuncut.service.ItemHistoryService;
import app.geuncut.service.impl.FlipsServiceImpl;
import app.geuncut.service.impl.LinkServiceImpl;
import app.geuncut.service.impl.OfferStateSyncServiceImpl;
import app.geuncut.service.impl.OfferSyncServiceImpl;
import app.geuncut.service.impl.PositionsServiceImpl;
import app.geuncut.service.LinkService;
import app.geuncut.service.OfferStateSyncService;
import app.geuncut.service.OfferSyncService;
import app.geuncut.service.PositionsService;
import app.geuncut.tracker.OfferLog;
import app.geuncut.tracker.OfferStateRecorder;
import app.geuncut.tracker.impl.FileOfferLog;
import app.geuncut.ui.FlipsPanel;
import app.geuncut.ui.ItemIconLoader;
import app.geuncut.ui.OfferPriceOverlay;
import com.google.gson.Gson;
import com.google.inject.Binder;
import com.google.inject.Provides;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.PostClientTick;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.GrandExchangeOfferChanged;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.FontID;
import net.runelite.api.GameState;
import net.runelite.api.GrandExchangeOfferState;
import net.runelite.api.ScriptID;
import net.runelite.api.GrandExchangeOffer;
import net.runelite.api.ItemComposition;
import net.runelite.api.VarClientStr;
import net.runelite.api.VarPlayer;
import net.runelite.api.Varbits;
import net.runelite.api.widgets.ComponentID;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.RuneLite;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.ItemManager;
import net.runelite.client.input.MouseAdapter;
import net.runelite.client.input.MouseListener;
import net.runelite.client.input.MouseManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;
import okhttp3.OkHttpClient;

@Slf4j
@PluginDescriptor(name = "GE Uncut", description = "Live flip finder with automatic profit tracking, backed by geuncut.app", tags = {
		"grand exchange", "flipping", "money making", "ge", "merch" })
public class GeUncutPlugin extends Plugin {
	@Override
	public void configure(Binder binder) {
		binder.bind(GeUncutApi.class).to(HttpGeUncutApi.class);
		binder.bind(FlipsService.class).to(FlipsServiceImpl.class);
		binder.bind(PositionsService.class).to(PositionsServiceImpl.class);
		binder.bind(LinkService.class).to(LinkServiceImpl.class);
		binder.bind(OfferStateSyncService.class).to(OfferStateSyncServiceImpl.class);
		binder.bind(OfferSyncService.class).to(OfferSyncServiceImpl.class);
	}

	@Provides
	@Singleton
	OfferLog provideOfferLog(Gson gson) {
		return new FileOfferLog(gson, new File(RuneLite.RUNELITE_DIR, "geuncut"));
	}

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OkHttpClient okHttpClient;

	@Inject
	private GeUncutApi api;

	@Inject
	private ItemHistoryService itemHistory;

	@Inject
	private GeUncutConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private MouseManager mouseManager;

	@Inject
	private FlipsService flips;

	@Inject
	private PositionsService positions;

	@Inject
	private LinkService link;

	@Inject
	private OfferStateSyncService offerStateSync;

	@Inject
	private OfferSyncService offerSync;

	@Inject
	private OfferStateRecorder offerRecorder;

	@Inject
	private ItemSinkTracker itemSink;

	@Inject
	private ScheduledExecutorService executor;

	private FlipsPanel panel;
	private NavigationButton navButton;
	private final OfferPriceOverlay offerOverlay = new OfferPriceOverlay();
	private int overlayIconItemId = -1;
	private BufferedImage overlayIcon;
	private final MouseListener offerMouseListener = new MouseAdapter() {
		@Override
		public MouseEvent mousePressed(MouseEvent event) {
			if (event.getButton() != MouseEvent.BUTTON1) {
				return event;
			}
			if (offerOverlay.handleChartClick(event.getPoint(), itemHistory::retry, GeUncutPlugin.this::openItem)) {
				event.consume();
				return event;
			}
			return event;
		}

		@Override
		public MouseEvent mouseMoved(MouseEvent event) {
			offerOverlay.setMouse(event.getPoint());
			return event;
		}

		@Override
		public MouseEvent mouseDragged(MouseEvent event) {
			offerOverlay.setMouse(event.getPoint());
			return event;
		}

		@Override
		public MouseEvent mouseExited(MouseEvent event) {
			offerOverlay.setMouse(null);
			return event;
		}
	};
	private java.util.concurrent.ScheduledFuture<?> positionsPoll;
	private boolean offerReplayPending;
	private static final int OFFER_LINE_COLOR = 0x1565C0;
	private static final int OFFER_LINE_HOVER_COLOR = 0xFFFFFF;
	private static final int OFFER_ROW_MARGIN = 30;
	private static final int OFFER_LINE_GAP = 16;
	private static final int OFFER_TEXT_HEIGHT = 14;
	private static final int OFFER_CLEARANCE = 4;
	private static final int OFFER_EDGE_MARGIN = 8;
	private static final int OFFER_ROW_Y = 90;
	private static final long PRICE_TTL_MS = 60_000;

	private volatile String lastAutofillPrompt;
	private final List<Widget> offerLines = new ArrayList<>();
	private final Map<Integer, ItemPrice> priceCache = new ConcurrentHashMap<>();
	private final Map<Integer, Long> priceFetchedAt = new ConcurrentHashMap<>();
	private final Set<Integer> priceInFlight = ConcurrentHashMap.newKeySet();

	private static final int[] ITEM_SINK_OBJ_VARPS = {
			VarPlayerID.GE_ITEMSINK_OBJ_0, VarPlayerID.GE_ITEMSINK_OBJ_1, VarPlayerID.GE_ITEMSINK_OBJ_2,
			VarPlayerID.GE_ITEMSINK_OBJ_3, VarPlayerID.GE_ITEMSINK_OBJ_4, VarPlayerID.GE_ITEMSINK_OBJ_5,
			VarPlayerID.GE_ITEMSINK_OBJ_6, VarPlayerID.GE_ITEMSINK_OBJ_7 };
	private static final int[] ITEM_SINK_PRICE_VARPS = {
			VarPlayerID.GE_ITEMSINK_PRICE_LONG_0, VarPlayerID.GE_ITEMSINK_PRICE_LONG_1,
			VarPlayerID.GE_ITEMSINK_PRICE_LONG_2, VarPlayerID.GE_ITEMSINK_PRICE_LONG_3,
			VarPlayerID.GE_ITEMSINK_PRICE_LONG_4, VarPlayerID.GE_ITEMSINK_PRICE_LONG_5,
			VarPlayerID.GE_ITEMSINK_PRICE_LONG_6, VarPlayerID.GE_ITEMSINK_PRICE_LONG_7 };

	private static final int POSITIONS_POLL_SECONDS = 30;
	private static final int POST_FILL_REFRESH_SECONDS = 8;

	@Override
	protected void startUp() {
		installPanel();
		overlayManager.add(offerOverlay);
		mouseManager.registerMouseListener(offerMouseListener);

		configManager.unsetConfiguration(GeUncutConfig.GROUP, "offerBaselines");
		offerRecorder.setInstallId(installId());
		offerStateSync.setSendGate(this::linked);
		offerStateSync.setOnFillsBooked(this::onFillsBooked);
		offerStateSync.start(this::trackedAccount);
		offerSync.start(() -> linked() ? Long.toString(client.getAccountHash()) : null);
		if (linked()) {
			startPositionsPoll();
		}
		offerRecorder.reset();
		itemSink.reset();
		if (client.getGameState() == GameState.LOGGED_IN) {
			offerRecorder.onLoggedIn(client.getAccountHash());
		}
		refreshFlips();
		seedOfferPlacements();
	}

	private String trackedAccount() {
		long hash = client.getAccountHash();
		return hash != -1 ? Long.toString(hash) : null;
	}

	private String installId() {
		String stored = config.installId().trim();
		if (!stored.isEmpty()) {
			return stored;
		}
		String minted = java.util.UUID.randomUUID().toString();
		configManager.setConfiguration(GeUncutConfig.GROUP, "installId", minted);
		return minted;
	}

	private void startPositionsPoll() {
		if (positionsPoll != null) {
			return;
		}
		positionsPoll = executor.scheduleWithFixedDelay(this::refreshPositions,
				POSITIONS_POLL_SECONDS, POSITIONS_POLL_SECONDS, TimeUnit.SECONDS);
	}

	private void stopPositionsPoll() {
		if (positionsPoll != null) {
			positionsPoll.cancel(false);
			positionsPoll = null;
		}
	}

	private void onTabOpened(String tab) {
		if ("flips".equals(tab)) {
			refreshPositions();
		} else if ("history".equals(tab)) {
			refreshHistory();
		} else if ("movers".equals(tab)) {
			refreshMovers();
		}
	}

	private void seedOfferPlacements() {
		if (!linked()) {
			return;
		}
		api.fetchOfferPlacements(
				placements -> {
					offerSync.seed(placements);
					clientThread.invokeLater(this::pushOffers);
				},
				failure -> log.debug("event=offer_placements_fetch_failed kind={} status={}",
						failure.getKind(), failure.getStatusCode()));
	}

	private void installPanel() {
		panel = new FlipsPanel(this::refreshFlips, this::linkAccount, this::unlinkAccount, this::openMovers,
				this::openMyFlips, new ItemIconLoader(okHttpClient, itemManager), this::openItem, this::markNotFlip,
				this::restoreFlip, this::trackPair);
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "/geuncut_icon.png");
		panel.setOnTabOpen(this::onTabOpened);
		panel.setOnOpenNews(this::openNews);
		panel.applyOfferSettings(config.autoFillOffers(), config.offerAdjustPercent());
		panel.setOnOfferSettingsChange(this::saveOfferSettings);
		panel.applySavedScanBars("standard", config.minProfit(), config.minRoi());
		panel.applySavedScanBars("swing", config.swingMinProfit(), config.swingMinRoi());
		panel.applySavedScanBars("value", config.highVolumeMinProfit(), config.highVolumeMinRoi());
		panel.setOnScanBarsChange(this::saveScanBars);
		navButton = NavigationButton.builder()
				.tooltip("GE Uncut")
				.icon(icon)
				.priority(6)
				.panel(panel)
				.build();
		clientToolbar.addNavigation(navButton);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event) {
		if (!GeUncutConfig.GROUP.equals(event.getGroup())) {
			return;
		}
		if ("showItemChart".equals(event.getKey())) {
			// Apply on the client thread immediately, without waiting for a server tick.
			clientThread.invoke(this::refreshSelectedItem);
			return;
		}
		if ("autoFillOffers".equals(event.getKey()) || "offerAdjustPercent".equals(event.getKey())) {
			FlipsPanel target = panel;
			SwingUtilities.invokeLater(
					() -> target.applyOfferSettings(config.autoFillOffers(), config.offerAdjustPercent()));
		}
	}

	@Override
	protected void shutDown() {
		link.cancel();
		stopPositionsPoll();
		offerStateSync.stop();
		offerSync.stop();
		overlayManager.remove(offerOverlay);
		mouseManager.unregisterMouseListener(offerMouseListener);
		itemHistory.clear();
		offerOverlay.clear();
		clientToolbar.removeNavigation(navButton);
		clientThread.invoke(() -> {
			offerRecorder.reset();
			itemSink.reset();
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event) {
		GameState current = event.getGameState();
		// The sink varps are re-sent after a login, hop or reconnect; a loading screen keeps them.
		if (current == GameState.LOGGING_IN || current == GameState.HOPPING
				|| current == GameState.CONNECTION_LOST) {
			itemSink.disarm();
		}
		if (current == GameState.LOGIN_SCREEN || current == GameState.HOPPING
				|| current == GameState.CONNECTION_LOST) {
			clearOffer();
			offerReplayPending = true;
		}
		if (current == GameState.LOGIN_SCREEN || current == GameState.HOPPING) {
			offerRecorder.reset();
		}
		if (current == GameState.LOGIN_SCREEN) {
			itemSink.reset();
		}
		if (current == GameState.LOGGED_IN) {
			long hash = client.getAccountHash();
			String account = hash != -1 ? Long.toString(hash) : null;
			offerRecorder.onLoggedIn(hash);
			SwingUtilities.invokeLater(() -> {
				panel.setGameActive(true);
				panel.setLoggedInAccount(account);
			});
			if (offerReplayPending) {
				offerReplayPending = false;
				seedOfferPlacements();
			}
		} else if (current == GameState.LOGIN_SCREEN) {
			SwingUtilities.invokeLater(() -> panel.setGameActive(false));
		}
	}

	private void unlinkAccount() {
		link.cancel();
		stopPositionsPoll();
		String token = config.apiToken().trim();
		if (!token.isEmpty()) {
			api.unlinkAccount(token, () -> {}, failure ->
					log.debug("event=unlink_revoke_failed status={} message=\"{}\"",
							failure.getStatusCode(), failure.getMessage()));
		}
		configManager.unsetConfiguration(GeUncutConfig.GROUP, "apiToken");
		FlipsPanel target = panel;
		SwingUtilities.invokeLater(target::clearAccountData);
		refreshFlips();
	}

	@Subscribe
	public void onGrandExchangeOfferChanged(GrandExchangeOfferChanged event) {
		GrandExchangeOffer offer = event.getOffer();
		if (!shouldRecord(offer.getState(), client.getGameState())) {
			return;
		}
		Instant now = Instant.now();
		offerRecorder.record(OfferStateRecorder.stateOf(event.getSlot(), offer, now));
		offerSync.record(
				event.getSlot(),
				offer.getItemId(),
				offer.getState(),
				offer.getQuantitySold(),
				offer.getTotalQuantity(),
				offer.getPrice(),
				offer.getSpent(),
				now);
		pushOffers();
	}

	private void pushOffers() {
		List<GeOffer> working = offerSync.current();
		Map<Integer, String> itemNames = new HashMap<>();
		for (GeOffer openOffer : working) {
			itemNames.computeIfAbsent(openOffer.getItemId(), this::itemName);
		}
		SwingUtilities.invokeLater(() -> panel.showOffers(working, itemNames));
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event) {
		if (event.getScriptId() == ScriptID.GE_OFFERS_SETUP_BUILD
				|| event.getScriptId() == ScriptID.GE_ITEM_SEARCH) {
			refreshSelectedItem();
		}
	}

	@Subscribe
	public void onPostClientTick(PostClientTick event) {
		// Selection and widget visibility can change between server ticks. Read the
		// completed client frame so Back/Close never leaves another item's chart up.
		refreshSelectedItem();
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event) {
		if (event.getGroupId() == InterfaceID.GE_OFFERS) {
			clearOffer();
		}
	}

	private int selectedGeItem() {
		if (client.getGameState() != GameState.LOGGED_IN) {
			return -1;
		}
		Widget window = client.getWidget(InterfaceID.GeOffers.UNIVERSE);
		Widget setup = client.getWidget(InterfaceID.GeOffers.SETUP);
		Widget search = client.getWidget(ComponentID.CHATBOX_GE_SEARCH_RESULTS);
		if (window == null || window.isHidden() || setup == null || setup.isHidden()
				|| (search != null && !search.isHidden())) {
			return -1;
		}
		return client.getVarpValue(VarPlayer.CURRENT_GE_ITEM);
	}

	private boolean pricePromptVisible() {
		Widget title = client.getWidget(ComponentID.CHATBOX_TITLE);
		return title != null && !title.isHidden()
				&& OfferAutofill.promptKind(title.getText()) == OfferAutofill.Prompt.PRICE
				&& client.getWidget(ComponentID.CHATBOX_CONTAINER) != null;
	}

	private void refreshSelectedItem() {
		offerOverlay.setViewport(new java.awt.Rectangle(client.getViewportXOffset(), client.getViewportYOffset(),
				client.getViewportWidth(), client.getViewportHeight()));
		int itemId = selectedGeItem();
		if (itemId <= 0) {
			clearOffer();
			return;
		}
		boolean showTips = config.autoFillOffers() && pricePromptVisible();
		if (!showTips) {
			clearPriceTips();
		}
		if (!config.showItemChart()) {
			clearItemDetails();
			return;
		}
		if (offerOverlay.isDismissed(itemId)) {
			itemHistory.clear();
			return;
		}
		ItemPrice market = marketPrice(itemId);
		if (overlayIconItemId != itemId) {
			overlayIconItemId = itemId;
			overlayIcon = itemManager.getImage(itemId);
		}
		offerOverlay.show(itemId, market, itemName(itemId), overlayIcon, itemHistory.select(itemId));
	}

	@Subscribe
	public void onGameTick(GameTick event) {
		refreshSelectedItem();
		try {
			pollItemSink();
		} catch (RuntimeException e) {
			// Never let the sink check stop price tips and autofill below.
			log.debug("event=item_sink_poll_failed", e);
		}
		if (!config.autoFillOffers()) {
			clearPriceTips();
			return;
		}
		Widget title = client.getWidget(ComponentID.CHATBOX_TITLE);
		if (title == null || title.isHidden()) {
			clearPriceTips();
			return;
		}
		OfferAutofill.Prompt kind = OfferAutofill.promptKind(title.getText());
		if (kind != OfferAutofill.Prompt.PRICE) {
			clearPriceTips();
			return;
		}
		int itemId = selectedGeItem();
		if (itemId <= 0) {
			clearOffer();
			return;
		}
		Widget container = client.getWidget(ComponentID.CHATBOX_CONTAINER);
		if (container == null) {
			clearPriceTips();
			return;
		}
		boolean sell = client.getVarbitValue(Varbits.GE_OFFER_CREATION_TYPE) == 1;
		ItemPrice market = marketPrice(itemId);
		String promptKey = itemId + ":" + sell + ":" + kind;
		if (promptKey.equals(lastAutofillPrompt)
				&& !offerLines.isEmpty() && offerLinesAttached(container)) {
			return;
		}
		lastAutofillPrompt = null;
		hideOfferLine();
		if (market == null) {
			return;
		}
		long side = PriceHint.sidePrice(market, sell);
		if (side <= 0) {
			return;
		}
		Long value = side;
		int containerWidth = container.getWidth() > 0 ? container.getWidth() : 519;
		int available = containerWidth - OFFER_ROW_MARGIN;
		int percent = config.offerAdjustPercent();
		List<OfferAutofill.Choice> choices = OfferAutofill.choices(value, kind, percent);
		if (choices.isEmpty()) {
			return;
		}
		if (!fits(choices, available)) {
			List<OfferAutofill.Choice> shortened = OfferAutofill.choices(value, kind, percent, true);
			if (fits(shortened, available)) {
				choices = shortened;
			}
		}
		int cell = choiceWidth(choices);
		int[] spot = rowSpot(container, rowSpan(choices, cell), containerWidth);
		int lineX = spot[0];
		for (OfferAutofill.Choice choice : choices) {
			offerLines.add(createOfferLine(container, choice, lineX, spot[1], cell));
			lineX += cell + OFFER_LINE_GAP;
		}
		lastAutofillPrompt = promptKey;
	}

	private void pollItemSink() {
		if (client.getGameState() != GameState.LOGGED_IN) {
			return;
		}
		GrandExchangeOffer[] offers = client.getGrandExchangeOffers();
		int[] items = new int[ItemSinkTracker.SLOTS];
		long[] prices = new long[ItemSinkTracker.SLOTS];
		boolean[] slotEmpty = new boolean[ItemSinkTracker.SLOTS];
		for (int slot = 0; slot < ItemSinkTracker.SLOTS; slot++) {
			items[slot] = client.getVarpValue(ITEM_SINK_OBJ_VARPS[slot]);
			prices[slot] = varpLong(ITEM_SINK_PRICE_VARPS[slot]);
			slotEmpty[slot] = offers == null || slot >= offers.length || offers[slot] == null
					|| offers[slot].getState() == GrandExchangeOfferState.EMPTY;
		}
		itemSink.onTick(items, prices, slotEmpty, Instant.now());
	}

	// getVarpLongValue throws for a varp the client has not typed as 64-bit (some *_LONG varps were
	// 32-bit in RuneLite 1.13.1); the 32-bit value then holds the whole price (GE prices fit in an int).
	private long varpLong(int varp) {
		try {
			return client.getVarpLongValue(varp);
		} catch (IllegalArgumentException e) {
			return client.getVarpValue(varp);
		}
	}

	private void clearOffer() {
		clearPriceTips();
		clearItemDetails();
	}

	private void clearItemDetails() {
		itemHistory.clear();
		overlayIconItemId = -1;
		overlayIcon = null;
		offerOverlay.clear();
	}

	private void clearPriceTips() {
		hideOfferLine();
		lastAutofillPrompt = null;
	}

	private ItemPrice marketPrice(int itemId) {
		long now = System.currentTimeMillis();
		Long fetchedAt = priceFetchedAt.get(itemId);
		boolean stale = fetchedAt == null || now - fetchedAt >= PRICE_TTL_MS;
		if (stale && priceInFlight.add(itemId)) {
			api.fetchItemPrice(itemId,
					price -> {
						priceInFlight.remove(itemId);
						priceFetchedAt.put(itemId, System.currentTimeMillis());
						if (price != null) {
							priceCache.put(itemId, price);
							lastAutofillPrompt = null;
						}
					},
					failure -> {
						priceInFlight.remove(itemId);
						priceFetchedAt.put(itemId, System.currentTimeMillis());
						log.debug("event=item_price_fetch_failed item={} kind={} status={}",
								itemId, failure.getKind(), failure.getStatusCode());
					});
		}
		return priceCache.get(itemId);
	}

	private static int choiceWidth(List<OfferAutofill.Choice> choices) {
		int widest = 0;
		for (OfferAutofill.Choice choice : choices) {
			widest = Math.max(widest, labelWidth(choice.getLabel()));
		}
		return widest;
	}

	private Widget createOfferLine(Widget container, OfferAutofill.Choice choice,
			int lineX, int lineY, int labelWidth) {
		long amount = choice.getValue();
		Widget line = container.createChild(-1, WidgetType.TEXT);
		line.setText(choice.getLabel());
		line.setFontId(FontID.VERDANA_11_BOLD);
		line.setTextColor(OFFER_LINE_COLOR);
		line.setOriginalX(lineX);
		line.setOriginalY(lineY);
		line.setOriginalWidth(labelWidth);
		line.setOriginalHeight(OFFER_TEXT_HEIGHT);
		line.setXTextAlignment(1);
		line.setHasListener(true);
		line.setAction(1, "Set GE Uncut value");
		line.setOnOpListener((JavaScriptCallback) scriptEvent -> applyOfferValue(amount));
		line.setOnMouseRepeatListener((JavaScriptCallback) scriptEvent -> line.setTextColor(OFFER_LINE_HOVER_COLOR));
		line.setOnMouseLeaveListener((JavaScriptCallback) scriptEvent -> line.setTextColor(OFFER_LINE_COLOR));
		line.revalidate();
		return line;
	}

	private boolean offerLinesAttached(Widget container) {
		Widget[] children = container.getDynamicChildren();
		if (children == null) {
			return false;
		}
		Widget first = offerLines.get(0);
		for (Widget child : children) {
			if (child == first) {
				return true;
			}
		}
		return false;
	}

	private static int labelWidth(String label) {
		return label.length() * 8 + 8;
	}

	private static int rowSpan(List<OfferAutofill.Choice> choices, int cell) {
		return choices.size() * cell + (choices.size() - 1) * OFFER_LINE_GAP;
	}

	static boolean fits(List<OfferAutofill.Choice> choices, int available) {
		return rowSpan(choices, choiceWidth(choices)) <= available;
	}

	static List<OfferAutofill.Choice> fitChoices(List<OfferAutofill.Choice> choices, int available) {
		if (choices.size() < 2 || fits(choices, available)) {
			return choices;
		}
		OfferAutofill.Choice base = null;
		for (OfferAutofill.Choice choice : choices) {
			if (choice.isBase()) {
				base = choice;
			}
		}
		if (base == null) {
			return choices;
		}
		for (OfferAutofill.Choice choice : choices) {
			if (choice != base) {
				List<OfferAutofill.Choice> pair = List.of(base, choice);
				if (fits(pair, available)) {
					return pair;
				}
			}
		}
		return List.of(base);
	}

	private int[] rowSpot(Widget container, int span, int containerWidth) {
		Widget[] children = container.getDynamicChildren();
		int centerX = Math.max(0, (containerWidth - span) / 2);
		if (!overlapsAny(children, centerX, OFFER_ROW_Y, span, OFFER_TEXT_HEIGHT)) {
			return new int[] { centerX, OFFER_ROW_Y };
		}
		int rightX = Math.max(0, containerWidth - span - OFFER_EDGE_MARGIN);
		for (int y = OFFER_ROW_Y; y >= OFFER_EDGE_MARGIN; y -= OFFER_TEXT_HEIGHT + OFFER_CLEARANCE) {
			if (!overlapsAny(children, rightX, y, span, OFFER_TEXT_HEIGHT)) {
				return new int[] { rightX, y };
			}
		}
		return new int[] { centerX, OFFER_ROW_Y };
	}

	private static boolean overlapsAny(Widget[] children, int x, int y, int width, int height) {
		if (children == null) {
			return false;
		}
		for (Widget child : children) {
			if (child == null || child.isHidden()) {
				continue;
			}
			boolean apart = x + width + OFFER_CLEARANCE <= child.getOriginalX()
					|| child.getOriginalX() + child.getOriginalWidth() + OFFER_CLEARANCE <= x
					|| y + height + OFFER_CLEARANCE <= child.getOriginalY()
					|| child.getOriginalY() + child.getOriginalHeight() + OFFER_CLEARANCE <= y;
			if (!apart) {
				return true;
			}
		}
		return false;
	}

	private void applyOfferValue(long value) {
		Widget input = client.getWidget(ComponentID.CHATBOX_FULL_INPUT);
		if (input != null) {
			input.setText(value + "*");
		}
		client.setVarcStrValue(VarClientStr.INPUT_TEXT, String.valueOf(value));
	}

	private void hideOfferLine() {
		for (Widget line : offerLines) {
			line.setHidden(true);
		}
		offerLines.clear();
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event) {
		if (event.getGroupId() == InterfaceID.GE_OFFERS) {
			refreshFlips();
		}
	}

	private String itemName(int itemId) {
		ItemComposition composition = itemManager.getItemComposition(itemId);
		return composition != null ? composition.getName() : "Item " + itemId;
	}

	@Provides
	GeUncutConfig provideConfig(ConfigManager configManager) {
		return configManager.getConfig(GeUncutConfig.class);
	}

	private void saveOfferSettings() {
		configManager.setConfiguration(GeUncutConfig.GROUP, "autoFillOffers", panel.offerHelperEnabled());
		configManager.setConfiguration(GeUncutConfig.GROUP, "offerAdjustPercent", panel.offerAdjustPercent());
	}

	private void saveScanBars() {
		Long profit = panel.selectedMinProfit();
		Double roi = panel.selectedMinRoi();
		String profitKey = "minProfit";
		String roiKey = "minRoi";
		if ("swing".equals(panel.selectedScan())) {
			profitKey = "swingMinProfit";
			roiKey = "swingMinRoi";
		} else if ("value".equals(panel.selectedScan())) {
			profitKey = "highVolumeMinProfit";
			roiKey = "highVolumeMinRoi";
		}
		configManager.setConfiguration(GeUncutConfig.GROUP, profitKey, profit == null ? -1L : profit);
		configManager.setConfiguration(GeUncutConfig.GROUP, roiKey, roi == null ? -1.0 : roi);
	}

	private boolean linked() {
		return !config.apiToken().trim().isEmpty();
	}

	static boolean shouldRecord(GrandExchangeOfferState offerState, GameState gameState) {
		return offerState != GrandExchangeOfferState.EMPTY || gameState == GameState.LOGGED_IN;
	}

	private void onFillsBooked(int fills) {
		log.debug("event=fills_booked count={}", fills);
		if (linked()) {
			executor.schedule(this::refreshPositions, POST_FILL_REFRESH_SECONDS, TimeUnit.SECONDS);
		}
	}

	private void refreshFlips() {
		FlipsPanel target = panel;
		boolean linked = linked();
		SwingUtilities.invokeLater(() -> target.showStatus("Scanning..."));
		refreshPositions();
		refreshMovers();
		// Every change to the settings asks again, so an answer to other settings is out of date: drop it.
		ScanRequest asked = target.scanRequest();
		flips.fetch(asked,
				response -> {
					SwingUtilities.invokeLater(() -> {
					if (target != panel || !asked.equals(target.scanRequest())) {
						return;
					}
					target.applyCapital(linked, response.getMyCapital(), response.getMaxPositionCost(),
							response.getFlipsAtOnce());
					target.applyScanBars(linked, response.getMyMinProfit(), response.getMyMinRoi(),
							response.getMinProfitFloor(), response.getMinRoiFloor(),
							response.getMinProfitLowest(), response.getMinRoiLowest());
					target.showFlips(response.getFlips(), linked);
					});
				},
				failure -> SwingUtilities.invokeLater(() -> {
					if (target != panel || !asked.equals(target.scanRequest())) {
						return;
					}
					if (failure.isUnauthorized()) {
						target.showLinkPrompt();
					} else {
						target.showStatus(failure.getMessage());
					}
				}));
	}

	private void openItem(int itemId) {
		LinkBrowser.browse(GeUncutConfig.API_BASE + "/items/" + itemId);
	}

	private void openNews(String slug) {
		LinkBrowser.browse(newsUrl(slug));
	}

	static String newsUrl(String slug) {
		return GeUncutConfig.API_BASE + "/news/" + URLEncoder.encode(slug, StandardCharsets.UTF_8).replace("+", "%20");
	}

	private void openMovers() {
		LinkBrowser.browse(GeUncutConfig.API_BASE + "/movers");
	}

	private void openMyFlips() {
		LinkBrowser.browse(GeUncutConfig.API_BASE + "/positions");
	}

	private void refreshPositions() {
		FlipsPanel target = panel;
		if (!linked()) {
			SwingUtilities.invokeLater(() -> target.clearRefreshStatus("flips"));
			return;
		}
		positions.fetch(
				response -> {
					SwingUtilities.invokeLater(() -> {
						if (target == panel) {
							target.showActiveFlips(response);
						}
					});
				},
				failure -> {
					if (failure.isUnauthorized()) {
						stopPositionsPoll();
					}
					log.debug("event=positions_fetch_failed kind={} status={}",
							failure.getKind(), failure.getStatusCode());
					SwingUtilities.invokeLater(() -> {
						if (target == panel) {
							target.markRefreshFailed("flips");
						}
					});
				});
	}

	private void markNotFlip(long positionId) {
		api.archivePosition(positionId,
				() -> SwingUtilities.invokeLater(() -> {
					refreshPositions();
					refreshHistory();
				}),
				failure -> {
					log.debug("event=archive_position_failed id={} kind={} status={}",
							positionId, failure.getKind(), failure.getStatusCode());
					SwingUtilities.invokeLater(() -> {
						panel.markFailed("flips", "Couldn't move it to History");
						panel.markFailed("history", "Couldn't take it out");
					});
				});
	}

	private void trackPair(long sellEventId) {
		api.trackPair(sellEventId,
				() -> SwingUtilities.invokeLater(() -> {
					refreshPositions();
					refreshHistory();
				}),
				failure -> {
					log.debug("event=track_pair_failed id={} kind={} status={}",
							sellEventId, failure.getKind(), failure.getStatusCode());
					SwingUtilities.invokeLater(() -> panel.markFailed("history", "Couldn't restore"));
				});
	}

	private void restoreFlip(long positionId) {
		api.restorePosition(positionId,
				() -> SwingUtilities.invokeLater(() -> {
					refreshPositions();
					refreshHistory();
				}),
				failure -> {
					log.debug("event=restore_position_failed id={} kind={} status={}",
							positionId, failure.getKind(), failure.getStatusCode());
					SwingUtilities.invokeLater(() -> panel.markFailed("history", "Couldn't restore"));
				});
	}

	private void refreshHistory() {
		FlipsPanel target = panel;
		if (!linked()) {
			SwingUtilities.invokeLater(() -> target.clearRefreshStatus("history"));
			return;
		}
		api.fetchArchived(
				response -> SwingUtilities.invokeLater(() -> {
					if (target == panel) {
						target.showHistory(response);
					}
				}),
				failure -> {
					log.debug("event=archived_fetch_failed kind={} status={}",
							failure.getKind(), failure.getStatusCode());
					SwingUtilities.invokeLater(() -> {
						if (target == panel) {
							target.markRefreshFailed("history");
						}
					});
				});
	}

	private void refreshMovers() {
		FlipsPanel target = panel;
		api.fetchMovers(
				movers -> SwingUtilities.invokeLater(() -> {
					if (target == panel) {
						target.showMovers(movers);
					}
				}),
				failure -> log.debug("event=movers_fetch_failed kind={} status={}",
						failure.getKind(), failure.getStatusCode()));
	}

	private void linkAccount() {
		if (link.isPairing()) {
			link.openClaimPage();
			return;
		}
		link.begin(
				code -> SwingUtilities.invokeLater(() -> panel.showLinkCode(code)),
				() -> {
					startPositionsPoll();
					seedOfferPlacements();
					SwingUtilities.invokeLater(this::refreshFlips);
				},
				failure -> SwingUtilities.invokeLater(() -> panel.showStatus(failure.getMessage())));
	}
}
