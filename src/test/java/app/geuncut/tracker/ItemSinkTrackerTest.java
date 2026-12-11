package app.geuncut.tracker;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import app.geuncut.dto.OfferState;
import app.geuncut.tracker.impl.InMemoryOfferLog;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

public class ItemSinkTrackerTest {
	private static final long ACCOUNT = 4242L;
	private static final int HELM = 26382;
	private static final int MASK = 27226;
	private static final long PRICE = 5_000_000L;
	private static final Instant T0 = Instant.parse("2026-12-11T12:00:00Z");

	private InMemoryOfferLog log;
	private ItemSinkTracker tracker;
	private int[] items;
	private long[] prices;
	private boolean[] empty;

	@Before
	public void setUp() {
		log = new InMemoryOfferLog();
		OfferStateRecorder recorder = new OfferStateRecorder(log, mock(BuyLimitTracker.class));
		recorder.setInstallId("install-1");
		recorder.onLoggedIn(ACCOUNT);
		tracker = new ItemSinkTracker(recorder);
		items = new int[ItemSinkTracker.SLOTS];
		prices = new long[ItemSinkTracker.SLOTS];
		empty = new boolean[ItemSinkTracker.SLOTS];
		Arrays.fill(items, -1);
		Arrays.fill(empty, true);
	}

	private void tick() {
		tracker.onTick(items, prices, empty, T0);
	}

	private void settle() {
		for (int i = 0; i < ItemSinkTracker.SETTLE_TICKS; i++) {
			tick();
		}
	}

	private List<OfferState> logged() {
		return log.read(Long.toString(ACCOUNT), 0, Integer.MAX_VALUE).getEntries();
	}

	private void sink(int slot, int item, long price) {
		items[slot] = item;
		prices[slot] = price;
	}

	@Test
	public void aSinkSaleIsBookedAsOneSoldItemAtTheGrossPrice() {
		settle();
		sink(2, HELM, 17_000_000L);
		tick();
		assertEquals(1, logged().size());
		OfferState sold = logged().get(0);
		assertEquals("sold", sold.getState());
		assertEquals("sell", sold.getSide());
		assertEquals(2, sold.getSlot());
		assertEquals(HELM, sold.getItemId());
		assertEquals(17_000_000L, sold.getPriceEach());
		assertEquals(1, sold.getQuantityTotal());
		assertEquals(1, sold.getQuantityFilled());
		assertEquals(17_000_000L, sold.getSpent());
	}

	@Test
	public void aSaleIsBookedOnlyOnceWhileItStaysUncollected() {
		settle();
		sink(0, HELM, PRICE);
		tick();
		tick();
		tick();
		assertEquals(1, logged().size());
	}

	@Test
	public void aSaleAlreadyThereAtLoginIsNotBooked() {
		sink(3, HELM, PRICE);
		settle();
		tick();
		assertTrue(logged().isEmpty());
	}

	@Test
	public void collectingASaleKnownFromLoginRecordsOnlyAnEmpty() {
		sink(3, HELM, PRICE);
		settle();
		items[3] = -1;
		tick();
		assertEquals(1, logged().size());
		assertEquals("empty", logged().get(0).getState());
		assertEquals(3, logged().get(0).getSlot());
	}

	@Test
	public void aSecondIdenticalSaleAfterARelogBooks() {
		settle();
		sink(3, HELM, PRICE);
		tick();
		tracker.reset();
		settle();
		items[3] = -1;
		tick();
		sink(3, HELM, PRICE);
		tick();
		assertEquals(3, logged().size());
		assertEquals("sold", logged().get(0).getState());
		assertEquals("empty", logged().get(1).getState());
		assertEquals("sold", logged().get(2).getState());
	}

	@Test
	public void zeroInTheItemVarpIsNoSale() {
		java.util.Arrays.fill(items, 0);
		settle();
		tick();
		assertTrue(logged().isEmpty());
		sink(2, HELM, PRICE);
		tick();
		assertEquals(1, logged().size());
		assertEquals(HELM, logged().get(0).getItemId());
	}

	@Test
	public void collectingBooksAnEmptyStateSoTheSameSaleCanBookAgain() {
		settle();
		sink(1, HELM, PRICE);
		tick();
		items[1] = -1;
		tick();
		sink(1, HELM, PRICE);
		tick();
		assertEquals(3, logged().size());
		assertEquals("sold", logged().get(0).getState());
		assertEquals("empty", logged().get(1).getState());
		assertEquals(1, logged().get(1).getSlot());
		assertEquals("sold", logged().get(2).getState());
	}

	@Test
	public void theCollectionEmptyIsSentBeforeTheNextSaleInTheSameTick() {
		settle();
		sink(1, HELM, PRICE);
		tick();
		sink(1, MASK, 6_000_000L);
		tick();
		assertEquals(3, logged().size());
		assertEquals("empty", logged().get(1).getState());
		assertEquals(MASK, logged().get(2).getItemId());
	}

	@Test
	public void aSaleWhileTheRealOfferIsStillThereWaitsUntilTheSlotIsEmpty() {
		settle();
		empty[4] = false;
		sink(4, HELM, PRICE);
		tick();
		tick();
		assertTrue(logged().isEmpty());
		empty[4] = true;
		tick();
		assertEquals(1, logged().size());
		assertEquals(4, logged().get(0).getSlot());
		tick();
		assertEquals(1, logged().size());
	}

	@Test
	public void aSaleWaitsForItsPrice() {
		settle();
		items[0] = HELM;
		tick();
		assertTrue(logged().isEmpty());
		prices[0] = PRICE;
		tick();
		assertEquals(PRICE, logged().get(0).getPriceEach());
	}

	@Test
	public void noEmptyIsSentWhenARealOfferHoldsTheSlotAtCollection() {
		settle();
		sink(0, HELM, PRICE);
		tick();
		items[0] = -1;
		empty[0] = false;
		tick();
		assertEquals(1, logged().size());
	}

	@Test
	public void varpsReadingEmptyDuringAHopDoNotBookAnEmptyThenASecondSale() {
		settle();
		sink(0, HELM, PRICE);
		tick();
		tracker.disarm();
		items[0] = -1;
		tick();
		sink(0, HELM, PRICE);
		settle();
		tick();
		assertEquals(1, logged().size());
		assertEquals("sold", logged().get(0).getState());
	}

	@Test
	public void aSaleThatLandsDuringAHopIsBookedOnceTheVarpsSettle() {
		settle();
		tracker.disarm();
		sink(5, HELM, PRICE);
		settle();
		tick();
		assertEquals(1, logged().size());
		assertEquals(5, logged().get(0).getSlot());
		assertEquals("sold", logged().get(0).getState());
	}

	@Test
	public void aCollectionDuringAHopIsBookedOnceTheVarpsSettle() {
		settle();
		sink(0, HELM, PRICE);
		tick();
		tracker.disarm();
		items[0] = -1;
		settle();
		assertEquals(2, logged().size());
		assertEquals("empty", logged().get(1).getState());
	}

	@Test
	public void aSaleWaitingForItsSlotSurvivesAHop() {
		settle();
		empty[6] = false;
		sink(6, HELM, PRICE);
		tick();
		tracker.disarm();
		settle();
		assertTrue(logged().isEmpty());
		empty[6] = true;
		tick();
		assertEquals(1, logged().size());
	}

	@Test
	public void resetForgetsEverythingSoANewAccountStartsClean() {
		settle();
		empty[6] = false;
		sink(6, HELM, PRICE);
		tick();
		tracker.reset();
		empty[6] = true;
		settle();
		tick();
		assertTrue(logged().isEmpty());
	}
}
