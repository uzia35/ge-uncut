package app.geuncut.ui;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import app.geuncut.dto.HistoryBreakdown;
import app.geuncut.dto.Position;

/** The lines of a flipped History card: what sold, what was bought, the GE tax, any bond fee and what was made. */
final class Receipt {
	private static final NumberFormat GP = NumberFormat.getIntegerInstance();
	private static final String MINUS = "−";

	enum Kind {
		/** A total: Sold, Bought, GE tax, Bond conversion. */
		HEAD,
		/** A grey line under a total. */
		SUB,
		/** The bottom line. */
		MADE
	}

	static final class Line {
		final Kind kind;
		final String label;
		final String value;
		/** The made amount on the MADE line, for its colour. */
		final Long amount;
		/** True on the GE tax heading, which carries the "?" tip. */
		final boolean taxHelp;

		private Line(Kind kind, String label, String value, Long amount, boolean taxHelp) {
			this.kind = kind;
			this.label = label;
			this.value = value;
			this.amount = amount;
			this.taxHelp = taxHelp;
		}
	}

	private Receipt() {
	}

	/** The receipt for a flipped position: the full breakdown when the server sent one, a compact summary if not. */
	static List<Line> of(Position position) {
		HistoryBreakdown breakdown = position.getBreakdown();
		boolean hasGroups = breakdown != null && (!usable(breakdown.getSales()).isEmpty()
				|| !usableBuys(breakdown.getBuys()).isEmpty());
		List<Line> lines = hasGroups ? full(breakdown) : compact(position);
		Long conversion = position.getConversionFeeTotal();
		if (conversion != null && conversion > 0) {
			lines.add(new Line(Kind.HEAD, "Bond conversion", negative(conversion), null, false));
		}
		Long made = position.getRealizedProfit();
		lines.add(new Line(Kind.MADE, "Made", made == null ? "—" : signed(made), made, false));
		return lines;
	}

	private static List<Line> full(HistoryBreakdown breakdown) {
		List<Line> lines = new ArrayList<>();
		List<HistoryBreakdown.Sale> sales = usable(breakdown.getSales());
		sales.sort(Comparator.comparingLong((HistoryBreakdown.Sale s) -> s.getQuantity() * s.getPrice()).reversed());
		long sold = 0;
		for (HistoryBreakdown.Sale sale : sales) {
			sold += sale.getQuantity() * sale.getPrice();
		}
		lines.add(new Line(Kind.HEAD, "Sold", GP.format(sold), null, false));
		for (HistoryBreakdown.Sale sale : sales) {
			lines.add(sub(sale.getQuantity(), sale.getPrice(), sale.getQuantity() * sale.getPrice()));
		}

		List<HistoryBreakdown.Buy> buys = usableBuys(breakdown.getBuys());
		buys.sort(Comparator.comparingLong((HistoryBreakdown.Buy b) -> b.getQuantity() * b.getPrice()).reversed());
		long bought = 0;
		for (HistoryBreakdown.Buy buy : buys) {
			bought += buy.getQuantity() * buy.getPrice();
		}
		lines.add(new Line(Kind.HEAD, "Bought", negative(bought), null, false));
		for (HistoryBreakdown.Buy buy : buys) {
			lines.add(sub(buy.getQuantity(), buy.getPrice(), buy.getQuantity() * buy.getPrice()));
		}

		long tax = 0;
		long freeUnits = 0;
		List<Line> taxLines = new ArrayList<>();
		for (HistoryBreakdown.Sale sale : sales) {
			long each = sale.getTaxEach() == null ? 0 : sale.getTaxEach();
			if (each > 0) {
				tax += sale.getQuantity() * each;
				taxLines.add(new Line(Kind.SUB, GP.format(sale.getQuantity()) + " × " + GP.format(each) + " gp",
						GP.format(sale.getQuantity() * each), null, false));
			} else {
				freeUnits += sale.getQuantity();
			}
		}
		lines.add(new Line(Kind.HEAD, "GE tax", negative(tax), null, true));
		lines.addAll(taxLines);
		if (freeUnits > 0) {
			lines.add(new Line(Kind.SUB, GP.format(freeUnits) + " " + freeLabel(breakdown.getTaxFreeReason()), "0", null,
					false));
		}
		return lines;
	}

	private static String freeLabel(String reason) {
		if ("under_50".equals(reason)) {
			return "under 50 gp";
		}
		return "exempt".equals(reason) ? "tax-free item" : "tax-free";
	}

	private static List<Line> compact(Position position) {
		List<Line> lines = new ArrayList<>();
		lines.add(new Line(Kind.HEAD, "Bought", GP.format(position.getQuantity()) + " × " + GP.format(position.getBuyPrice()),
				null, false));
		boolean avg = position.getSoldQty() != null && position.getSoldQty() > 0 && position.getSoldAvgPrice() != null;
		Long price = avg ? position.getSoldAvgPrice() : position.getExitPrice();
		long qty = position.getSoldQty() != null && position.getSoldQty() > 0 ? position.getSoldQty() : position.getQuantity();
		lines.add(new Line(Kind.HEAD, "Sold", price == null ? "—" : GP.format(qty) + " × " + GP.format(price) + (avg ? " avg" : ""),
				null, false));
		if (position.getTaxPaid() != null) {
			lines.add(new Line(Kind.HEAD, "GE tax", negative(position.getTaxPaid()), null, true));
		}
		return lines;
	}

	private static Line sub(long quantity, long price, long total) {
		return new Line(Kind.SUB, GP.format(quantity) + " × " + GP.format(price), GP.format(total), null,
				false);
	}

	private static List<HistoryBreakdown.Sale> usable(List<HistoryBreakdown.Sale> sales) {
		List<HistoryBreakdown.Sale> kept = new ArrayList<>();
		if (sales != null) {
			for (HistoryBreakdown.Sale sale : sales) {
				if (sale != null && sale.getQuantity() != null && sale.getPrice() != null && sale.getQuantity() > 0) {
					kept.add(sale);
				}
			}
		}
		return kept;
	}

	private static List<HistoryBreakdown.Buy> usableBuys(List<HistoryBreakdown.Buy> buys) {
		List<HistoryBreakdown.Buy> kept = new ArrayList<>();
		if (buys != null) {
			for (HistoryBreakdown.Buy buy : buys) {
				if (buy != null && buy.getQuantity() != null && buy.getPrice() != null && buy.getQuantity() > 0) {
					kept.add(buy);
				}
			}
		}
		return kept;
	}

	private static String negative(long amount) {
		return amount == 0 ? "0" : MINUS + GP.format(amount);
	}

	private static String signed(long amount) {
		return (amount >= 0 ? "+" : MINUS) + GP.format(Math.abs(amount));
	}
}
