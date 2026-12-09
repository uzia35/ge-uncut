package app.geuncut.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;
import net.runelite.client.ui.ColorScheme;

final class Theme {
	private Theme() {
	}

	// RuneLite's own panel greys (ColorScheme), so the panel blends with other plugins' panels.
	static final Color SURFACE = ColorScheme.DARK_GRAY_COLOR;
	static final Color RAISED = ColorScheme.DARKER_GRAY_COLOR;
	static final Color HOVER = ColorScheme.DARKER_GRAY_HOVER_COLOR;
	static final Color LINE = ColorScheme.BORDER_COLOR;
	static final Color LINE_STRONG = ColorScheme.MEDIUM_GRAY_COLOR;
	static final Color INK = ColorScheme.TEXT_COLOR;
	static final Color WHITE = new Color(0xFF, 0xFF, 0xFF);
	static final Color MUTED = ColorScheme.LIGHT_GRAY_COLOR;
	static final Color FAINT = new Color(0x8C, 0x8C, 0x8C);
	static final Color UP = new Color(0x9C, 0xC5, 0xA8);
	static final Color DOWN = new Color(0xD6, 0x9A, 0x93);
	static final Color AMBER = new Color(0xC4, 0xA5, 0x7A);
	static final Color INFO = new Color(0x7F, 0x9F, 0xC4);
	static final Color LINKED = new Color(0x7F, 0xA8, 0x8B);
	static final Color KNOB_INK = new Color(0x10, 0x13, 0x0F);

	static Color soft(Color base) {
		return new Color(base.getRed(), base.getGreen(), base.getBlue(), 34);
	}


	private static final Font INTER = load("/fonts/Inter-Regular.ttf", Font.SANS_SERIF);
	private static final Font INTER_SEMI = load("/fonts/Inter-SemiBold.ttf", Font.SANS_SERIF);
	private static final Font MONO = load("/fonts/JetBrainsMono-Regular.ttf", Font.MONOSPACED);
	private static final Font MONO_SEMI = load("/fonts/JetBrainsMono-Bold.ttf", Font.MONOSPACED);

	static final Font BODY = INTER.deriveFont(12.5f);
	static final Font BODY_BOLD = INTER_SEMI.deriveFont(12.5f);
	static final Font SMALL = INTER.deriveFont(11f);
	static final Font SMALL_BOLD = INTER_SEMI.deriveFont(11f);
	static final Font SECTION = INTER_SEMI.deriveFont(10.5f);
	static final Font NUM_BOLD = MONO_SEMI.deriveFont(12f);
	static final Font NUM_LG = MONO_SEMI.deriveFont(14f);
	static final Font NUM_SMALL = MONO.deriveFont(11f);
	static final Font NUM_HERO = MONO_SEMI.deriveFont(20f);

	private static Font load(String resource, String fallbackFamily) {
		try (InputStream in = Theme.class.getResourceAsStream(resource)) {
			if (in != null) {
				return Font.createFont(Font.TRUETYPE_FONT, in);
			}
		} catch (FontFormatException | IOException unreadable) {
		}
		return new Font(fallbackFamily, Font.PLAIN, 12);
	}
}
