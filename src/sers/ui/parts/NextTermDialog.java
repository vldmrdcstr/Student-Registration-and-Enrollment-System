package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import sers.model.Enrollment;
import sers.model.NextTerm;
import sers.model.TermChoice;
import sers.util.Names;

/** Lets a returning student choose their type and block for the new semester. */
public final class NextTermDialog {

	private NextTermDialog() {
	}

	/** Returns null if the student cancelled. */
	public static TermChoice ask(Component parent, NextTerm next) {
		boolean canBeRegular = next.whyIrregular() == null;
		JComboBox<String> type = new JComboBox<>(canBeRegular ? new String[] { Enrollment.REGULAR, Enrollment.IRREGULAR }
				: new String[] { Enrollment.IRREGULAR });
		type.setSelectedItem(next.type());
		JComboBox<String> block = new JComboBox<>(Names.blocks(next.program(), next.yearLevel()).toArray(new String[0]));
		block.setEnabled(Enrollment.REGULAR.equals(next.type()));
		type.addActionListener(e -> block.setEnabled(Enrollment.REGULAR.equals(type.getSelectedItem())));

		JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
		add(form, "Semester:", new JLabel(next.term().toString()));
		add(form, "Program:", new JLabel(Names.programYear(next.program(), next.yearLevel())));
		add(form, "Type:", type);
		add(form, "Block (regular students):", block);
		String note = canBeRegular ? "Irregular students choose their courses one by one with the registrar."
				: "You can only enroll as Irregular. " + next.whyIrregular() + " The registrar will choose your courses with you.";
		JPanel panel = new JPanel(new BorderLayout(0, 12));
		panel.add(form, BorderLayout.CENTER);
		panel.add(new JLabel("<html><div style='width:380px'>" + ApplicantSummary.escape(note) + "</div></html>"), BorderLayout.SOUTH);

		if (JOptionPane.showConfirmDialog(parent, panel, "Enroll for New Semester", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
			return null;
		}
		return new TermChoice((String) type.getSelectedItem(), (String) block.getSelectedItem());
	}

	private static void add(JPanel form, String label, Component field) {
		form.add(new JLabel(label));
		form.add(field);
	}
}
