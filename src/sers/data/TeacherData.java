package sers.data;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import sers.model.Teacher;

/** SQL for the teachers table. */
public final class TeacherData {

	private static final String SELECT = "SELECT t.teacherid, t.username, t.name, t.newpassword, t.active, "
			+ "(SELECT COUNT(*) FROM courses c WHERE c.teacherid = t.teacherid) AS courses FROM teachers t ";

	private TeacherData() {
	}

	private static Teacher read(ResultSet rs) throws SQLException {
		return new Teacher(rs.getInt("teacherid"), rs.getString("username"), rs.getString("name"), rs.getBoolean("newpassword"),
				rs.getBoolean("active"), rs.getInt("courses"));
	}

	public static List<Teacher> list(Connection con) throws SQLException {
		return Database.list(con, SELECT + "ORDER BY LOWER(t.name), t.username", TeacherData::read);
	}

	/** Null if there is no such teacher. */
	public static Teacher find(Connection con, int id) throws SQLException {
		return Database.one(con, SELECT + "WHERE t.teacherid = ?", TeacherData::read, id);
	}

	/** Null if there is no such teacher. Usernames are stored in small letters. */
	public static Teacher find(Connection con, String username) throws SQLException {
		return Database.one(con, SELECT + "WHERE t.username = ?", TeacherData::read, username);
	}

	public static String passwordHash(Connection con, int id) throws SQLException {
		return Database.one(con, "SELECT password_hash FROM teachers WHERE teacherid = ?", rs -> rs.getString(1), id);
	}

	/** Returns the new teacher's ID. */
	public static int insert(Connection con, String username, String name, String passwordHash) throws SQLException {
		return Database.number(con, "INSERT INTO teachers (username, name, password_hash) VALUES (?, ?, ?) RETURNING teacherid",
				username, name, passwordHash);
	}

	public static void update(Connection con, int id, String username, String name) throws SQLException {
		Database.update(con, "UPDATE teachers SET username = ?, name = ? WHERE teacherid = ?", username, name, id);
	}

	/** "mustChange" makes the teacher choose another password the next time they sign in. */
	public static void setPassword(Connection con, int id, String passwordHash, boolean mustChange) throws SQLException {
		Database.update(con, "UPDATE teachers SET password_hash = ?, newpassword = ? WHERE teacherid = ?", passwordHash, mustChange, id);
	}

	public static void setActive(Connection con, int id, boolean active) throws SQLException {
		Database.update(con, "UPDATE teachers SET active = ? WHERE teacherid = ?", active, id);
	}
}
