package app.geuncut.ui;

import app.geuncut.dto.GeOffer;
import app.geuncut.dto.Position;

/** The few numbers a working offer shows, worked out from what the game reported. */
final class OfferMath {
	private static final long TAX_FREE_BELOW = 50;
	private static final long TAX_CAP = 5_000_000;

	private OfferMath() {
	}

	/** The GE tax on one item sold at {@code price}: 2%, rounded down, capped at 5M, none under 50 gp. */
	static long geTax(long price) {
		if (price < TAX_FREE_BELOW) {
			return 0;
		}
		return Math.min(price / 50, TAX_CAP);
	}

	/** What each filled item really cost or paid, or null while nothing has filled. */
	static Long pricePerItem(GeOffer offer) {
		if (offer.getQuantityFilled() <= 0 || offer.getSpent() <= 0) {
			return null;
		}
		return offer.getSpent() / offer.getQuantityFilled();
	}

	/**
	 * Profit already made on a sell offer, after tax: the open position's realized profit when the server
	 * has booked sales, otherwise worked out from this offer's own fills against the position's buy price.
	 * Null when there is no position or nothing has sold yet.
	 */
	static Long madeSoFar(GeOffer sell, Position position) {
		if (position == null) {
			return null;
		}
		if (position.getSoldQty() != null && position.getSoldQty() > 0 && position.getRealizedProfit() != null) {
			return position.getRealizedProfit();
		}
		Long each = pricePerItem(sell);
		if (each == null) {
			return null;
		}
		return (each - geTax(each) - position.getBuyPrice()) * sell.getQuantityFilled();
	}
}
