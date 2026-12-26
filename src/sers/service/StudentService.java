package sers.service;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import sers.data.Database;
import sers.data.StudentData;
import sers.model.Activity;
import sers.model.Student;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Checks;

/** Students' personal information. */
public final class StudentService {

	static final int MIN_AGE = 15;
	static final int MAX_AGE = 100;

	private StudentService() {
	}

	public static Student find(String studentID) throws SQLException {
		return Database.read(con -> StudentData.find(con, studentID));
	}

	/** Everything on one application, by column name. */
	public static Map<String, String> details(int enrollmentID) throws SQLException {
		return Database.read(con -> StudentData.details(con, enrollmentID));
	}

	/** What is wrong with a date of birth, or null if it is fine. */
	static String birthDateProblem(String birthDate) {
		int age = Checks.age(birthDate);
		if (age < 0) {
			return "This must be a real date, such as 02/28/2006.";
		}
		return age < MIN_AGE || age > MAX_AGE ? "Please check the date. Students must be at least " + MIN_AGE + " years old." : null;
	}

	static String emailProblem(String email) {
		return Checks.isEmail(email) ? null : "This is not a complete email address.";
	}

	static String phoneProblem(String phone) {
		return Checks.isPhone(phone) ? null : "This must be a phone number, such as 09123456789.";
	}

	/** What is wrong with a changed profile, by the column names of the applicants table. Empty if everything is fine. */
	public static Map<String, String> checkProfile(Student student) {
		Map<String, String> problems = new LinkedHashMap<>();
		check(problems, "fname", student.firstName(), true);
		check(problems, "mname", student.middleName(), false);
		check(problems, "lname", student.lastName(), true);
		check(problems, "dob", student.birthDate(), true);
		check(problems, "email", student.email(), true);
		check(problems, "phone", student.phone(), true);
		return problems;
	}

	/** Checks one field of a form: empty although it is needed, too long for the database, or not what the column holds. */
	static void check(Map<String, String> problems, String column, String typed, boolean needed) {
		if (typed == null || typed.isBlank()) {
			if (needed) {
				problems.put(column, "Please fill this in.");
			}
			return;
		}
		int longest = switch (column) {
		case "fname", "mname", "lname", "nationality", "relationship" -> 100;
		default -> 255;
		};
		String problem = typed.length() > longest ? "Please use at most " + longest + " characters." : switch (column) {
		case "dob" -> birthDateProblem(typed);
		case "email", "schemail" -> emailProblem(typed);
		case "phone", "parphone" -> phoneProblem(typed);
		case "schphone" -> Checks.isPhone(typed) ? null : "This must be a phone number, such as 043-123-4567.";
		default -> null;
		};
		if (problem != null) {
			problems.put(column, problem);
		}
	}

	public static void saveProfile(Student student) throws SQLException {
		for (String problem : checkProfile(student).values()) {
			throw new RuleException(problem);
		}
		Database.inTransaction(con -> {
			Student old = StudentData.find(con, student.studentID());
			if (!student.email().equalsIgnoreCase(old.email()) && StudentData.emailIsUsed(con, student.email(), student.id())) {
				throw new RuleException("Another student already uses this email address.");
			}
			StudentData.updateProfile(con, student, Checks.age(student.birthDate()));
			Lines changes = new Lines().change("First name", old.firstName(), student.firstName())
					.change("Middle name", old.middleName(), student.middleName()).change("Last name", old.lastName(), student.lastName())
					.change("Date of birth", old.birthDate(), student.birthDate()).change("Email", old.email(), student.email())
					.change("Phone", old.phone(), student.phone());
			if (!changes.isEmpty()) {
				ActivityLog.add(con, By.student(student), Activity.ACCOUNTS, "Changed their profile", student, changes);
			}
			return null;
		});
	}
}
