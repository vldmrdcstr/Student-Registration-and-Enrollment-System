package sers.ui.parts;

import java.awt.Component;
import java.sql.SQLException;

import sers.service.RuleException;
import sers.ui.look.Popup;
import sers.ui.look.Problems;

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
			Popup.tell(parent, "Please note", e.getMessage());
		} catch (SQLException e) {
			Popup.tell(parent, "Database problem", Problems.explain(e));
		}
		return false;
	}

	public static boolean confirm(Component parent, String question) {
		return Popup.confirm(parent, "Please confirm", question, "Yes");
	}
}
