package app.geuncut.dto;

import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PositionsSummary {
	@SerializedName("today_realized")
	private final long todayRealized;

	@SerializedName("total_realized")
	private final long totalRealized;

	private final int flips;

	@SerializedName("win_rate")
	private final Double winRate;
}
