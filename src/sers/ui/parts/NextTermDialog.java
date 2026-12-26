package sers.ui.parts;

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
		JComboBox<String> type = new JComboBox<>(new String[] { Enrollment.REGULAR, Enrollment.IRREGULAR });
		type.setSelectedItem(next.type());
		JComboBox<String> block = new JComboBox<>(Names.blocks(next.program(), next.yearLevel()).toArray(new String[0]));
		block.setEnabled(Enrollment.REGULAR.equals(next.type()));
		type.addActionListener(e -> block.setEnabled(Enrollment.REGULAR.equals(type.getSelectedItem())));

		JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
		add(form, "Semester:", new JLabel(next.term().toString()));
		add(form, "Program:", new JLabel(Names.programYear(next.program(), next.yearLevel())));
		add(form, "Type:", type);
		add(form, "Block (regular students):", block);
		form.add(new JLabel("Choose Irregular if you failed or skipped a course."));

		if (JOptionPane.showConfirmDialog(parent, form, "Enroll for New Semester", JOptionPane.OK_CANCEL_OPTION,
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
