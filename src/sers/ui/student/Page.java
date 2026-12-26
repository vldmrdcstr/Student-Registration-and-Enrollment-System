package sers.ui.student;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;

import javax.swing.JPanel;

import sers.ui.look.Card;
import sers.ui.look.Para;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.parts.MenuPage;

/** One page of the student's window. */
abstract class Page extends MenuPage {

	/** For things that are hard to read when they are wider. */
	static final Dimension WIDEST = new Dimension(820, Integer.MAX_VALUE);

	private static final int WIDE = 330, NARROW = 272;

	final StudentWindow window;
	private int side = WIDE; // the width of the cards on the right

	Page(StudentWindow window) {
		this.window = window;
	}

	@Override
	public void fit(boolean compact) {
		side = compact ? NARROW : WIDE;
	}

	/** The width of a text in a card on the right. */
	final int textWidth() {
		return side - 40;
	}

	/** Replaces everything on the page: the big part on the left, and cards below each other on the right. */
	final void fill(Component main, Component... cards) {
		JPanel right = Stack.down(20, cards);
		JPanel left = Stack.top(main), columns = Stack.across(24);
		if (main.isMaximumSizeSet()) {
			left.setMaximumSize(main.getMaximumSize());
		}
		columns.add(left, Stack.GROW);
		if (cards.length > 0) {
			columns.add(Stack.top(new Sized(right, side)));
		}
		removeAll();
		add(Scroll.down(columns, Theme.GROUND));
		revalidate();
		repaint();
	}

	/** A card with a heading and a sentence, and maybe something to press. */
	final Card card(String heading, String text, Component... more) {
		JPanel parts = Stack.down(12, Theme.heading(heading), para(text));
		for (Component part : more) {
			parts.add(part);
		}
		return Card.down(0, parts);
	}

	final Para para(String text) {
		return new Para(text, textWidth(), Theme.text(15), Theme.MUTED);
	}

	/** Keeps a link or a button at its own width. */
	static JPanel left(Component part) {
		JPanel row = Stack.across(10, part);
		Stack.space(row);
		return row;
	}

	/** Has the same width whatever is in it. */
	private static final class Sized extends JPanel {

		private final int width;

		Sized(Component content, int width) {
			super(new BorderLayout());
			this.width = width;
			setOpaque(false);
			add(content);
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(width, super.getPreferredSize().height);
		}
	}
}
