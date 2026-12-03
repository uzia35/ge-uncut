package app.geuncut.dto;

import com.google.gson.annotations.SerializedName;
import lombok.Value;

@Value
public class Horizon {
	/** Days. Read as a decimal so the server can later send hours (0.125); it sends whole days while 1.6.0 is in use. */
	@SerializedName("recommended_days")
	private final double recommendedDays;

	/** When the flip should be sold by (ISO-8601). Only High Volume sends one. */
	@SerializedName("finish_by")
	private final String finishBy;
}
