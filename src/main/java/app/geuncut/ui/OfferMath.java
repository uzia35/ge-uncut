package app.geuncut.ui;

import java.util.Set;

import app.geuncut.dto.GeOffer;
import app.geuncut.dto.Position;

/** The few numbers a working offer shows, worked out from what the game reported. */
final class OfferMath {
	private static final long TAX_FREE_BELOW = 50;
	private static final long TAX_CAP = 5_000_000;
	private static final int BOND_ITEM_ID = 13190;

	/**
	 * Items the Grand Exchange never taxes, by exact GE item name. Copied 2026-12-08 from the server's
	 * backend/app/domain/tax_exempt.py (TAX_EXEMPT_ITEM_NAMES), which mirrors the tax-exemption list in the
	 * Grand Exchange tax section of the OSRS Wiki. Keep it in step with that file.
	 */
	private static final Set<String> TAX_EXEMPT = Set.of(
			"Old school bond",
			"Chisel",
			"Gardening trowel",
			"Glassblowing pipe",
			"Hammer",
			"Needle",
			"Pestle and mortar",
			"Rake",
			"Saw",
			"Secateurs",
			"Seed dibber",
			"Shears",
			"Spade",
			"Watering can",
			"Bronze arrow",
			"Bronze dart",
			"Iron arrow",
			"Iron dart",
			"Mind rune",
			"Steel arrow",
			"Steel dart",
			"Bass",
			"Bread",
			"Cake",
			"Cooked chicken",
			"Cooked meat",
			"Herring",
			"Lobster",
			"Mackerel",
			"Meat pie",
			"Pike",
			"Salmon",
			"Shrimps",
			"Tuna",
			"Ardougne teleport (tablet)",
			"Camelot teleport (tablet)",
			"Civitas illa fortis teleport",
			"Falador teleport (tablet)",
			"Kourend castle teleport (tablet)",
			"Lumbridge teleport (tablet)",
			"Teleport to house (tablet)",
			"Varrock teleport (tablet)",
			"Games necklace(8)",
			"Ring of dueling(8)",
			"Energy potion(1)",
			"Energy potion(2)",
			"Energy potion(3)",
			"Energy potion(4)");

	private OfferMath() {
	}

	/**
	 * The GE tax on one item sold at {@code price}: 2%, rounded down, capped at 5M, none under 50 gp and
	 * none on the exempt items.
	 */
	static long geTax(long price, String itemName) {
		if (price < TAX_FREE_BELOW || (itemName != null && TAX_EXEMPT.contains(itemName))) {
			return 0;
		}
		return Math.min(price / 50, TAX_CAP);
	}

	/** What each filled item really cost or paid, rounded half up like the server, or null while nothing has filled. */
	static Long pricePerItem(GeOffer offer) {
		long filled = offer.getQuantityFilled();
		if (filled <= 0 || offer.getSpent() <= 0) {
			return null;
		}
		return (2 * offer.getSpent() + filled) / (2 * filled);
	}

	/**
	 * The coins to make one bond tradeable again: what the player said they paid, else the server's estimate
	 * (bond.py), 10% of the midpoint of the buy and sell prices, rounded half up. 0 for every other item.
	 */
	static long bondFee(Position position, long sellPrice) {
		if (position.getItemId() != BOND_ITEM_ID) {
			return 0;
		}
		return position.getBondFeePaidEach() != null ? position.getBondFeePaidEach()
				: (position.getBuyPrice() + sellPrice + 10) / 20;
	}

	/**
	 * Profit made so far on a sell offer, after tax and any bond fee, from this offer's own fills against the
	 * position's buy price. Items sold beyond the ones this flip bought are not its profit. Null when there is
	 * no position or nothing has sold yet.
	 */
	static Long madeSoFar(GeOffer sell, Position position, String itemName) {
		Long each = pricePerItem(sell);
		if (position == null || each == null) {
			return null;
		}
		long sold = Math.min(sell.getQuantityFilled(), position.getQuantity());
		return (each - geTax(each, itemName) - bondFee(position, each) - position.getBuyPrice()) * sold;
	}
}
