package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

import sers.data.ActivityData;
import sers.data.Database;
import sers.model.Activity;
import sers.model.Course;
import sers.model.Enrollment;
import sers.model.Student;
import sers.model.Teacher;
import sers.util.Names;

/**
 * The record of who changed what. Every rule adds its entry with the same connection, in the same transaction, as the
 * change itself. So a change is never saved without its entry, and a refused one leaves none.
 */
public final class ActivityLog {

	/** Who does something. */
	record By(String role, String who, String account) {

		static final By ADMIN = new By(Activity.ADMINISTRATOR, "Administrator", LoginService.ADMIN);

		static By teacher(Teacher teacher) {
			return new By(Activity.TEACHER, teacher.name(), teacher.username());
		}

		static By student(Student student) {
			return new By(Activity.STUDENT, student.lastFirst(), student.studentID());
		}
	}

	/** The details of an entry, one "Label: value" on each line. */
	static final class Lines {

		private final StringJoiner lines = new StringJoiner("\n");

		/** Leaves the line out if there is no value. */
		Lines add(String label, Object value) {
			String text = text(value);
			if (!text.isEmpty()) {
				lines.add(label + ": " + text);
			}
			return this;
		}

		/** "Room: 101 -> 102", or nothing if it stayed the same. */
		Lines change(String label, Object before, Object after) {
			String was = text(before), is = text(after);
			if (!Objects.equals(was, is)) {
				lines.add(label + ": " + (was.isEmpty() ? "none" : was) + " \u2192 " + (is.isEmpty() ? "none" : is));
			}
			return this;
		}

		/** What somebody typed can have several lines. Here it has to stay on one. */
		private static String text(Object value) {
			return value == null ? "" : value.toString().trim().replaceAll("\\s+", " ");
		}

		boolean isEmpty() {
			return lines.length() == 0;
		}

		@Override
		public String toString() {
			return lines.toString();
		}
	}

	private ActivityLog() {
	}

	static void add(Connection con, By by, String kind, String action, String about, String code, Lines details) throws SQLException {
		ActivityData.add(con, by.role(), by.who(), by.account(), kind, action, about, code, details.toString());
	}

	static void add(Connection con, By by, String kind, String action, Student about, Lines details) throws SQLException {
		add(con, by, kind, action, about.lastFirst(), about.studentID(), details);
	}

	static void add(Connection con, By by, String kind, String action, Course about, Lines details) throws SQLException {
		add(con, by, kind, action, about.name(), about.code(), details);
	}

	static void add(Connection con, By by, String kind, String action, Teacher about, Lines details) throws SQLException {
		add(con, by, kind, action, about.name(), about.username(), details);
	}

	/** Which semester, program and type an application is for. */
	static Lines lines(Enrollment enrollment) {
		return new Lines().add("Semester", enrollment.term()).add("Program", Names.programYear(enrollment.program(), enrollment.yearLevel()))
				.add("Type", enrollment.isRegular() ? enrollment.type() + ", block " + enrollment.block() : enrollment.type());
	}

	/** Newest first. Null means every kind, everybody, or any time. */
	public static List<Activity> list(String kind, String role, LocalDate since) throws SQLException {
		return Database.read(con -> ActivityData.list(con, kind, role, since));
	}
}
