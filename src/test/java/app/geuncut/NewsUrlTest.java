package app.geuncut;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class NewsUrlTest {
	@Test
	public void opensTheArticleOnTheSite() {
		assertEquals("https://geuncut.app/news/dragon-bones-update", GeUncutPlugin.newsUrl("dragon-bones-update"));
	}

	@Test
	public void theSlugIsEncodedAsOnePathSegment() {
		assertEquals("https://geuncut.app/news/a%20b%2Fc%3Fd", GeUncutPlugin.newsUrl("a b/c?d"));
	}
}
