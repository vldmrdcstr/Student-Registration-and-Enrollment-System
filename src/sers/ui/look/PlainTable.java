package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * A short table that always shows all its rows, for reading only. The columns share the width by their weight. A cell
 * can be text, a number, TwoLines, or a component such as a button.
 */
public final class PlainTable extends JPanel {

	/** A cell with smaller text below the first line, such as a course's name and its code. */
	public record TwoLines(String first, String below) {
	}

	private record Column(String name, int weight, boolean right) {
	}

	private static final int SIDE = 20;

	private final List<Column> columns = new ArrayList<>();
	private int rows;

	public PlainTable() {
		super(Stack.layout(true, 0));
		setOpaque(false);
	}

	public PlainTable column(String name, int weight) {
		columns.add(new Column(name, weight, false));
		return this;
	}

	/** A column whose text is at the right end, for numbers and buttons. */
	public PlainTable number(String name, int weight) {
		columns.add(new Column(name, weight, true));
		return this;
	}

	/** One cell for each column. Null leaves a cell empty. */
	public PlainTable row(Object... cells) {
		if (rows++ == 0) {
			line(columns.stream().map(Column::name).toArray(), true, false);
		}
		line(cells, false, false);
		return this;
	}

	/** The last row, such as the sum of the others. */
	public PlainTable total(Object... cells) {
		line(cells, false, true);
		return this;
	}

	private void line(Object[] cells, boolean head, boolean total) {
		JPanel line = new JPanel(new Cells());
		line.setOpaque(false);
		int space = head ? 0 : total ? 13 : 9;
		line.setBorder(BorderFactory.createCompoundBorder(
				BorderFactory.createMatteBorder(head ? 0 : 1, 0, 0, 0, total ? Theme.EDGE : Theme.SOFT_LINE),
				BorderFactory.createEmptyBorder(space, SIDE, head ? 10 : space + 1, SIDE)));
		for (int i = 0; i < columns.size(); i++) {
			line.add(cell(i < cells.length ? cells[i] : null, i, head, total));
		}
		add(line);
	}

	private Component cell(Object value, int column, boolean head, boolean total) {
		if (value instanceof JComponent component) {
			return component;
		}
		if (value instanceof TwoLines two) {
			JComponent below = text(two.below(), column, false, false);
			below.setFont(Theme.text(13));
			below.setForeground(Theme.MUTED);
			return Stack.down(1, text(two.first(), column, false, false), below);
		}
		return text(value == null ? "" : value.toString(), column, head, total);
	}

	private JComponent text(String text, int column, boolean head, boolean total) {
		Font font = head ? Theme.strong(13) : total || column == 0 ? Theme.strong(15) : Theme.text(15);
		if (!head && !columns.get(column).right()) {
			return new Para(text, 160, font, Theme.TEXT); // long names continue on the next line
		}
		JLabel label = Theme.label(text, font, head ? Theme.MUTED : Theme.TEXT);
		label.setHorizontalAlignment(columns.get(column).right() ? SwingConstants.RIGHT : SwingConstants.LEFT);
		return label;
	}

	/** A table that stands in a card of its own, below a heading that may be null. */
	public Card inCard(String heading) {
		return inCard(heading, null);
	}

	/** The same with a button next to the heading. Both may be null. */
	public Card inCard(String heading, Component button) {
		Card card = new Card(new BorderLayout());
		JPanel all = Stack.down(0);
		if (heading != null) {
			JLabel label = Theme.heading(heading);
			label.setBorder(BorderFactory.createEmptyBorder(16, SIDE, 12, SIDE));
			JPanel head = Stack.across(16);
			head.add(label, Stack.GROW);
			if (button != null) {
				JPanel right = Stack.down(0, button);
				right.setBorder(BorderFactory.createEmptyBorder(10, 0, 6, SIDE));
				head.add(right);
			}
			all.add(head);
		} else {
			all.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
		}
		all.add(this);
		card.add(all);
		return card;
	}

	/** Red for something bad, such as a failed course. */
	public static JLabel colored(String text, Color color) {
		return Theme.label(text, Theme.strong(15), color);
	}

	/** Gives every cell its share of the width, and keeps it in the middle of the row. */
	private final class Cells implements LayoutManager {

		private static final int GAP = 16;

		@Override
		public void layoutContainer(Container row) {
			Insets in = row.getInsets();
			int height = row.getHeight() - in.top - in.bottom;
			int left = row.getWidth() - in.left - in.right - GAP * (columns.size() - 1);
			int weights = columns.stream().mapToInt(Column::weight).sum();
			int x = in.left;
			for (int i = 0; i < columns.size(); i++) {
				Component cell = row.getComponent(i);
				int share = left * columns.get(i).weight() / Math.max(1, weights);
				left -= share;
				weights -= columns.get(i).weight();
				Dimension size = cell.getPreferredSize();
				int width = cell instanceof JButton ? Math.min(share, size.width) : share;
				cell.setBounds(columns.get(i).right() ? x + share - width : x, in.top + (height - size.height) / 2, width, size.height);
				x += share + GAP;
			}
		}

		@Override
		public Dimension preferredLayoutSize(Container row) {
			int width = 0, height = 0;
			for (Component cell : row.getComponents()) {
				width += cell.getPreferredSize().width + GAP;
				height = Math.max(height, cell.getPreferredSize().height);
			}
			Insets in = row.getInsets();
			return new Dimension(width + in.left + in.right, height + in.top + in.bottom);
		}

		@Override
		public Dimension minimumLayoutSize(Container row) {
			return preferredLayoutSize(row);
		}

		@Override
		public void addLayoutComponent(String name, Component c) {
			// the order of the cells is enough
		}

		@Override
		public void removeLayoutComponent(Component c) {
			// nothing is remembered
		}
	}
}
