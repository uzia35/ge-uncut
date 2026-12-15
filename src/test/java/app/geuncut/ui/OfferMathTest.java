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
		assertEquals(0, OfferMath.geTax(49, "Dragon bones"));
		assertEquals(1, OfferMath.geTax(50, "Dragon bones"));
		assertEquals(1, OfferMath.geTax(99, "Dragon bones"));
		assertEquals(420, OfferMath.geTax(21_000, "Dragon bones"));
		assertEquals(5_000_000, OfferMath.geTax(250_000_000, "Dragon bones"));
		assertEquals(5_000_000, OfferMath.geTax(2_147_483_647L, "Dragon bones"));
	}

	@Test
	public void exemptItemsAreNeverTaxed() {
		assertEquals(0, OfferMath.geTax(10_000_000, "Old school bond"));
		assertEquals(0, OfferMath.geTax(900, "Varrock teleport (tablet)"));
		assertEquals(0, OfferMath.geTax(1_000, "Lobster"));
		assertEquals(20, OfferMath.geTax(1_000, "Shark"));
		assertEquals(20, OfferMath.geTax(1_000, null));
	}

	@Test
	public void pricePerItemRoundsHalfUpLikeTheServer() {
		assertEquals(Long.valueOf(3_059), OfferMath.pricePerItem(sell(2_550, 7_800_000)));
		assertEquals(Long.valueOf(3), OfferMath.pricePerItem(sell(3, 10)));
		assertEquals(Long.valueOf(2), OfferMath.pricePerItem(sell(2, 3)));
		assertEquals(Long.valueOf(3), OfferMath.pricePerItem(sell(2, 5)));
		assertNull("nothing filled yet", OfferMath.pricePerItem(sell(0, 0)));
		assertNull("filled but no coins reported", OfferMath.pricePerItem(sell(10, 0)));
	}

	@Test
	public void madeSoFarComesFromTheOffersOwnFillsAfterTax() {
		// 500 filled for 10.5M: 21,000 each, 420 tax each, 20,065 bought at => 515 each => 257,500.
		assertEquals(Long.valueOf(257_500), OfferMath.madeSoFar(sell(500, 10_500_000), position().build(), "Dragon bones"));
		// A sale below the buy price is a loss, and the tax still comes off.
		assertEquals(Long.valueOf(-138_000),
				OfferMath.madeSoFar(sell(100, 1_900_000), position().buyPrice(20_000).build(), "Dragon bones"));
		// A booked realized profit on the position is deliberately not used: one source only.
		Position booked = position().soldQty(400L).soldAvgPrice(21_010L).realizedProfit(210_000L).build();
		assertEquals(Long.valueOf(257_500), OfferMath.madeSoFar(sell(500, 10_500_000), booked, "Dragon bones"));
	}

	@Test
	public void madeSoFarSkipsTaxOnExemptItems() {
		assertEquals(Long.valueOf(100 * (1_000 - 900)),
				OfferMath.madeSoFar(sell(100, 100_000), position().buyPrice(900).build(), "Varrock teleport (tablet)"));
	}

	@Test
	public void madeSoFarStopsAtTheItemsTheFlipBought() {
		// 100 bought for the flip, 150 sold in one offer: the other 50 came from the bank.
		assertEquals(Long.valueOf(100 * (21_000 - 420 - 20_065)),
				OfferMath.madeSoFar(sell(150, 3_150_000), position().quantity(100).build(), "Dragon bones"));
	}

	@Test
	public void madeSoFarTakesOffTheBondFeeTheServerTakesOff() {
		Position.PositionBuilder bond = position().itemId(13190).quantity(1).buyPrice(10_000_000);
		GeOffer sale = sell(1, 12_000_000);
		assertEquals("estimated at 10% of the midpoint", Long.valueOf(900_000),
				OfferMath.madeSoFar(sale, bond.build(), "Old school bond"));
		assertEquals("what the player said they paid", Long.valueOf(1_000_000),
				OfferMath.madeSoFar(sale, bond.bondFeePaidEach(1_000_000L).build(), "Old school bond"));
		assertEquals("bought already tradeable", Long.valueOf(2_000_000),
				OfferMath.madeSoFar(sale, bond.bondFeePaidEach(0L).build(), "Old school bond"));
	}

	@Test
	public void madeSoFarIsOmittedWhenItCannotBeWorkedOut() {
		assertNull("no matching position", OfferMath.madeSoFar(sell(500, 10_500_000), null, "Dragon bones"));
		assertNull("nothing sold yet", OfferMath.madeSoFar(sell(0, 0), position().build(), "Dragon bones"));
	}
}
