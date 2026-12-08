package app.geuncut.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;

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
			SURFACE = new Color(0xF4, 0xF4, 0xF3);
			RAISED = new Color(0xFF, 0xFF, 0xFF);
			HOVER = new Color(0xEC, 0xEC, 0xEA);
			LINE = new Color(0xE4, 0xE4, 0xE1);
			LINE_STRONG = new Color(0xD2, 0xD2, 0xCE);
			INK = new Color(0x14, 0x15, 0x1A);
			WHITE = new Color(0x0A, 0x0B, 0x0F);
			MUTED = new Color(0x49, 0x4C, 0x57);
			FAINT = new Color(0x6B, 0x6E, 0x7A);
			UP = new Color(0x2E, 0x6F, 0x4C);
			DOWN = new Color(0xA8, 0x43, 0x3B);
			AMBER = new Color(0x8A, 0x69, 0x3A);
			INFO = new Color(0x3F, 0x67, 0x91);
			LINKED = new Color(0x5E, 0x91, 0x70);
			KNOB_INK = new Color(0xFF, 0xFF, 0xFF);
		} else {
			SURFACE = new Color(0x14, 0x14, 0x14);
			RAISED = new Color(0x1E, 0x1E, 0x1E);
			HOVER = new Color(0x2A, 0x2A, 0x2A);
			LINE = new Color(0x2E, 0x2E, 0x2E);
			LINE_STRONG = new Color(0x3E, 0x3E, 0x3E);
			INK = new Color(0xED, 0xED, 0xF0);
			WHITE = new Color(0xFF, 0xFF, 0xFF);
			MUTED = new Color(0xC2, 0xC2, 0xCA);
			FAINT = new Color(0x9A, 0x9A, 0xA4);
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
	static final Font NUM = MONO.deriveFont(12f);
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
