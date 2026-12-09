package app.geuncut.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import lombok.Builder;
import lombok.Value;

/** What a finished flip was made of: the sale and buy groups and why some units paid no GE tax. */
@Value
@Builder
public class HistoryBreakdown {
	private final List<Sale> sales;

	private final List<Buy> buys;

	/** "under_50", "exempt" or null. */
	@SerializedName("tax_free_reason")
	private final String taxFreeReason;

	@Value
	@Builder
	public static class Sale {
		private final Long quantity;

		private final Long price;

		@SerializedName("tax_each")
		private final Long taxEach;
	}

	@Value
	@Builder
	public static class Buy {
		private final Long quantity;

		private final Long price;
	}
}
