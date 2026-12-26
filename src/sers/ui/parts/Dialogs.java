package sers.ui.parts;

import java.awt.Component;
import java.sql.SQLException;

import javax.swing.JOptionPane;

import sers.service.RuleException;

/** Runs something that can fail, and tells the user why if it does. */
public final class Dialogs {

	public interface Task {
		void run() throws SQLException;
	}

	private Dialogs() {
	}

	/** Returns true if the task finished. Otherwise the user has already been told what went wrong. */
	public static boolean attempt(Component parent, Task task) {
		try {
			task.run();
			return true;
		} catch (RuleException e) {
			JOptionPane.showMessageDialog(parent, e.getMessage());
		} catch (SQLException e) {
			e.printStackTrace();
			JOptionPane.showMessageDialog(parent, explain(e), "Error", JOptionPane.ERROR_MESSAGE);
		}
		return false;
	}

	private static String explain(SQLException e) {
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

	public static boolean confirm(Component parent, String question) {
		return JOptionPane.showConfirmDialog(parent, question, "Please confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
	}
}
