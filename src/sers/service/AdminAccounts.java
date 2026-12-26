package sers.service;

import sers.data.Database;
import sers.ui.parts.PasswordDialog;

import java.awt.Component;
import java.sql.SQLException;

/** Administrator sign-in. Accounts live in the admins table, never in the code. */
public final class AdminAccounts {

	private AdminAccounts() {
	}

	public static boolean isValid(String username, char[] password) throws SQLException {
		String stored = Database.query("SELECT password_hash FROM admins WHERE username = ?",
				rs -> rs.next() ? rs.getString(1) : null, username);
		return Passwords.matches(password, stored);
	}

	/** The first time the app runs there is no administrator yet, so ask for a password. */
	public static void setUpFirstAdmin(Component parent) {
		try {
			if (Database.number("SELECT COUNT(*) FROM admins") > 0) {
				return;
			}
			char[] password = PasswordDialog.ask(parent, "First-time setup",
					"Welcome! Choose a password for the administrator account (username: admin).");
			if (password != null) {
				Database.update("INSERT INTO admins (username, password_hash) VALUES ('admin', ?)", Passwords.hash(password));
			}
		} catch (SQLException e) {
			Database.showError(parent, e);
		}
	}
}
