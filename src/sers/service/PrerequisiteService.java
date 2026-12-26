package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.PrerequisiteData;
import sers.model.Course;
import sers.model.Filter;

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
			PrerequisiteData.replace(con, course.program(), course.code(), needs);
			PrerequisiteData.removeUnused(con);
			checkOrder(con, course.program());
			return null;
		});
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

	/** Each course code of a program once, at the earliest place it is offered. */
	private static Map<String, Course> firstOffered(Connection con, String program) throws SQLException {
		Map<String, Course> first = new LinkedHashMap<>();
		for (Course course : CourseData.list(con, new Filter(program, null, null, null), false)) {
			first.merge(course.code(), course, (a, b) -> b.position() < a.position() ? b : a);
		}
		return first;
	}
}
