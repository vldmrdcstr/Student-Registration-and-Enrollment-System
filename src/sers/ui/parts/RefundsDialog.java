package sers.ui.parts;

import java.awt.Component;
import java.awt.Dimension;
import java.sql.SQLException;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import sers.model.Refund;
import sers.service.PaymentService;

/** Shows who paid more than they owe, and records the money given back. */
public final class RefundsDialog {

	private RefundsDialog() {
	}

	public static void show(Component parent) throws SQLException {
		while (true) {
			List<Refund> refunds = PaymentService.refunds();
			if (refunds.isEmpty()) {
				JOptionPane.showMessageDialog(parent, "No refunds to give right now.");
				return;
			}
			JTable table = new JTable(new DefaultTableModel(
					new String[] { "Student ID", "Fullname", "Semester", "Status", "Refund (Php)" }, 0));
			Tables.fill(table, refunds, r -> new Object[] { r.student().studentID(), r.student().lastFirst(), r.term(), r.status(), r.amount() });
			table.setRowHeight(28);
			JScrollPane scroll = new JScrollPane(table);
			scroll.setPreferredSize(new Dimension(680, 300));

			String[] buttons = { "Record Refund", "Close" };
			if (JOptionPane.showOptionDialog(parent, scroll, "Refunds", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
					null, buttons, buttons[1]) != 0) {
				return;
			}
			Refund refund = Tables.selected(table, refunds);
			if (refund == null) {
				JOptionPane.showMessageDialog(parent, "Please select a student first.");
			} else if (Dialogs.confirm(parent, "Was Php " + refund.amount() + " given back to " + refund.student().lastFirst() + "?")) {
				Dialogs.attempt(parent, () -> PaymentService.refund(refund));
			}
		}
	}
}
