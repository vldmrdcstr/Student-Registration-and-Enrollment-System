package sers.ui.parts;

import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/** Fills, searches and reads the tables on every screen. */
public final class Tables {

	private Tables() {
	}

	/** Replaces the table's rows: one row per item, with the cells the function returns. */
	public static <T> void fill(JTable table, List<T> items, Function<T, Object[]> cells) {
		DefaultTableModel model = (DefaultTableModel) table.getModel();
		model.setRowCount(0);
		for (T item : items) {
			model.addRow(cells.apply(item));
		}
		table.setRowHeight(43);
		table.setDefaultEditor(Object.class, null); // the lists are for reading, not typing
		table.getTableHeader().setReorderingAllowed(false);
		fitColumns(table);
	}

	private static void fitColumns(JTable table) {
		for (int column = 0; column < table.getColumnCount(); column++) {
			int longest = table.getColumnName(column).length();
			for (int row = 0; row < table.getRowCount(); row++) {
				Object value = table.getValueAt(row, column);
				longest = Math.max(longest, value == null ? 0 : value.toString().length());
			}
			table.getColumnModel().getColumn(column).setPreferredWidth(longest * 5 + 10);
		}
	}

	/** Shows only rows containing the text, in any column and any letter case. */
	public static void search(JTable table, String text) {
		TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>((DefaultTableModel) table.getModel());
		table.setRowSorter(sorter);
		if (!text.isBlank()) {
			sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text.trim())));
		}
	}

	/** The item behind the selected row, or null. Still correct while a search is hiding some rows. */
	public static <T> T selected(JTable table, List<T> items) {
		int row = table.getSelectedRow();
		return row == -1 ? null : items.get(table.convertRowIndexToModel(row));
	}
}
