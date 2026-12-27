package app.geuncut.dto;

import java.util.List;

import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class FlipsResponse {
	private final List<Flip> flips;

	@SerializedName("my_capital")
	private final Long myCapital;

	@SerializedName("my_min_profit")
	private final Long myMinProfit;

	@SerializedName("my_min_roi")
	private final Double myMinRoi;

	@SerializedName("min_profit_floor")
	private final Long minProfitFloor;

	@SerializedName("min_roi_floor")
	private final Double minRoiFloor;

	/** The lowest bars this scan accepts; it raises anything lower to them. */
	@SerializedName("min_profit_lowest")
	private final long minProfitLowest;

	@SerializedName("min_roi_lowest")
	private final double minRoiLowest;

	/** The most gold this scan puts in one flip; null when it has no limit. */
	@SerializedName("max_position_cost")
	private final Long maxPositionCost;

	/** How many flips this scan splits the capital over; 1 when each flip is sized to all of it. */
	@SerializedName("flips_at_once")
	private final int flipsAtOnce;
}
