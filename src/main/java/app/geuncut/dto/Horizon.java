package app.geuncut.dto;

import com.google.gson.annotations.SerializedName;
import lombok.Value;

@Value
public class Horizon {
	/** Days, possibly a fraction: a Fast Fill scalp holds for hours, not whole days. */
	@SerializedName("recommended_days")
	private final double recommendedDays;

	/** When the flip should be sold by (ISO-8601). Only High Volume sends one. */
	@SerializedName("finish_by")
	private final String finishBy;
}
