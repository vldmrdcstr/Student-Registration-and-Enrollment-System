package sers.data;

import java.sql.Connection;
import java.sql.SQLException;

/** SQL for the admins table. */
public final class AdminData {

	private AdminData() {
	}

	public static int count(Connection con) throws SQLException {
		return Database.number(con, "SELECT COUNT(*) FROM admins");
	}

	/** Null if there is no such administrator. */
	public static String passwordHash(Connection con, String username) throws SQLException {
		return Database.one(con, "SELECT password_hash FROM admins WHERE username = ?", rs -> rs.getString(1), username);
	}

	public static void add(Connection con, String username, String passwordHash) throws SQLException {
		Database.update(con, "INSERT INTO admins (username, password_hash) VALUES (?, ?)", username, passwordHash);
	}
}
