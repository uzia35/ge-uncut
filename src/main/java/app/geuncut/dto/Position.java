package app.geuncut.dto;

import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Position {
	private final long id;

	@SerializedName("item_id")
	private final int itemId;

	@SerializedName("item_name")
	private final String name;

	@SerializedName("account_hash")
	private final String accountHash;

	private final long quantity;

	@SerializedName("buy_price")
	private final long buyPrice;

	@SerializedName("sold_qty")
	private final Long soldQty;

	@SerializedName("sold_avg_price")
	private final Long soldAvgPrice;

	@SerializedName("realized_profit")
	private final Long realizedProfit;

	@SerializedName("tax_paid")
	private final Long taxPaid;

	/** Coins paid to make this flip's bonds tradeable again; null on anything else. */
	@SerializedName("conversion_fee_total")
	private final Long conversionFeeTotal;

	/** What the player said each bond cost to convert; null means the estimate applies. */
	@SerializedName("bond_fee_paid_each")
	private final Long bondFeePaidEach;

	@SerializedName("exit_price")
	private final Long exitPrice;

	@SerializedName("closed_at")
	private final String closedAt;

	@SerializedName("target_sell_price")
	private final Long targetSellPrice;

	@SerializedName("opened_at")
	private final String openedAt;

	private final HistoryBreakdown breakdown;
}
