package sers.ui.parts;

import java.awt.Component;
import java.awt.GridLayout;
import java.sql.SQLException;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import sers.model.Settings;
import sers.model.Term;
import sers.service.SettingsService;
import sers.util.Checks;

/** Lets the administrator choose the current semester and the enrollment dates. */
public final class SettingsDialog {

	private SettingsDialog() {
	}

	/** Returns true if something was saved. */
	public static boolean show(Component parent) throws SQLException {
		Settings settings = SettingsService.current();
		JTextField schoolYear = new JTextField(settings.term().schoolYear());
		JComboBox<String> semester = new JComboBox<>(new String[] { Term.FIRST, Term.SECOND });
		semester.setSelectedItem(settings.term().semester());
		JTextField opens = new JTextField(Checks.text(settings.opens()));
		JTextField closes = new JTextField(Checks.text(settings.closes()));
		JTextField dropUntil = new JTextField(Checks.text(settings.dropUntil()));
		JTextField maxUnits = new JTextField(String.valueOf(settings.maxUnits()));

		JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));
		add(form, "School year (2026-2027):", schoolYear);
		add(form, "Semester open for enrollment:", semester);
		add(form, "Enrollment opens (MM/dd/yyyy):", opens);
		add(form, "Enrollment closes (MM/dd/yyyy):", closes);
		add(form, "Last day to drop (MM/dd/yyyy):", dropUntil);
		add(form, "Most units per irregular student:", maxUnits);
		form.add(new JLabel("Leave a date empty for no limit."));

		while (JOptionPane.showConfirmDialog(parent, form, "Enrollment Settings", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
			if (Dialogs.attempt(parent, () -> SettingsService.save(schoolYear.getText(), (String) semester.getSelectedItem(),
					opens.getText(), closes.getText(), dropUntil.getText(), maxUnits.getText()))) {
				return true;
			}
		}
		return false;
	}

	private static void add(JPanel form, String label, Component field) {
		form.add(new JLabel(label));
		form.add(field);
	}
}
