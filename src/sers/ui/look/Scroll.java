package sers.ui.look;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** Scrolling areas with thin bars. */
public final class Scroll extends BasicScrollBarUI {

	private Scroll() {
	}

	public static JScrollPane of(Component content) {
		JScrollPane pane = new JScrollPane(content);
		pane.setBorder(BorderFactory.createEmptyBorder());
		pane.getViewport().setBackground(Color.WHITE);
		for (JScrollBar bar : new JScrollBar[] { pane.getVerticalScrollBar(), pane.getHorizontalScrollBar() }) {
			bar.setUI(new Scroll());
			bar.setUnitIncrement(24);
			bar.setPreferredSize(new Dimension(11, 11));
			bar.setBackground(Color.WHITE);
		}
		JPanel corner = new JPanel(); // next to the column names, above the bar
		corner.setBackground(Color.WHITE);
		corner.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.EDGE));
		pane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
		return pane;
	}

	/** Scrolls up and down only: the content is as wide as the window lets it be. */
	public static JScrollPane down(JComponent content, Color background) {
		Sheet sheet = new Sheet();
		sheet.setOpaque(false);
		sheet.add(content);
		JScrollPane pane = of(sheet);
		pane.setOpaque(false);
		pane.getViewport().setOpaque(false);
		pane.getVerticalScrollBar().setBackground(background);
		pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		return pane;
	}

	private static final class Sheet extends JPanel implements Scrollable {
		Sheet() {
			super(new java.awt.BorderLayout());
		}

		@Override
		public Dimension getPreferredScrollableViewportSize() {
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
			return 24;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
			return visible.height - 24;
		}

		@Override
		public boolean getScrollableTracksViewportWidth() {
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight() {
			return getParent().getHeight() > getPreferredSize().height;
		}
	}

	@Override
	protected JButton createDecreaseButton(int orientation) {
		JButton none = new JButton();
		none.setPreferredSize(new Dimension(0, 0));
		none.setFocusable(false);
		return none;
	}

	@Override
	protected JButton createIncreaseButton(int orientation) {
		return createDecreaseButton(orientation);
	}

	@Override
	protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
		g.setColor(c.getBackground());
		g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
	}

	@Override
	protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
		Graphics2D g2 = Theme.smooth(g);
		g2.setColor(isThumbRollover() || isDragging ? Theme.EDGE : new Color(0xCDBCAC));
		g2.fillRoundRect(bounds.x + 2, bounds.y + 2, bounds.width - 4, bounds.height - 4, 7, 7);
		g2.dispose();
	}
}
