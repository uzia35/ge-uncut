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

	enum Mode {
		DARK, LIGHT
	}

	static Color SURFACE;
	static Color RAISED;
	static Color HOVER;
	static Color LINE;
	static Color LINE_STRONG;
	static Color INK;
	static Color WHITE;
	static Color MUTED;
	static Color FAINT;
	static Color UP;
	static Color DOWN;
	static Color AMBER;
	static Color INFO;
	static Color LINKED;
	static Color KNOB_INK;

	private static Mode mode = Mode.DARK;

	static {
		apply(Mode.DARK);
	}

	static Mode mode() {
		return mode;
	}

	static void apply(Mode target) {
		mode = target;
		if (target == Mode.LIGHT) {
			// A soft grey ground, closer to RuneLite's dark frame than white, with slightly lighter cards.
			SURFACE = new Color(0xCC, 0xCC, 0xCE);
			RAISED = new Color(0xDA, 0xDA, 0xDC);
			HOVER = new Color(0xE3, 0xE3, 0xE5);
			LINE = new Color(0xBC, 0xBC, 0xBF);
			LINE_STRONG = new Color(0xA6, 0xA6, 0xAA);
			INK = new Color(0x1B, 0x1C, 0x20);
			WHITE = new Color(0x0A, 0x0B, 0x0F);
			MUTED = new Color(0x3A, 0x3C, 0x45);
			FAINT = new Color(0x4A, 0x4D, 0x58);
			UP = new Color(0x1C, 0x57, 0x38);
			DOWN = new Color(0x8F, 0x2F, 0x28);
			AMBER = new Color(0x7A, 0x5A, 0x2B);
			INFO = new Color(0x2F, 0x55, 0x80);
			LINKED = new Color(0x3F, 0x7B, 0x55);
			KNOB_INK = new Color(0xF0, 0xF0, 0xF2);
		} else {
			// RuneLite's own panel greys (ColorScheme), so the panel blends with other plugins' panels.
			SURFACE = ColorScheme.DARK_GRAY_COLOR;
			RAISED = ColorScheme.DARKER_GRAY_COLOR;
			HOVER = ColorScheme.DARKER_GRAY_HOVER_COLOR;
			LINE = ColorScheme.BORDER_COLOR;
			LINE_STRONG = ColorScheme.MEDIUM_GRAY_COLOR;
			INK = ColorScheme.TEXT_COLOR;
			WHITE = new Color(0xFF, 0xFF, 0xFF);
			MUTED = ColorScheme.LIGHT_GRAY_COLOR;
			FAINT = new Color(0x8C, 0x8C, 0x8C);
			UP = new Color(0x9C, 0xC5, 0xA8);
			DOWN = new Color(0xD6, 0x9A, 0x93);
			AMBER = new Color(0xC4, 0xA5, 0x7A);
			INFO = new Color(0x7F, 0x9F, 0xC4);
			LINKED = new Color(0x7F, 0xA8, 0x8B);
			KNOB_INK = new Color(0x10, 0x13, 0x0F);
		}
	}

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
