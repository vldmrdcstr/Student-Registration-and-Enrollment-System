package sers.ui.parts;

import java.awt.Component;
import java.awt.Dimension;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import sers.model.Payment;

/** Lists every payment a student made. */
public final class HistoryDialog {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.ENGLISH);

	private HistoryDialog() {
	}

	public static void show(Component parent, List<Payment> payments) {
		if (payments.isEmpty()) {
			JOptionPane.showMessageDialog(parent, "No payments yet.");
			return;
		}
		JTable table = new JTable(new DefaultTableModel(new String[] { "Date", "Semester", "Payment", "Amount (Php)" }, 0));
		Tables.fill(table, payments, p -> new Object[] { p.paidOn() == null ? "Not recorded" : DATE.format(p.paidOn()),
				p.term(), p.method(), p.amount() });
		table.setRowHeight(28);
		JScrollPane scroll = new JScrollPane(table);
		scroll.setPreferredSize(new Dimension(620, 260));
		JOptionPane.showMessageDialog(parent, scroll, "Payment History", JOptionPane.PLAIN_MESSAGE);
	}
}
