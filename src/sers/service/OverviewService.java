package sers.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import sers.data.Database;
import sers.data.OverviewData;
import sers.data.SettingsData;
import sers.model.Course;
import sers.model.Waiting;

/** What the administrator sees on the home page. */
public final class OverviewService {

	private OverviewService() {
	}

	public static Waiting waiting() throws SQLException {
		return Database.read(con -> OverviewData.waiting(con, PaymentService.MISCELLANEOUS));
	}

	/** Students enrolled in the current semester: program, then "1st Year" to "4th Year", then how many. */
	public static Map<String, Map<String, Integer>> enrolled() throws SQLException {
		return Database.read(con -> OverviewData.enrolled(con, SettingsData.load(con).term()));
	}

	public static List<Course> almostFull() throws SQLException {
		return Database.read(con -> OverviewData.almostFull(con, SettingsData.load(con).term().semester()));
	}
}
