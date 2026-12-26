package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Names in a row, with a gold line below the one that is chosen. */
public final class Tabs extends JPanel {

	private final List<Tab> tabs = new ArrayList<>();
	private final IntConsumer changed;
	private int chosen;

	/** The action gets the number of the tab that was pressed, starting at 0. */
	public Tabs(IntConsumer changed, String... names) {
		super(new BorderLayout());
		this.changed = changed;
		setOpaque(false);
		setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
		JPanel row = Stack.across(28);
		for (String name : names) {
			Tab tab = new Tab(name, tabs.size());
			tabs.add(tab);
			row.add(tab);
		}
		add(row, BorderLayout.WEST);
	}

	public int chosen() {
		return chosen;
	}

	public void choose(int number) {
		chosen = number;
		repaint();
		changed.accept(number);
	}

	private final class Tab extends JButton {

		private final int number;

		Tab(String name, int number) {
			super(name);
			this.number = number;
			setFont(Theme.strong(16));
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setRolloverEnabled(true);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			Theme.trackFocus(this);
			addActionListener(e -> choose(number));
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(getFontMetrics(getFont()).stringWidth(getText()) + 8, 40);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = Theme.smooth(g);
			boolean current = number == chosen;
			FontMetrics fm = g2.getFontMetrics(getFont());
			g2.setFont(getFont());
			g2.setColor(current ? Theme.BROWN : getModel().isRollover() ? Theme.BROWN_HOVER : Theme.MUTED);
			g2.drawString(getText(), 4, (getHeight() - 4 + fm.getAscent() - fm.getDescent()) / 2);
			if (current) {
				g2.setColor(Theme.GOLD);
				g2.fillRect(0, getHeight() - 4, getWidth(), 4);
			}
			Theme.paintRing(this, g2);
			g2.dispose();
		}
	}
}
