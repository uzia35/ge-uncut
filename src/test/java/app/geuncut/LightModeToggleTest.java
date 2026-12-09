package app.geuncut;

import app.geuncut.config.GeUncutConfig;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class LightModeToggleTest {
	@Test
	public void flipsTheExistingLightModeConfigItemBothWays() {
		ConfigManager manager = mock(ConfigManager.class);
		GeUncutConfig config = mock(GeUncutConfig.class);

		when(config.lightMode()).thenReturn(false);
		GeUncutPlugin.flipLightMode(manager, config);
		verify(manager).setConfiguration(GeUncutConfig.GROUP, "lightMode", true);

		when(config.lightMode()).thenReturn(true);
		GeUncutPlugin.flipLightMode(manager, config);
		verify(manager).setConfiguration(GeUncutConfig.GROUP, "lightMode", false);
	}
}
