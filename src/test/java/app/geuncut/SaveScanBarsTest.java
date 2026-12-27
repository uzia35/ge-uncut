package app.geuncut;

import app.geuncut.config.GeUncutConfig;
import app.geuncut.ui.FlipsPanel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;
import static org.mockito.Mockito.*;

public class SaveScanBarsTest {
	private void saves(String scan, String profitKey, String roiKey) throws Exception {
		FlipsPanel panel = mock(FlipsPanel.class);
		when(panel.selectedScan()).thenReturn(scan);
		when(panel.selectedMinProfit()).thenReturn(1_000_000L);
		when(panel.selectedMinRoi()).thenReturn(null);
		ConfigManager store = mock(ConfigManager.class);
		GeUncutPlugin plugin = new GeUncutPlugin();
		put(plugin, "panel", panel);
		put(plugin, "configManager", store);
		Method save = GeUncutPlugin.class.getDeclaredMethod("saveScanBars");
		save.setAccessible(true);
		save.invoke(plugin);
		verify(store).setConfiguration(GeUncutConfig.GROUP, profitKey, 1_000_000L);
		verify(store).setConfiguration(GeUncutConfig.GROUP, roiKey, -1.0);
		verifyNoMoreInteractions(store);
	}

	private static void put(Object target, String name, Object value) throws Exception {
		Field field = GeUncutPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}

	@Test
	public void eachScanSavesItsOwnBars() throws Exception {
		saves("standard", "minProfit", "minRoi");
		saves("swing", "swingMinProfit", "swingMinRoi");
		saves("value", "highVolumeMinProfit", "highVolumeMinRoi");
	}
}
