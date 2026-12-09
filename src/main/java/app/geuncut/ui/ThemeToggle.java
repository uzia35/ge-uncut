package app.geuncut.ui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import javax.swing.JComponent;

/** A small sun (in the dark theme: tap for light) or moon (in the light theme: tap for dark). */
class ThemeToggle extends JComponent {
	private static final int SIZE = 18;

	ThemeToggle(Runnable onClick) {
		boolean dark = Theme.mode() == Theme.Mode.DARK;
		setToolTipText(dark ? "Light mode" : "Dark mode");
		setPreferredSize(new Dimension(SIZE, SIZE));
		setMinimumSize(new Dimension(SIZE, SIZE));
		setMaximumSize(new Dimension(SIZE, SIZE));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent event) {
				onClick.run();
			}
		});
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g2.setColor(Theme.MUTED);
		double c = SIZE / 2.0;
		if (Theme.mode() == Theme.Mode.DARK) {
			g2.fill(new Ellipse2D.Double(c - 3.5, c - 3.5, 7, 7));
			g2.setStroke(new java.awt.BasicStroke(1.3f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
			for (int i = 0; i < 8; i++) {
				double a = Math.PI / 4 * i;
				g2.draw(new Line2D.Double(c + Math.cos(a) * 5.2, c + Math.sin(a) * 5.2,
						c + Math.cos(a) * 7.2, c + Math.sin(a) * 7.2));
			}
		} else {
			Area moon = new Area(new Ellipse2D.Double(c - 6.5, c - 6.5, 13, 13));
			moon.subtract(new Area(new Ellipse2D.Double(c - 2, c - 8.5, 12, 12)));
			g2.fill(moon);
		}
		g2.dispose();
	}
}
