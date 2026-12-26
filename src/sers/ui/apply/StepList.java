package sers.ui.apply;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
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

import sers.ui.look.LineIcon;
import sers.ui.look.Picture;
import sers.ui.look.Stack;
import sers.ui.look.Theme;

/** The steps on the left: which ones are done, and which one is open. Steps that are done can be opened again. */
final class StepList extends JPanel {

	private static final int WIDTH = 250;

	private final List<Row> rows = new ArrayList<>();
	private final Row leave;
	private int current;
	private boolean finished;

	StepList(List<Step> steps, IntConsumer open, Runnable leave) {
		super(new BorderLayout(0, 24));
		setBackground(Theme.BROWN);
		setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
		add(Stack.across(10, new Picture("/images/logo.png", 44, 44, Picture.Fit.INSIDE),
				Stack.down(0, Theme.label("Frances University", Theme.serif(18), Color.WHITE), Theme.label("Application", Theme.text(13), Theme.SIDE_TEXT))),
				BorderLayout.NORTH);
		JPanel list = Stack.down(2);
		for (Step step : steps) {
			int number = rows.size();
			Row row = new Row(step.name, number, () -> open.accept(number));
			rows.add(row);
			list.add(row);
		}
		add(list, BorderLayout.CENTER);
		this.leave = new Row("Back to sign in", -1, leave);
		add(this.leave, BorderLayout.SOUTH);
	}

	/** After the application is sent, nothing can be opened again. */
	void show(int step, boolean finished) {
		current = step;
		this.finished = finished;
		for (Row row : rows) {
			boolean canOpen = !finished && row.number < step;
			row.setEnabled(canOpen);
			row.setCursor(Cursor.getPredefinedCursor(canOpen ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
			row.getAccessibleContext().setAccessibleDescription(row.number < step ? "Done" : row.number == step ? "Open now" : "Not done yet");
		}
		leave.setVisible(!finished);
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(WIDTH, super.getPreferredSize().height);
	}

	private final class Row extends JButton {

		private static final int CIRCLE = 26;

		private final int number; // -1 for the way out

		Row(String name, int number, Runnable action) {
			super(name);
			this.number = number;
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setRolloverEnabled(true);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			Theme.trackFocus(this);
			addActionListener(e -> action.run());
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(WIDTH - 24, 46);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = Theme.smooth(g);
			boolean open = number == current, done = number >= 0 && number < current || finished;
			if (isEnabled() && getModel().isRollover()) {
				g2.setColor(Theme.BROWN_HOVER);
				g2.fill(Theme.round(this, 0));
			}
			int middle = getHeight() / 2;
			if (number < 0) {
				setForeground(Color.WHITE);
				LineIcon.LEAVE.paintIcon(this, g2, 15, middle - LineIcon.LEAVE.getIconHeight() / 2);
			} else {
				paintCircle(g2, open, done, middle);
			}
			g2.setFont(open ? Theme.strong(15) : Theme.text(15));
			g2.setColor(open || done || number < 0 ? Color.WHITE : Theme.SIDE_TEXT);
			FontMetrics fm = g2.getFontMetrics();
			g2.drawString(getText(), 50, middle + (fm.getAscent() - fm.getDescent()) / 2);
			if (Boolean.TRUE.equals(getClientProperty("ring"))) {
				g2.setColor(Color.WHITE);
				g2.setStroke(new BasicStroke(2));
				g2.draw(Theme.round(this, 1));
			}
			g2.dispose();
		}

		private void paintCircle(Graphics2D g2, boolean open, boolean done, int middle) {
			int x = 12, y = middle - CIRCLE / 2;
			boolean filled = open || done;
			g2.setColor(filled ? Theme.GOLD : Theme.SIDE_TEXT);
			if (filled) {
				g2.fillOval(x, y, CIRCLE, CIRCLE);
			} else {
				g2.drawOval(x, y, CIRCLE - 1, CIRCLE - 1);
			}
			if (done && !open || finished) {
				g2.setColor(Theme.DARK);
				g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				g2.drawPolyline(new int[] { x + 7, x + 11, x + 19 }, new int[] { middle, middle + 5, middle - 5 }, 3);
				return;
			}
			String text = String.valueOf(number + 1);
			g2.setFont(Theme.strong(14));
			FontMetrics fm = g2.getFontMetrics();
			g2.setColor(open ? Theme.DARK : Theme.SIDE_TEXT);
			g2.drawString(text, x + (CIRCLE - fm.stringWidth(text)) / 2, middle + (fm.getAscent() - fm.getDescent()) / 2);
		}
	}
}
