package sers.ui.parts;

import sers.data.Database;

import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

/** Fills, searches and reads the tables on every screen. */
public final class Tables {

	private Tables() {
	}

	/** Replaces the table's rows with the query result, one database column per table column. */
	public static void fill(JTable table, String sql, List<?> params, String... columns) throws SQLException {
		DefaultTableModel model = (DefaultTableModel) table.getModel();
		Database.query(sql, rs -> {
			model.setRowCount(0);
			while (rs.next()) {
				Object[] row = new Object[columns.length];
				for (int i = 0; i < columns.length; i++) {
					row[i] = rs.getString(columns[i]);
				}
				model.addRow(row);
			}
			return null;
		}, params.toArray());
		table.setRowHeight(43);
		table.setDefaultEditor(Object.class, null); // the lists are for reading, not typing
		table.getTableHeader().setReorderingAllowed(false);
		fitColumns(table);
	}

	/** Keeps a column's data (such as a hidden ID) but does not show it. */
	public static void hide(JTable table, int... columns) {
		for (int column : columns) {
			TableColumn tableColumn = table.getColumnModel().getColumn(column);
			tableColumn.setMinWidth(0);
			tableColumn.setMaxWidth(0);
			tableColumn.setWidth(0);
		}
	}

	public static void fitColumns(JTable table) {
		for (int column = 0; column < table.getColumnCount(); column++) {
			int longest = 0;
			for (int row = 0; row < table.getRowCount(); row++) {
				Object value = table.getValueAt(row, column);
				longest = Math.max(longest, value == null ? 0 : value.toString().length());
			}
			table.getColumnModel().getColumn(column).setPreferredWidth(longest * 5);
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

	public static boolean hasSelection(JTable table) {
		return table.getSelectedRow() != -1;
	}

	/** Reads a cell of the selected row. Still correct while a search is hiding some rows. */
	public static String selected(JTable table, int column) {
		int row = table.convertRowIndexToModel(table.getSelectedRow());
		Object value = table.getModel().getValueAt(row, column);
		return value == null ? "" : value.toString();
	}
}
