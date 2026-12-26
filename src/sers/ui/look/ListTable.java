package sers.ui.look;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.IntStream;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/**
 * A list with one row per item. Clicking a column's name sorts by it, and search() hides rows that do not match.
 * The columns share the width by their weight, so the list fits any window size.
 */
public final class ListTable<T> extends JTable {

	private record Column<T>(String name, int weight, boolean number, Function<T, Object> value, Function<T, String> below, boolean wideOnly) {
	}

	/** Reads the current items, so the list only has to be told that they changed. */
	private final class Rows extends AbstractTableModel {
		@Override
		public int getRowCount() {
			return items.size();
		}

		@Override
		public int getColumnCount() {
			return columns.size();
		}

		@Override
		public String getColumnName(int column) {
			return columns.get(column).name();
		}

		@Override
		public Object getValueAt(int row, int column) {
			return columns.get(column).value().apply(items.get(row));
		}
	}

	private final List<Column<T>> columns = new ArrayList<>();
	private final Function<T, Object> identity;
	private List<T> items = List.of();
	private Rows rows;
	private TableRowSorter<TableModel> sorter;
	private Function<T, String> hidden = item -> "";
	private Runnable opened = () -> { };
	private Runnable changed = () -> { };
	private boolean refreshing; // true while the rows are replaced, so nobody reacts to half of it
	private int hovered = -1;
	private boolean narrow;

	/** The function returns what makes an item unique, so the same one stays selected after a refresh. */
	public ListTable(Function<T, Object> identity) {
		this.identity = identity;
		setFont(Theme.text(15));
		setForeground(Theme.TEXT);
		setBackground(Color.WHITE);
		setShowGrid(false);
		setIntercellSpacing(new Dimension(0, 0));
		setFillsViewportHeight(true);
		setRowHeight(48);
		setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		setDefaultRenderer(Object.class, new Cell());
		getTableHeader().setDefaultRenderer(new Head());
		getTableHeader().setReorderingAllowed(false);
		getTableHeader().setResizingAllowed(false);
		getTableHeader().setPreferredSize(new Dimension(0, 44));
		getTableHeader().setBackground(Color.WHITE);
		Theme.tabLeaves(this);
		getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open");
		getActionMap().put("open", new AbstractAction() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if (selected() != null) {
					opened.run();
				}
			}
		});
		MouseAdapter mouse = new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2 && rowAtPoint(e.getPoint()) >= 0) {
					opened.run();
				}
			}

			@Override
			public void mouseMoved(MouseEvent e) {
				hover(rowAtPoint(e.getPoint()));
			}

			@Override
			public void mouseExited(MouseEvent e) {
				hover(-1);
			}
		};
		addMouseListener(mouse);
		addMouseMotionListener(mouse);
		getSelectionModel().addListSelectionListener(e -> {
			if (!refreshing && !e.getValueIsAdjusting()) {
				changed.run();
			}
		});
	}

	public ListTable<T> column(String name, int weight, Function<T, Object> value) {
		return add(new Column<>(name, weight, false, value, null, false));
	}

	/** Shown on the right, and sorted as numbers. */
	public ListTable<T> number(String name, int weight, Function<T, Object> value) {
		return add(new Column<>(name, weight, true, value, null, false));
	}

	/** Two lines in one column, such as a course's name and its code. */
	public ListTable<T> twoLines(String name, int weight, Function<T, Object> value, Function<T, String> below) {
		setRowHeight(58);
		return add(new Column<>(name, weight, false, value, below, false));
	}

	/** Leaves the last column out in a small window. It has to be in the details too. */
	public ListTable<T> wideOnly() {
		Column<T> c = columns.remove(columns.size() - 1);
		return add(new Column<>(c.name(), c.weight(), c.number(), c.value(), c.below(), true));
	}

	/** Shows or hides the columns that are only for big windows. */
	public void setNarrow(boolean narrow) {
		if (this.narrow != narrow) {
			this.narrow = narrow;
			createDefaultColumnsFromModel();
			weigh();
		}
	}

	private ListTable<T> add(Column<T> column) {
		columns.add(column);
		rows = new Rows();
		setModel(rows);
		sorter = new TableRowSorter<>(rows);
		for (int i = 0; i < columns.size(); i++) {
			sorter.setComparator(i, (a, b) -> a instanceof Number x && b instanceof Number y
					? Double.compare(x.doubleValue(), y.doubleValue())
					: a instanceof Comparable<?> && !(a instanceof String) && b != null && a.getClass() == b.getClass() ? inOrder(a, b)
					: String.valueOf(a).compareToIgnoreCase(String.valueOf(b)));
		}
		setRowSorter(sorter);
		weigh();
		return this;
	}

	/** For values that know their own order, such as dates. Both have the same class. */
	@SuppressWarnings("unchecked")
	private static int inOrder(Object a, Object b) {
		return ((Comparable<Object>) a).compareTo(b);
	}

	private void weigh() {
		for (int i = columns.size() - 1; i >= 0; i--) {
			TableColumn shown = getColumnModel().getColumn(i);
			shown.setPreferredWidth(columns.get(i).weight() * 10);
			shown.setMinWidth(20);
			if (narrow && columns.get(i).wideOnly()) {
				removeColumn(shown);
			}
		}
	}

	/** Text that search() looks in too, although no column shows it. */
	public ListTable<T> alsoSearch(Function<T, String> text) {
		hidden = text;
		return this;
	}

	/** What a double-click or Enter does. */
	public ListTable<T> onOpen(Runnable action) {
		opened = action;
		return this;
	}

	/** Runs whenever another item is selected, or the items changed. */
	public ListTable<T> onChange(Runnable action) {
		changed = action;
		return this;
	}

	/** Replaces the items. The same item stays selected; if it is gone, the one that took its place is. */
	public void show(List<T> newItems) {
		T before = selected();
		int row = getSelectedRow();
		refreshing = true;
		items = List.copyOf(newItems);
		rows.fireTableDataChanged();
		select(before, row);
		refreshing = false;
		changed.run();
	}

	/** Shows only items that contain the text in one of the columns or in alsoSearch(), in any letter case. */
	public void search(String text) {
		String wanted = text.trim().toLowerCase(Locale.ENGLISH);
		T before = selected();
		refreshing = true;
		sorter.setRowFilter(wanted.isEmpty() ? null : new RowFilter<TableModel, Integer>() {
			@Override
			public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
				T item = items.get(entry.getIdentifier());
				return columns.stream().anyMatch(c -> has(c.value().apply(item), wanted)
						|| c.below() != null && has(c.below().apply(item), wanted)) || has(hidden.apply(item), wanted);
			}
		});
		select(before, 0);
		refreshing = false;
		changed.run();
	}

	private static boolean has(Object value, String wanted) {
		return String.valueOf(value).toLowerCase(Locale.ENGLISH).contains(wanted);
	}

	/** Selects the item with this identity, if it is on the list, and scrolls to it. */
	public void choose(Object id) {
		items.stream().filter(item -> Objects.equals(identity.apply(item), id)).findFirst().ifPresent(item -> {
			select(item, 0);
			scrollRectToVisible(getCellRect(getSelectedRow(), 0, true));
		});
	}

	private void select(T item, int otherwise) {
		int row = -1;
		for (int i = 0; item != null && i < items.size() && row < 0; i++) {
			if (Objects.equals(identity.apply(items.get(i)), identity.apply(item))) {
				row = convertRowIndexToView(i);
			}
		}
		if (row < 0 && getRowCount() > 0) {
			row = Math.max(0, Math.min(otherwise, getRowCount() - 1));
		}
		if (row < 0) {
			clearSelection();
		} else {
			setRowSelectionInterval(row, row);
		}
	}

	/** What the list shows now: only what the search found, in the order it is sorted. */
	public List<T> shown() {
		return IntStream.range(0, getRowCount()).mapToObj(row -> items.get(convertRowIndexToModel(row))).toList();
	}

	/** The selected item, or null. */
	public T selected() {
		int row = getSelectedRow();
		return row < 0 || row >= getRowCount() ? null : items.get(convertRowIndexToModel(row));
	}

	private void hover(int row) {
		if (row != hovered) {
			hovered = row;
			repaint();
		}
	}

	@Override
	public boolean isCellEditable(int row, int column) {
		return false;
	}

	@Override
	public Point getToolTipLocation(MouseEvent e) {
		return new Point(e.getX() + 12, e.getY() + 18);
	}

	/** Draws one or two lines of text, shortened if the column is too narrow. */
	private final class Cell extends JLabel implements TableCellRenderer {

		private String below;
		private boolean number, first;

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean chosen, boolean focus, int row, int column) {
			Column<T> spec = columns.get(convertColumnIndexToModel(column));
			setText(value instanceof Integer n ? String.format(Locale.ENGLISH, "%,d", n) : value == null ? "" : value.toString());
			below = spec.below() == null ? null : spec.below().apply(items.get(convertRowIndexToModel(row)));
			number = spec.number();
			first = column == 0;
			setBackground(chosen ? Theme.CHOSEN : row == hovered ? Theme.HOVER : Color.WHITE);
			int room = getColumnModel().getColumn(column).getWidth() - 24;
			boolean tight = getFontMetrics(font()).stringWidth(getText()) > room
					|| below != null && getFontMetrics(Theme.text(13)).stringWidth(below) > room;
			setToolTipText(tight ? getText() + (below == null ? "" : ", " + below) : null);
			return this;
		}

		private java.awt.Font font() {
			return first ? Theme.strong(15) : Theme.text(15);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = Theme.smooth(g);
			g2.setColor(getBackground());
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.setColor(Theme.SOFT_LINE);
			g2.fillRect(0, getHeight() - 1, getWidth(), 1);
			int middle = getHeight() / 2;
			line(g2, getText(), font(), Theme.TEXT, below == null ? middle : middle - 10);
			if (below != null) {
				line(g2, below, Theme.text(13), Theme.MUTED, middle + 11);
			}
			g2.dispose();
		}

		private void line(Graphics2D g2, String text, java.awt.Font font, Color color, int middle) {
			FontMetrics fm = g2.getFontMetrics(font);
			String shown = Theme.clip(text, fm, getWidth() - 24);
			g2.setFont(font);
			g2.setColor(color);
			g2.drawString(shown, number ? getWidth() - 12 - fm.stringWidth(shown) : 12, middle + (fm.getAscent() - fm.getDescent()) / 2);
		}
	}

	/** The column names, with a small arrow on the one the list is sorted by. */
	private final class Head extends JLabel implements TableCellRenderer {

		Head() {
			setFont(Theme.strong(13));
			setForeground(Theme.MUTED);
			setBackground(Color.WHITE);
			setOpaque(true);
			setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.EDGE),
					BorderFactory.createEmptyBorder(0, 12, 0, 12)));
		}

		@Override
		public Component getTableCellRendererComponent(JTable table, Object value, boolean chosen, boolean focus, int row, int column) {
			String arrow = "";
			for (RowSorter.SortKey key : sorter.getSortKeys()) {
				if (key.getColumn() == convertColumnIndexToModel(column)) {
					arrow = key.getSortOrder() == SortOrder.ASCENDING ? " \u25B2" : key.getSortOrder() == SortOrder.DESCENDING ? " \u25BC" : "";
				}
			}
			setText(value + arrow);
			setHorizontalAlignment(columns.get(convertColumnIndexToModel(column)).number() ? SwingConstants.RIGHT : SwingConstants.LEFT);
			return this;
		}
	}
}
