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
	/** Ticks to wait after a (re)login, hop or loading screen before the varps count as settled. */
	static final int SETTLE_TICKS = 2;

	private final OfferStateRecorder recorder;
	private final int[] known = new int[SLOTS];
	private final int[] pending = new int[SLOTS];
	private final boolean[] reported = new boolean[SLOTS];
	private boolean armed;
	private int settled;

	@Inject
	public ItemSinkTracker(OfferStateRecorder recorder) {
		this.recorder = recorder;
		reset();
	}

	/** Not in a stable logged-in state (hop, loading, login burst): ignore the varps until they settle. */
	public synchronized void disarm() {
		armed = false;
		settled = 0;
	}

	/** Account gone: forget everything. */
	public synchronized void reset() {
		disarm();
		for (int slot = 0; slot < SLOTS; slot++) {
			known[slot] = NONE;
			pending[slot] = NONE;
			reported[slot] = false;
		}
	}

	/**
	 * @param items sink item id per slot, -1 when none
	 * @param prices sink sale price per slot (gross)
	 * @param slotEmpty whether the slot's real GrandExchangeOffer is EMPTY
	 */
	public synchronized void onTick(int[] items, long[] prices, boolean[] slotEmpty, Instant now) {
		if (!armed) {
			if (++settled >= SETTLE_TICKS) {
				snapshot(items, slotEmpty, now);
			}
			return;
		}
		for (int slot = 0; slot < SLOTS; slot++) {
			int item = items[slot];
			if (item != known[slot]) {
				if (known[slot] != NONE) {
					collected(slot, slotEmpty[slot], now);
				}
				if (item != NONE) {
					pending[slot] = item;
				}
				known[slot] = item;
			}
			if (pending[slot] != NONE && slotEmpty[slot] && prices[slot] > 0) {
				report(slot, pending[slot], prices[slot], now);
			}
		}
	}

	// Sales already there when the varps settled were made earlier and are not reported again; a sale
	// that was still waiting for its real slot to empty before the hop is kept.
	private void snapshot(int[] items, boolean[] slotEmpty, Instant now) {
		for (int slot = 0; slot < SLOTS; slot++) {
			if (known[slot] != NONE && items[slot] == NONE) {
				collected(slot, slotEmpty[slot], now);
			}
			if (pending[slot] != items[slot]) {
				pending[slot] = NONE;
			}
			known[slot] = items[slot];
		}
		armed = true;
	}

	private void collected(int slot, boolean slotEmpty, Instant now) {
		pending[slot] = NONE;
		if (reported[slot] && slotEmpty) {
			recorder.record(OfferStateRecorder.emptyState(slot, now));
			log.debug("event=item_sink_collected slot={}", slot);
		}
		reported[slot] = false;
	}

	private void report(int slot, int item, long price, Instant now) {
		pending[slot] = NONE;
		reported[slot] = true;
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
}
