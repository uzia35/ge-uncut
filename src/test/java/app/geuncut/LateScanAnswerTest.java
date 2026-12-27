package app.geuncut;

import app.geuncut.api.ApiFailure;
import app.geuncut.api.GeUncutApi;
import app.geuncut.config.GeUncutConfig;
import app.geuncut.dto.Flip;
import app.geuncut.dto.FlipsResponse;
import app.geuncut.dto.ScanRequest;
import app.geuncut.service.FlipsService;
import app.geuncut.ui.FlipsPanel;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import org.junit.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class LateScanAnswerTest {
	private static final ScanRequest STANDARD = ScanRequest.of("standard");
	private static final ScanRequest SWING = ScanRequest.of("swing");

	private final FlipsPanel panel = mock(FlipsPanel.class);
	private Consumer<FlipsResponse> answer;
	private Consumer<ApiFailure> fail;

	@SuppressWarnings("unchecked")
	private void askFor(ScanRequest request) throws Exception {
		GeUncutPlugin plugin = new GeUncutPlugin();
		GeUncutConfig config = mock(GeUncutConfig.class);
		when(config.apiToken()).thenReturn("");
		FlipsService flips = mock(FlipsService.class);
		doAnswer(call -> {
			answer = call.getArgument(1);
			fail = call.getArgument(2);
			return null;
		}).when(flips).fetch(eq(request), any(), any());
		put(plugin, "config", config);
		put(plugin, "api", mock(GeUncutApi.class));
		put(plugin, "flips", flips);
		put(plugin, "panel", panel);
		when(panel.scanRequest()).thenReturn(request);
		java.lang.reflect.Method refresh = GeUncutPlugin.class.getDeclaredMethod("refreshFlips");
		refresh.setAccessible(true);
		refresh.invoke(plugin);
		SwingUtilities.invokeAndWait(() -> { });
		clearInvocations(panel);
	}

	private static void put(Object target, String name, Object value) throws Exception {
		java.lang.reflect.Field field = GeUncutPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(target, value);
	}

	@Test
	public void anAnswerToTheSettingsOnScreenIsShown() throws Exception {
		askFor(SWING);
		List<Flip> found = List.of(Flip.builder().name("Uncut ruby").build());
		answer.accept(FlipsResponse.builder().flips(found).flipsAtOnce(8).maxPositionCost(6_250_000L).build());
		SwingUtilities.invokeAndWait(() -> { });
		verify(panel).applyCapital(false, null, 6_250_000L, 8);
		verify(panel).showFlips(found, false);
	}

	@Test
	public void anAnswerToAnEarlierScanIsDropped() throws Exception {
		askFor(STANDARD);
		when(panel.scanRequest()).thenReturn(SWING);
		answer.accept(FlipsResponse.builder().flips(List.of()).flipsAtOnce(1).build());
		fail.accept(ApiFailure.network("offline"));
		SwingUtilities.invokeAndWait(() -> { });
		verify(panel, never()).applyCapital(anyBoolean(), any(), any(), anyInt());
		verify(panel, never()).showFlips(any(), anyBoolean());
		verify(panel, never()).showStatus(any());
	}
}
