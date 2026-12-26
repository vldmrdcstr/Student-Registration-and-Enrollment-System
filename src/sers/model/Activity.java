package sers.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One thing somebody did. "who" and "account" are the person who did it, "about" and "code" what they did it to: a
 * student and their ID, or a course and its code. The names are kept as they were that day. "details" has one
 * "Label: value" on each line.
 */
public record Activity(long id, LocalDateTime time, String role, String who, String account, String kind, String action,
		String about, String code, String details) {

	public static final String ADMINISTRATOR = "Administrator", TEACHER = "Teacher", STUDENT = "Student";
	public static final List<String> ROLES = List.of(ADMINISTRATOR, TEACHER, STUDENT);

	public static final String GRADES = "Grades", ENROLLMENT = "Enrollment", PAYMENTS = "Payments", COURSES = "Courses",
			ACCOUNTS = "Accounts", SETTINGS = "Settings";
	public static final List<String> KINDS = List.of(GRADES, ENROLLMENT, PAYMENTS, COURSES, ACCOUNTS, SETTINGS);

	/** The most important detail, for a list. */
	public String firstDetail() {
		return details.lines().findFirst().orElse("");
	}
}
