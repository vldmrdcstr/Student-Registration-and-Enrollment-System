package sers.ui.look;

import java.sql.SQLException;

/** Says in plain words what went wrong with the database. */
public final class Problems {

	private Problems() {
	}

	public static String explain(SQLException e) {
		e.printStackTrace();
		String state = e.getSQLState() == null ? "" : e.getSQLState();
		if (state.startsWith("08")) {
			return "Cannot reach the database. Is PostgreSQL running?";
		}
		if (state.startsWith("28") || state.equals("3D000")) {
			return "Cannot sign in to the database. Please check config.properties.";
		}
		if (state.equals("42P01") || state.equals("42703")) {
			return "The database is not set up for this version. Please run the upgrade files in the database folder (see README).";
		}
		if (state.equals("22001")) {
			return "Something you typed is too long. Please shorten it.";
		}
		return "Database error: " + e.getMessage();
	}
}
