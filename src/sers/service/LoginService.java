package sers.service;

import java.sql.SQLException;

import sers.data.AdminData;
import sers.data.Database;
import sers.data.StudentData;
import sers.model.Student;

/** Signing in, for administrators and students. */
public final class LoginService {

	private static final String ADMIN = "admin";

	private LoginService() {
	}

	/** The first time the app runs, nobody has chosen the administrator password yet. */
	public static boolean needsFirstAdmin() throws SQLException {
		return Database.read(AdminData::count) == 0;
	}

	public static void createFirstAdmin(char[] password) throws SQLException {
		if (needsFirstAdmin()) {
			String hash = Passwords.hash(password);
			Database.inTransaction(con -> {
				AdminData.add(con, ADMIN, hash);
				return null;
			});
		}
	}

	public static boolean isAdmin(String username, char[] password) throws SQLException {
		return Passwords.matches(password, Database.read(con -> AdminData.passwordHash(con, username)));
	}

	/** Returns the student, or null if the ID or password is wrong. */
	public static Student signIn(String studentID, char[] password) throws SQLException {
		String stored = Database.read(con -> StudentData.password(con, studentID));
		if (!Passwords.matches(password, stored)) {
			return null;
		}
		if (Passwords.isPlainText(stored)) {
			changePassword(studentID, password); // from the original app: replace it with a hash
		}
		return Database.read(con -> StudentData.find(con, studentID));
	}

	static void changePassword(String studentID, char[] password) throws SQLException {
		String hash = Passwords.hash(password);
		Database.inTransaction(con -> {
			StudentData.setPassword(con, studentID, hash);
			return null;
		});
	}
}
