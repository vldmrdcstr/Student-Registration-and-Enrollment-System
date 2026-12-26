package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.PrerequisiteData;
import sers.model.Activity;
import sers.model.Course;
import sers.model.Filter;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Names;

/** Which courses must be passed before others. */
public final class PrerequisiteService {

	private PrerequisiteService() {
	}

	/** By program, then by course code: the codes it needs. */
	public static Map<String, Map<String, List<String>>> all() throws SQLException {
		return Database.read(PrerequisiteData::all);
	}

	/** Courses that can be a prerequisite of this one: those the program offers in an earlier semester. */
	public static List<Course> candidates(Course course) throws SQLException {
		return Database.read(con -> {
			Map<String, Course> first = firstOffered(con, course.program());
			if (!first.containsKey(course.code())) {
				throw new RuleException("This course was changed in the meantime. Please open Course Management again.");
			}
			int position = first.get(course.code()).position();
			return first.values().stream().filter(c -> c.position() < position).toList();
		});
	}

	public static void save(Course course, List<String> needs) throws SQLException {
		Database.inTransaction(con -> {
			String before = needs(con, course);
			PrerequisiteData.replace(con, course.program(), course.code(), needs);
			PrerequisiteData.removeUnused(con);
			checkOrder(con, course.program());
			Lines changes = new Lines().change("Needs", before, needs(con, course));
			if (!changes.isEmpty()) {
				ActivityLog.add(con, By.ADMIN, Activity.COURSES, "Changed the prerequisites", course,
						changes.add("Program", Names.shortProgram(course.program())));
			}
			return null;
		});
	}

	private static String needs(Connection con, Course course) throws SQLException {
		return String.join(", ", PrerequisiteData.of(con, course.program()).getOrDefault(course.code(), List.of()));
	}

	/** Refuses prerequisites nobody could meet in time. This also makes circles impossible. */
	static void checkOrder(Connection con, String program) throws SQLException {
		Map<String, Course> first = firstOffered(con, program);
		for (Map.Entry<String, List<String>> entry : PrerequisiteData.of(con, program).entrySet()) {
			for (String needed : entry.getValue()) {
				if (first.get(needed).position() >= first.get(entry.getKey()).position()) {
					throw new RuleException(entry.getKey() + " needs " + needed + ", so " + needed
							+ " must be offered in an earlier semester. Please check the prerequisites.");
				}
			}
		}
	}

	private static Map<String, Course> firstOffered(Connection con, String program) throws SQLException {
		return Course.firstOffered(CourseData.list(con, new Filter(program, null, null, null), false));
	}
}
