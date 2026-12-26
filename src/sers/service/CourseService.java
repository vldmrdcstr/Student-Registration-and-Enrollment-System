package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.PrerequisiteData;
import sers.model.Activity;
import sers.model.Course;
import sers.model.Filter;
import sers.model.TimeSlot;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Checks;
import sers.util.Names;

/** Adding and changing courses. */
public final class CourseService {

	public static final int DEFAULT_SLOTS = 40;

	private CourseService() {
	}

	public static List<Course> list(Filter filter) throws SQLException {
		return Database.read(con -> CourseData.list(con, filter, false));
	}

	/** Refuses a course that cannot be right, and returns it with its time written the standard way. */
	public static Course check(Course c) throws SQLException {
		if (Checks.anyBlank(c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), c.instructor(), c.day(), c.time(), c.room())) {
			throw new RuleException("Please fill in every field.");
		}
		if (c.units() < 1 || c.fee() < 0) {
			throw new RuleException("Please choose the number of units.");
		}
		if (c.slots() < 1 || c.slots() > 1000) {
			throw new RuleException("Slots must be a number from 1 to 1000.");
		}
		TimeSlot time = c.timeSlot();
		if (time == null) {
			throw new RuleException("Time must look like 08:00 AM - 10:00 AM, and end after it starts.");
		}
		Database.read(con -> {
			if (CourseData.codeIsUsed(con, c)) {
				throw new RuleException(c.code() + " already exists for this program, year level and semester.");
			}
			Course old = CourseData.find(con, c.id());
			if (c.teacherID() != null && (old == null || !c.teacherID().equals(old.teacherID()))) {
				TeacherService.active(con, c.teacherID());
			}
			if (old != null) {
				if (c.slots() < old.taken()) {
					throw new RuleException(old.taken() + " students are already in this course, so it needs at least that many slots.");
				}
				boolean moved = !c.program().equals(old.program()) || !c.semester().equals(old.semester())
						|| !c.yearLevel().equals(old.yearLevel());
				if (moved && CourseData.hasStudents(con, c.id())) {
					throw new RuleException("Students already have this course, so its program, year level and semester cannot change. "
							+ "Please add a new course instead.");
				}
			}
			return null;
		});
		String code = Database.read(con -> CourseData.spelling(con, c.program(), c.code().trim(), c.id()));
		return new Course(c.id(), c.program(), code, c.name().trim(), c.semester(), c.yearLevel(), c.instructor().trim(),
				c.units(), c.day(), time.time(), c.room().trim(), c.fee(), c.slots(), c.offered(), c.taken(), c.teacherID());
	}

	/** Things that are probably mistakes but can be right, such as two programs sharing one class. */
	public static List<String> warnings(Course c) throws SQLException {
		return Database.read(con -> {
			List<String> warnings = new ArrayList<>();
			Course old = CourseData.find(con, c.id());
			if (old != null && old.semester().equals(c.semester()) && old.day().equals(c.day()) && old.room().equals(c.room())
					&& (old.sameInstructor(c) || old.instructor().equals(c.instructor())) && c.timeSlot().equals(old.timeSlot())) {
				return warnings; // the schedule did not change
			}
			for (Course other : CourseData.list(con, new Filter(null, null, c.semester(), null), true)) {
				if (other.id() == c.id() || !c.timeSlot().overlaps(other.timeSlot())) {
					continue;
				}
				String when = other.code() + " " + other.name() + " (" + other.schedule() + ")";
				if (other.room().equalsIgnoreCase(c.room())) {
					warnings.add("Room " + c.room() + " is used by " + when);
				}
				if (other.sameInstructor(c)) {
					warnings.add(c.instructor() + " is teaching " + when);
				}
				if (other.program().equals(c.program()) && other.yearLevel().equals(c.yearLevel())) {
					warnings.add("The same students have " + when);
				}
			}
			long clashes = CourseData.otherClassesOfStudents(con, c.id()).stream()
					.filter(x -> c.timeSlot().overlaps(x.time())).mapToInt(x -> x.enrollmentID()).distinct().count();
			if (clashes > 0) {
				warnings.add(clashes + " student(s) already in this course have another class at that time");
			}
			return warnings;
		});
	}

	private static Lines changes(Course old, Course now) {
		return new Lines().change("Code", old.code(), now.code()).change("Name", old.name(), now.name())
				.change("Program", Names.programYear(old.program(), old.yearLevel()), Names.programYear(now.program(), now.yearLevel()))
				.change("Semester", old.semester(), now.semester()).change("Instructor", old.instructor(), now.instructor())
				.change("Units", old.units(), now.units()).change("Day", old.day(), now.day()).change("Time", old.time(), now.time())
				.change("Room", old.room(), now.room()).change("Fee", Names.money(old.fee()), Names.money(now.fee()))
				.change("Slots", old.slots(), now.slots())
				.change("Offered to students", old.offered() ? "Yes" : "No", now.offered() ? "Yes" : "No");
	}

	/** Saves a course that passed check(). A course with ID 0 is new. */
	public static void save(Course course) throws SQLException {
		Database.inTransaction((Connection con) -> {
			Course old = CourseData.lock(con, course.id());
			if (old == null) {
				CourseData.insert(con, course);
				ActivityLog.add(con, By.ADMIN, Activity.COURSES, "Added a course", course, new Lines()
						.add("Program", Names.programYear(course.program(), course.yearLevel())).add("Semester", course.semester())
						.add("Schedule", course.schedule()).add("Instructor", course.instructor()).add("Units", course.units())
						.add("Fee", Names.money(course.fee())).add("Slots", course.slots()));
			} else {
				CourseData.update(con, course);
				Lines changes = changes(old, CourseData.find(con, course.id()));
				if (!changes.isEmpty()) {
					ActivityLog.add(con, By.ADMIN, Activity.COURSES, "Changed a course", course, changes);
				}
				if (old.program().equals(course.program()) && !old.code().equals(course.code())) {
					PrerequisiteData.rename(con, course.program(), old.code(), course.code());
				}
			}
			PrerequisiteData.removeUnused(con);
			PrerequisiteService.checkOrder(con, course.program());
			if (old != null && !old.program().equals(course.program())) {
				PrerequisiteService.checkOrder(con, old.program());
			}
			return null;
		});
	}
}
