package app.geuncut.dto;

import com.google.gson.annotations.SerializedName;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NewsSignal {
	private final String direction;
	private final Integer confidence;

	@SerializedName("article_slug")
	private final String articleSlug;

	@SerializedName("article_title")
	private final String articleTitle;
}
