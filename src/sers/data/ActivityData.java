package sers.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import sers.model.Activity;

/** SQL for the activity table. The database refuses to change or delete what is in it. */
public final class ActivityData {

	private ActivityData() {
	}

	/** The database fills in the ID and the time. */
	public static void add(Connection con, String role, String who, String account, String kind, String action, String about,
			String code, String details) throws SQLException {
		Database.update(con, "INSERT INTO activity (role, who, account, kind, action, about, code, details) "
				+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?)", role, who, account, kind, action, about, code, details);
	}

	/** Newest first. Null means every kind, everybody, or any time. */
	public static List<Activity> list(Connection con, String kind, String role, LocalDate since) throws SQLException {
		return Database.list(con, "SELECT activityid, happened, role, who, account, kind, action, about, code, details FROM activity "
				+ "WHERE (CAST(? AS text) IS NULL OR kind = ?) AND (CAST(? AS text) IS NULL OR role = ?) "
				+ "AND (CAST(? AS date) IS NULL OR happened >= CAST(? AS date)) ORDER BY activityid DESC",
				rs -> new Activity(rs.getLong("activityid"), rs.getObject("happened", LocalDateTime.class), rs.getString("role"),
						rs.getString("who"), rs.getString("account"), rs.getString("kind"), rs.getString("action"),
						rs.getString("about"), rs.getString("code"), rs.getString("details")),
				kind, kind, role, role, since, since);
	}
}
