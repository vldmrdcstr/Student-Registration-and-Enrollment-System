package sers.ui.look;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

import sers.util.AppConfig;

/** Says in plain words what went wrong with the database. */
public final class Problems {

	private Problems() {
	}

	public static String explain(SQLException e) {
		e.printStackTrace();
		Path settings = AppConfig.file();
		String where = settings.getFileName() + " in the folder \"" + settings.getParent().getFileName() + "\"";
		String state = e.getSQLState() == null ? "" : e.getSQLState();
		if (!Files.exists(settings) && (state.startsWith("08") || state.startsWith("28") || state.equals("3D000"))) {
			return "The settings are missing. Please put " + where + " and fill in the database password (see README).";
		}
		if (state.equals("08004")) {
			return "The database did not let the app in. Please check the password in " + where + ".";
		}
		if (state.startsWith("08")) {
			return "Cannot reach the database. Is PostgreSQL running?";
		}
		if (state.startsWith("28") || state.equals("3D000")) {
			return "Cannot sign in to the database. Please check " + where + ".";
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
