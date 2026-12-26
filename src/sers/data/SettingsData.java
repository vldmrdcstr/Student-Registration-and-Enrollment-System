package sers.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

import sers.model.Settings;
import sers.model.Term;

/** SQL for the settings table, which has exactly one row. */
public final class SettingsData {

	private SettingsData() {
	}

	public static Settings load(Connection con) throws SQLException {
		return Database.one(con, "SELECT schoolyear, semester, opens, closes, dropuntil, maxunits FROM settings",
				rs -> new Settings(new Term(rs.getString("schoolyear"), rs.getString("semester")),
						rs.getObject("opens", LocalDate.class), rs.getObject("closes", LocalDate.class),
						rs.getObject("dropuntil", LocalDate.class), rs.getInt("maxunits")));
	}

	/** Fails if the newest upgrade file was not run yet. */
	public static void checkVersion(Connection con) throws SQLException {
		Database.number(con, "SELECT COUNT(*) FROM activity WHERE activityid = 0");
	}

	public static void save(Connection con, Settings s) throws SQLException {
		Database.update(con, "UPDATE settings SET schoolyear = ?, semester = ?, opens = CAST(? AS date), "
				+ "closes = CAST(? AS date), dropuntil = CAST(? AS date), maxunits = ?",
				s.term().schoolYear(), s.term().semester(), s.opens(), s.closes(), s.dropUntil(), s.maxUnits());
	}
}
