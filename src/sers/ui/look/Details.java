package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Facts about one thing, below each other: a name, then rows such as "Year level ... 1st Year". */
public class Details extends Card {

	private static final int SIDE = 20, BAR = 11;

	private JPanel rows = Stack.down(9);
	private int width;

	public Details(int width) {
		super(new BorderLayout());
		this.width = width;
	}

	/** Takes effect the next time the details are filled in. */
	public void setWide(int width) {
		this.width = width;
	}

	/** False if the page around it already scrolls. */
	protected boolean scrolls() {
		return true;
	}

	private int inside() {
		return width - 2 * SIDE;
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(width, super.getPreferredSize().height);
	}

	/** Starts again with nothing in it. */
	public Details clear() {
		removeAll();
		rows = Stack.down(9);
		rows.setBorder(BorderFactory.createEmptyBorder(18, SIDE, 20, SIDE - BAR));
		if (!scrolls()) {
			rows.setBorder(BorderFactory.createEmptyBorder(18, SIDE, 20, SIDE));
			add(rows);
			return this;
		}
		JScrollPane scroll = Scroll.down(rows, java.awt.Color.WHITE);
		scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS); // so the text never moves
		add(scroll);
		revalidate();
		repaint();
		return this;
	}

	public Details title(String name, String below) {
		rows.add(Stack.down(2, new Para(name, inside(), Theme.strong(19), Theme.TEXT),
				new Para(below, inside(), Theme.text(14), Theme.MUTED)));
		return this;
	}

	/** A short value goes next to its label, a long one below it. */
	public Details row(String label, Object value) {
		String text = value == null || value.toString().isBlank() ? "-" : value.toString();
		JLabel name = Theme.label(label, Theme.text(15), Theme.MUTED), shown = Theme.label(text, Theme.strong(15), Theme.TEXT);
		if (name.getPreferredSize().width + shown.getPreferredSize().width + 14 <= inside() && !text.contains("\n")) {
			JPanel row = new JPanel(new BorderLayout(14, 0));
			row.setOpaque(false);
			row.add(name, BorderLayout.WEST);
			row.add(shown, BorderLayout.EAST);
			rows.add(row);
		} else {
			rows.add(Stack.down(1, name, new Para(text, inside(), Theme.strong(15), Theme.TEXT)));
		}
		return this;
	}

	public Details heading(String text) {
		JLabel label = Theme.label(text, Theme.strong(16), Theme.TEXT);
		label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0),
				BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
						BorderFactory.createEmptyBorder(12, 0, 0, 0))));
		rows.add(label);
		return this;
	}

	/** One of several things of the same kind, such as a course: its name, and more about it below. */
	public Details item(String name, String below) {
		rows.add(Stack.down(1, new Para(name, inside(), Theme.strong(15), Theme.TEXT), new Para(below, inside(), Theme.text(14), Theme.MUTED)));
		return this;
	}

	public Details note(String text) {
		rows.add(new Para(text, inside(), Theme.text(14), Theme.MUTED));
		return this;
	}

	/** A link or another small component, at its own width. */
	public Details link(Component link) {
		JPanel row = Stack.across(0, link);
		Stack.space(row);
		rows.add(row);
		return this;
	}

	/** Buttons next to each other, sharing the width. */
	public Details buttons(Component... buttons) {
		JPanel row = Stack.across(10);
		for (Component button : buttons) {
			row.add(button, Stack.GROW);
		}
		row.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
		rows.add(row);
		return this;
	}
}
