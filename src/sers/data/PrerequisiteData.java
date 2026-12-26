package sers.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** SQL for the prerequisites table. */
public final class PrerequisiteData {

	private PrerequisiteData() {
	}

	/** By program, then by course code: the codes it needs. Courses without prerequisites are not in it. */
	public static Map<String, Map<String, List<String>>> all(Connection con) throws SQLException {
		Map<String, Map<String, List<String>>> all = new TreeMap<>();
		Database.list(con, "SELECT program, coursecode, needs FROM prerequisites ORDER BY needs",
				rs -> all.computeIfAbsent(rs.getString(1), program -> new TreeMap<>())
						.computeIfAbsent(rs.getString(2), code -> new ArrayList<>()).add(rs.getString(3)));
		return all;
	}

	public static Map<String, List<String>> of(Connection con, String program) throws SQLException {
		return all(con).getOrDefault(program, Map.of());
	}

	public static void replace(Connection con, String program, String code, List<String> needs) throws SQLException {
		Database.update(con, "DELETE FROM prerequisites WHERE program = ? AND coursecode = ?", program, code);
		for (String needed : needs) {
			Database.update(con, "INSERT INTO prerequisites (program, coursecode, needs) VALUES (?, ?, ?)", program, code, needed);
		}
	}

	/** Follows a course that got a new code. The old code may still be used in the other semester. */
	public static void rename(Connection con, String program, String oldCode, String newCode) throws SQLException {
		Database.update(con, "INSERT INTO prerequisites (program, coursecode, needs) SELECT program, ?, needs "
				+ "FROM prerequisites WHERE program = ? AND coursecode = ? AND needs <> ? ON CONFLICT DO NOTHING",
				newCode, program, oldCode, newCode);
		if (Database.number(con, "SELECT COUNT(*) FROM courses WHERE program = ? AND coursecode = ?", program, oldCode) == 0) {
			Database.update(con, "INSERT INTO prerequisites (program, coursecode, needs) SELECT program, coursecode, ? "
					+ "FROM prerequisites WHERE program = ? AND needs = ? AND coursecode <> ? ON CONFLICT DO NOTHING",
					newCode, program, oldCode, newCode);
		}
	}

	/** Forgets codes that no course uses any more. */
	public static void removeUnused(Connection con) throws SQLException {
		Database.update(con, "DELETE FROM prerequisites p WHERE NOT EXISTS (SELECT 1 FROM courses c WHERE c.program = p.program "
				+ "AND c.coursecode = p.coursecode) OR NOT EXISTS (SELECT 1 FROM courses c WHERE c.program = p.program "
				+ "AND c.coursecode = p.needs)");
	}
}
