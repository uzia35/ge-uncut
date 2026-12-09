package app.geuncut.ui;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;

/**
 * A borderless button showing a sun (dark theme: press for light) or a moon (light theme: press for dark).
 * A second press within {@link #DEBOUNCE_NANOS} is ignored so a double-click does not flip the theme twice.
 */
class ThemeToggle extends JButton {
	private static final int SIZE = 18;
	private static final long DEBOUNCE_NANOS = 300_000_000L;

	private long lastFired;

	ThemeToggle(Runnable onClick) {
		String tip = Theme.mode() == Theme.Mode.DARK ? "Light mode" : "Dark mode";
		setIcon(new SunMoon());
		setToolTipText(tip);
		getAccessibleContext().setAccessibleName(tip);
		setBorder(BorderFactory.createEmptyBorder());
		setMargin(new java.awt.Insets(0, 0, 0, 0));
		setContentAreaFilled(false);
		setOpaque(false);
		setFocusable(true);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		Dimension size = new Dimension(SIZE, SIZE);
		setPreferredSize(size);
		setMinimumSize(size);
		setMaximumSize(size);
		addActionListener(event -> {
			long now = System.nanoTime();
			if (lastFired != 0 && now - lastFired < DEBOUNCE_NANOS) {
				return;
			}
			lastFired = now;
			onClick.run();
		});
	}

	private static final class SunMoon implements Icon {
		@Override
		public void paintIcon(Component c, Graphics g, int x, int y) {
			Graphics2D g2 = (Graphics2D) g.create();
			g2.translate(x, y);
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
			g2.setColor(Theme.MUTED);
			double mid = SIZE / 2.0;
			if (Theme.mode() == Theme.Mode.DARK) {
				g2.fill(new Ellipse2D.Double(mid - 3.5, mid - 3.5, 7, 7));
				g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				for (int i = 0; i < 8; i++) {
					double a = Math.PI / 4 * i;
					g2.draw(new Line2D.Double(mid + Math.cos(a) * 5.2, mid + Math.sin(a) * 5.2,
							mid + Math.cos(a) * 7.2, mid + Math.sin(a) * 7.2));
				}
			} else {
				Area moon = new Area(new Ellipse2D.Double(mid - 6.5, mid - 6.5, 13, 13));
				moon.subtract(new Area(new Ellipse2D.Double(mid - 2, mid - 8.5, 12, 12)));
				g2.fill(moon);
			}
			g2.dispose();
		}

		@Override
		public int getIconWidth() {
			return SIZE;
		}

		@Override
		public int getIconHeight() {
			return SIZE;
		}
	}
}
