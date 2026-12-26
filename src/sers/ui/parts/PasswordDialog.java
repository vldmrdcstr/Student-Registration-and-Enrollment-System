package sers.ui.parts;

import sers.service.Passwords;

import java.awt.Component;
import java.awt.GridLayout;
import java.util.Arrays;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;

/** Asks for a new password twice. */
public final class PasswordDialog {

	private PasswordDialog() {
	}

	/** Returns the new password, or null if the user cancelled. */
	public static char[] ask(Component parent, String title, String message) {
		JPasswordField first = new JPasswordField();
		JPasswordField second = new JPasswordField();
		JPanel panel = new JPanel(new GridLayout(0, 1, 0, 4));
		panel.add(new JLabel(message));
		panel.add(new JLabel("New password (at least " + Passwords.MIN_LENGTH + " characters):"));
		panel.add(first);
		panel.add(new JLabel("Type it again:"));
		panel.add(second);

		while (JOptionPane.showConfirmDialog(parent, panel, title, JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
			char[] password = first.getPassword();
			if (password.length < Passwords.MIN_LENGTH) {
				JOptionPane.showMessageDialog(parent, "Please use at least " + Passwords.MIN_LENGTH + " characters.");
			} else if (!Arrays.equals(password, second.getPassword())) {
				JOptionPane.showMessageDialog(parent, "The two passwords are not the same.");
			} else {
				return password;
			}
		}
		return null;
	}
}
