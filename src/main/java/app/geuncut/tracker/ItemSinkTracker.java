package app.geuncut.tracker;

import java.time.Instant;
import javax.inject.Inject;
import javax.inject.Singleton;

import app.geuncut.dto.OfferState;
import lombok.extern.slf4j.Slf4j;

/**
 * The Grand Exchange tax item sink buys an item without the slot ever showing an offer: the slot's
 * GrandExchangeOffer stays EMPTY and the game draws the sale from separate varps. This turns those
 * varps into a synthetic "sold" offer state (one item, gross price; the server applies the tax) and,
 * when the coins are collected, an "empty" state so the next sink sale in the slot is a new offer.
 * Pure logic: the plugin reads the varps and real offers and calls {@link #onTick}.
 */
@Slf4j
@Singleton
public class ItemSinkTracker {
	public static final int SLOTS = 8;
	static final int NONE = -1;
	/** Ticks to wait after a login, hop or reconnect before the varps count as settled. */
	static final int SETTLE_TICKS = 5;

	private final OfferStateRecorder recorder;
	private final int[] known = new int[SLOTS];
	private final int[] pending = new int[SLOTS];
	private boolean armed;
	private boolean fresh;
	private int settled;

	@Inject
	public ItemSinkTracker(OfferStateRecorder recorder) {
		this.recorder = recorder;
		reset();
	}

	/** Login burst, hop or reconnect: ignore the varps until they settle. */
	public synchronized void disarm() {
		armed = false;
		settled = 0;
	}

	/** New account or plugin start: nothing is known, so whatever the varps show then was sold earlier. */
	public synchronized void reset() {
		disarm();
		fresh = true;
		for (int slot = 0; slot < SLOTS; slot++) {
			known[slot] = NONE;
			pending[slot] = NONE;
		}
	}

	/**
	 * @param items sink item id per slot, -1 (or 0) when none
	 * @param prices sink sale price per slot (gross)
	 * @param slotEmpty whether the slot's real GrandExchangeOffer is EMPTY
	 */
	public synchronized void onTick(int[] items, long[] prices, boolean[] slotEmpty, Instant now) {
		if (!armed) {
			if (++settled >= SETTLE_TICKS) {
				settle(items, slotEmpty, now);
			}
			return;
		}
		for (int slot = 0; slot < SLOTS; slot++) {
			change(slot, item(items[slot]), slotEmpty[slot], now);
			if (pending[slot] != NONE && slotEmpty[slot] && prices[slot] > 0) {
				report(slot, pending[slot], prices[slot], now);
			}
		}
	}

	// After a fresh start, a sale already showing was made before and is not reported. After a hop or
	// reconnect the slots are still known, so a change across the gap is real: a new sale or a collection.
	private void settle(int[] items, boolean[] slotEmpty, Instant now) {
		for (int slot = 0; slot < SLOTS; slot++) {
			int item = item(items[slot]);
			if (fresh) {
				known[slot] = item;
				pending[slot] = NONE;
			} else {
				change(slot, item, slotEmpty[slot], now);
			}
		}
		fresh = false;
		armed = true;
	}

	private void change(int slot, int item, boolean slotEmpty, Instant now) {
		if (item == known[slot]) {
			return;
		}
		if (known[slot] != NONE) {
			collected(slot, slotEmpty, now);
		}
		if (item != NONE) {
			pending[slot] = item;
		}
		known[slot] = item;
	}

	private void collected(int slot, boolean slotEmpty, Instant now) {
		if (pending[slot] != NONE) {
			log.debug("event=item_sink_sale_dropped slot={} item={} reason=collected_before_slot_emptied",
					slot, pending[slot]);
			pending[slot] = NONE;
		}
		// Recorded even for a sale reported before a relogin: the recorder drops a repeated EMPTY, and
		// without it a second identical sale in the slot would read as the same offer.
		if (slotEmpty) {
			recorder.record(OfferStateRecorder.emptyState(slot, now));
			log.debug("event=item_sink_collected slot={}", slot);
		}
	}

	private void report(int slot, int item, long price, Instant now) {
		pending[slot] = NONE;
		recorder.record(OfferState.builder()
				.slot(slot)
				.state("sold")
				.itemId(item)
				.side("sell")
				.priceEach(price)
				.quantityTotal(1)
				.quantityFilled(1)
				.spent(price)
				.observedAt(now.toString())
				.build());
		log.debug("event=item_sink_sale slot={} item={} price={}", slot, item, price);
	}

	private static int item(int varp) {
		return varp > 0 ? varp : NONE;
	}
}
