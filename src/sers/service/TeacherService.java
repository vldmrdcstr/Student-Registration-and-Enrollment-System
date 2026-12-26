package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;

import sers.data.AdminData;
import sers.data.CourseData;
import sers.data.Database;
import sers.data.TeacherData;
import sers.model.Activity;
import sers.model.Course;
import sers.model.Login;
import sers.model.Teacher;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Names;

/** The accounts of teachers, and which courses they teach. */
public final class TeacherService {

	private TeacherService() {
	}

	public static List<Teacher> list() throws SQLException {
		return Database.read(TeacherData::list);
	}

	/** The teacher as they are now. Refuses an account that was closed in the meantime. */
	public static Teacher current(int id) throws SQLException {
		return Database.read(con -> active(con, id));
	}

	static Teacher active(Connection con, int id) throws SQLException {
		Teacher teacher = TeacherData.find(con, id);
		if (teacher == null || !teacher.active()) {
			throw new RuleException("This teacher account is closed. Please ask the administrator.");
		}
		return teacher;
	}

	/** Makes an account with a random password, which the teacher replaces the first time they sign in. */
	public static Login add(String name, String username) throws SQLException {
		String password = Passwords.randomPassword(), hash = Passwords.hash(password.toCharArray());
		return Database.inTransaction(con -> {
			String checked = check(con, 0, name, username);
			Teacher added = TeacherData.find(con, TeacherData.insert(con, checked, name.trim(), hash));
			ActivityLog.add(con, By.ADMIN, Activity.ACCOUNTS, "Added a teacher", added, new Lines());
			return new Login(checked, password);
		});
	}

	public static void change(int id, String name, String username) throws SQLException {
		Database.inTransaction(con -> {
			Teacher old = TeacherData.find(con, id);
			TeacherData.update(con, id, check(con, id, name, username), name.trim());
			Teacher now = TeacherData.find(con, id);
			Lines changes = new Lines().change("Name", old.name(), now.name()).change("Username", old.username(), now.username());
			if (!changes.isEmpty()) {
				ActivityLog.add(con, By.ADMIN, Activity.ACCOUNTS, "Changed a teacher's name", now, changes);
			}
			return null;
		});
	}

	/** Returns the username the way it is stored. */
	private static String check(Connection con, int id, String name, String username) throws SQLException {
		if (name.isBlank()) {
			throw new RuleException("Please type the teacher's name.");
		}
		if (name.trim().equalsIgnoreCase(Course.TO_BE_ANNOUNCED)) {
			throw new RuleException("\"" + Course.TO_BE_ANNOUNCED + "\" is what courses without a teacher say. Please type a real name.");
		}
		String wanted = username.trim().toLowerCase(Locale.ROOT);
		if (!wanted.matches("[a-z][a-z0-9._-]{2,29}")) { // starts with a letter, so it never looks like a student ID
			throw new RuleException("The username needs 3 to 30 letters or numbers, without spaces, and has to start with a letter.");
		}
		Teacher other = TeacherData.find(con, wanted);
		if (other != null && other.id() != id || AdminData.passwordHash(con, wanted) != null) {
			throw new RuleException("The username " + wanted + " is already used. Please choose another one.");
		}
		return wanted;
	}

	/** Gives the teacher a new random password. The old one stops working right away. */
	public static Login resetPassword(int id) throws SQLException {
		String password = Passwords.randomPassword(), hash = Passwords.hash(password.toCharArray());
		return Database.inTransaction(con -> {
			Teacher teacher = active(con, id);
			TeacherData.setPassword(con, id, hash, true);
			ActivityLog.add(con, By.ADMIN, Activity.ACCOUNTS, "Gave a teacher a new password", teacher, new Lines());
			return new Login(teacher.username(), password);
		});
	}

	/** A closed account cannot sign in. Its courses and grades stay as they are. */
	public static void setActive(int id, boolean active) throws SQLException {
		Database.inTransaction(con -> {
			Teacher teacher = TeacherData.find(con, id);
			if (teacher != null && teacher.active() != active) {
				TeacherData.setActive(con, id, active);
				ActivityLog.add(con, By.ADMIN, Activity.ACCOUNTS, active ? "Opened a teacher's account" : "Closed a teacher's account",
						teacher, new Lines());
			}
			return null;
		});
	}

	// ---- Who teaches what ----

	/** Courses that need a teacher. Closed ones are only in it while they have enrolled students or a teacher. */
	public static List<Course> courses() throws SQLException {
		return Database.read(CourseData::toTeach);
	}

	/** Courses without an account whose typed instructor has this name. */
	public static List<Course> coursesNamed(String name) throws SQLException {
		return courses().stream().filter(c -> c.teacherID() == null && c.instructor().equalsIgnoreCase(name.trim())).toList();
	}

	/** Things that are probably mistakes but can be right: courses of somebody else, and classes at the same time. */
	public static List<String> warnings(int teacherID, Collection<Integer> added, Collection<Integer> removed) throws SQLException {
		List<Course> all = courses();
		List<String> warnings = new ArrayList<>();
		for (Course course : all) {
			if (added.contains(course.id()) && course.teacherID() != null && course.teacherID() != teacherID) {
				warnings.add(course.code() + " " + course.name() + " is with " + course.instructor() + " now");
			}
		}
		List<Course> after = all.stream().filter(c -> c.offered() && !removed.contains(c.id())
				&& (added.contains(c.id()) || c.teacherID() != null && c.teacherID() == teacherID)).toList();
		for (int i = 0; i < after.size(); i++) {
			for (Course other : after.subList(i + 1, after.size())) {
				Course course = after.get(i);
				if ((added.contains(course.id()) || added.contains(other.id())) && clash(course, other)) {
					warnings.add(course.code() + " and " + other.code() + " are at the same time (" + course.schedule() + ")");
				}
			}
		}
		return warnings;
	}

	/** Two programs can share one class, which has the same time and room for both. */
	private static boolean clash(Course a, Course b) {
		return a.semester().equals(b.semester()) && a.timeSlot() != null && b.timeSlot() != null && a.timeSlot().overlaps(b.timeSlot())
				&& !(a.room().equalsIgnoreCase(b.room()) && a.timeSlot().equals(b.timeSlot()));
	}

	/** "BSIT101 for 1st Year IT", because programs can use the same code. */
	private static String name(Course course) {
		return course.code() + " for " + course.yearLevel() + " " + Names.programCode(course.program());
	}

	/** Gives courses to a teacher and takes others away. A course has one teacher, so it leaves the one it had. */
	public static void changeCourses(int teacherID, Collection<Integer> added, Collection<Integer> removed) throws SQLException {
		Database.inTransaction(con -> {
			Teacher teacher = active(con, teacherID);
			List<String> given = new ArrayList<>(), taken = new ArrayList<>();
			for (int id : new TreeSet<>(added)) {
				Course course = CourseData.lock(con, id);
				if (course != null && !Objects.equals(course.teacherID(), teacherID)) {
					CourseData.setTeacher(con, id, teacherID);
					given.add(name(course) + (course.teacherID() == null ? "" : ", from " + course.instructor()));
				}
			}
			for (int id : new TreeSet<>(removed)) {
				Course course = CourseData.lock(con, id);
				if (course != null && course.teacherID() != null && course.teacherID() == teacherID) { // not if it already went to somebody else
					CourseData.setTeacher(con, id, null);
					taken.add(name(course));
				}
			}
			Lines changes = new Lines().add("Given", String.join("; ", given)).add("Taken away", String.join("; ", taken));
			if (!changes.isEmpty()) {
				ActivityLog.add(con, By.ADMIN, Activity.COURSES, "Changed a teacher's courses", teacher, changes);
			}
			return null;
		});
	}
}
