package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** The brown menu on the left. In a small window it only shows the icons. */
public final class Sidebar extends JPanel {

	private static final int WIDE = 250, NARROW = 72;

	private final Map<String, Entry> entries = new LinkedHashMap<>();
	private final JPanel menu = Stack.down(2);
	private final JPanel words;
	private final java.util.List<JLabel> groups = new java.util.ArrayList<>();
	private boolean compact;

	public Sidebar(String role, Runnable logOut) {
		super(new BorderLayout(0, 12));
		setBackground(Theme.BROWN);
		setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
		words = Stack.down(0, Theme.label("Frances University", Theme.serif(18), Color.WHITE), Theme.label(role, Theme.text(13), Theme.SIDE_TEXT));
		JPanel top = Stack.across(10, new Picture("/images/logo.png", 44, 44, Picture.Fit.INSIDE), words);
		add(top, BorderLayout.NORTH);
		JScrollPane scroll = Scroll.down(menu, Theme.BROWN);
		scroll.getVerticalScrollBar().setPreferredSize(new Dimension(0, 0)); // the mouse wheel still works in a low window
		add(scroll, BorderLayout.CENTER);
		add(new Entry("Log out", LineIcon.LEAVE, logOut), BorderLayout.SOUTH);
	}

	public void group(String name) {
		JLabel label = Theme.label(name, Theme.text(13), Theme.SIDE_TEXT);
		label.setBorder(BorderFactory.createEmptyBorder(12, 14, 4, 0));
		groups.add(label);
		menu.add(label);
	}

	public void add(String name, LineIcon icon, Runnable open) {
		Entry entry = new Entry(name, icon, open);
		entries.put(name, entry);
		menu.add(entry);
	}

	/** Marks the page that is open. */
	public void select(String name) {
		entries.forEach((key, entry) -> {
			entry.current = key.equals(name);
			entry.setForeground(entry.current ? Theme.DARK : Color.WHITE);
		});
		repaint();
	}

	/** The number of things waiting on a page. 0 hides it. */
	public void count(String name, int waiting) {
		Entry entry = entries.get(name);
		entry.waiting = waiting;
		entry.getAccessibleContext().setAccessibleName(waiting == 0 ? name : name + ", " + waiting + " waiting");
		entry.repaint();
	}

	public void setCompact(boolean compact) {
		if (this.compact != compact) {
			this.compact = compact;
			words.setVisible(!compact);
			groups.forEach(g -> g.setVisible(!compact));
			for (Component c : getComponents()) {
				if (c instanceof Entry entry) {
					entry.setToolTipText(compact ? entry.getText() : null);
				}
			}
			entries.values().forEach(e -> e.setToolTipText(compact ? e.getText() : null));
			revalidate();
			repaint();
		}
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(compact ? NARROW : WIDE, super.getPreferredSize().height);
	}

	private final class Entry extends JButton {

		private boolean current;
		private int waiting;

		Entry(String name, LineIcon icon, Runnable open) {
			super(name, icon);
			setFont(Theme.text(15));
			setForeground(Color.WHITE);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setRolloverEnabled(true);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			Theme.trackFocus(this);
			addActionListener(e -> open.run());
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(NARROW - 24, 44);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = Theme.smooth(g);
			if (current || getModel().isRollover()) {
				g2.setColor(current ? Theme.GOLD : Theme.BROWN_HOVER);
				g2.fill(Theme.round(this, 0));
			}
			getIcon().paintIcon(this, g2, 14, (getHeight() - getIcon().getIconHeight()) / 2);
			if (!compact) {
				g2.setFont(current ? Theme.strong(15) : Theme.text(15));
				g2.setColor(getForeground());
				FontMetrics fm = g2.getFontMetrics();
				g2.drawString(getText(), 46, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
			}
			if (waiting > 0) {
				paintCount(g2);
			}
			if (Boolean.TRUE.equals(getClientProperty("ring"))) {
				g2.setColor(Color.WHITE);
				g2.setStroke(new java.awt.BasicStroke(2));
				g2.draw(Theme.round(this, 1));
			}
			g2.dispose();
		}

		private void paintCount(Graphics2D g2) {
			String text = waiting > 99 ? "99+" : String.valueOf(waiting);
			g2.setFont(Theme.strong(compact ? 11 : 13));
			FontMetrics fm = g2.getFontMetrics();
			int height = compact ? 16 : 22, width = Math.max(height + 2, fm.stringWidth(text) + (compact ? 8 : 12));
			int x = getWidth() - width - (compact ? 0 : 12), y = compact ? 1 : (getHeight() - height) / 2;
			g2.setColor(current ? Theme.BROWN : Theme.GOLD);
			g2.fillRoundRect(x, y, width, height, height, height);
			g2.setColor(current ? Color.WHITE : Theme.DARK);
			g2.drawString(text, x + (width - fm.stringWidth(text)) / 2, y + (height + fm.getAscent() - fm.getDescent()) / 2);
		}
	}
}
