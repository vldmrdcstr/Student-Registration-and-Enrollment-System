package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.mail.MessagingException;
import sers.data.CourseData;
import sers.data.Database;
import sers.data.EnrollmentData;
import sers.data.PaymentData;
import sers.data.SettingsData;
import sers.data.StudentData;
import sers.model.AcademicRecord;
import sers.model.Activity;
import sers.model.Course;
import sers.model.Enrollment;
import sers.model.Filter;
import sers.model.Login;
import sers.model.Student;
import sers.model.Term;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Checks;
import sers.util.Names;

/** Applying for the first time. */
public final class RegistrationService {

	private static final String ALREADY = " Please sign in with your Student ID instead. "
			+ "If you forgot your password, use \"Forgot password?\" on the sign-in window.";

	private RegistrationService() {
	}

	// ---- Checking what was typed. Each answer says what is wrong, by column name, and is empty if everything is fine. ----

	public static Map<String, String> checkPerson(Map<String, String> form) {
		Map<String, String> problems = new LinkedHashMap<>();
		for (String column : List.of("fname", "mname", "lname", "dob", "gender", "nationality", "email", "phone", "permadd", "curradd")) {
			StudentService.check(problems, column, form.get(column), !column.equals("mname"));
		}
		return problems;
	}

	/** At least one parent or guardian is needed. */
	public static Map<String, String> checkFamilyAndSchool(Map<String, String> form) {
		Map<String, String> problems = new LinkedHashMap<>();
		if (Checks.anyBlank(form.get("father")) && Checks.anyBlank(form.get("mother")) && Checks.anyBlank(form.get("guardian"))) {
			problems.put("father", "Please give at least one parent or guardian.");
		}
		for (String column : List.of("father", "mother", "guardian", "relationship")) {
			StudentService.check(problems, column, form.get(column), column.equals("relationship") && !Checks.anyBlank(form.get("guardian")));
		}
		for (String column : List.of("parphone", "prevschool", "strand_prog", "schadd", "schemail", "schphone")) {
			StudentService.check(problems, column, form.get(column), true);
		}
		return problems;
	}

	public static Map<String, String> checkProgram(Map<String, String> form) {
		Map<String, String> problems = new LinkedHashMap<>();
		for (String column : List.of("program", "yearlvl", "type")) {
			StudentService.check(problems, column, form.get(column), true);
		}
		if (problems.isEmpty() && form.get("type").equals(Enrollment.REGULAR)
				&& !Names.blocks(form.get("program"), form.get("yearlvl")).contains(form.get("block"))) {
			problems.put("block", "Please choose a block.");
		}
		return problems;
	}

	// ---- Applying ----

	/** Refuses someone who already has an application that was not rejected. */
	public static void checkIsNew(String firstName, String lastName, String birthDate, String email) throws SQLException {
		Database.read(con -> {
			if (StudentData.personExists(con, firstName, lastName, birthDate)) {
				throw new RuleException("Someone with this name and birthday has already applied." + ALREADY);
			}
			if (StudentData.emailIsUsed(con, email, 0)) {
				throw new RuleException("This email address was already used to apply." + ALREADY);
			}
			return null;
		});
	}

	/** What a new regular student will take. Refuses if nothing is offered, or if they had to take something else first. */
	public static List<Course> regularCourses(String program, String yearLevel, Term term) throws SQLException {
		return Database.read(con -> regularCourses(con, program, yearLevel, term));
	}

	private static List<Course> regularCourses(Connection con, String program, String yearLevel, Term term) throws SQLException {
		List<Course> courses = CourseData.list(con, new Filter(program, Names.shortYear(yearLevel), term.semester(), null), true);
		if (courses.isEmpty()) {
			throw noCourses(program, yearLevel, term);
		}
		AcademicRecord nothingYet = GradeService.record(con, 0, program, term, Names.position(yearLevel, term.semester()));
		String problem = EnrollmentService.blockProblem(con, nothingYet, program, yearLevel, term);
		if (problem != null) {
			throw new RuleException(problem + " Please choose Irregular. The registrar will choose your courses with you.");
		}
		return courses;
	}

	static RuleException noCourses(String program, String yearLevel, Term term) {
		return new RuleException("No courses are offered yet for " + Names.programYear(program, yearLevel) + " in the " + term
				+ ". Please contact the registrar.");
	}

	/** Saves the application, the courses and the initial payment together. The form uses the applicants column names. */
	public static Login register(Map<String, String> typed, int payment) throws SQLException {
		for (Map<String, String> problems : List.of(checkPerson(typed), checkFamilyAndSchool(typed), checkProgram(typed))) {
			for (String problem : problems.values()) {
				throw new RuleException(problem);
			}
		}
		Map<String, String> form = new HashMap<>(typed);
		for (String optional : List.of("father", "mother", "guardian", "relationship")) {
			if (Checks.anyBlank(form.get(optional))) {
				form.put(optional, "N/A");
			}
		}
		checkIsNew(form.get("fname"), form.get("lname"), form.get("dob"), form.get("email"));
		String password = Passwords.randomPassword();
		String hash = Passwords.hash(password.toCharArray());
		String studentID = Database.inTransaction(con -> {
			Term term = SettingsService.openTerm(SettingsData.load(con)); // it may have closed since the form was opened
			Student student = StudentData.insert(con, form, hash);
			int enrollmentID = EnrollmentData.insert(con, student.id(), term, form.get("yearlvl"), form.get("type"), form.get("block"));
			if (form.get("type").equals(Enrollment.REGULAR)) {
				for (Course course : regularCourses(con, student.program(), form.get("yearlvl"), term)) {
					EnrollmentData.addCourse(con, enrollmentID, course.id());
				}
			}
			if (payment > 0) {
				PaymentService.checkInitialPayment(payment, form.get("type"),
						PaymentData.balance(con, enrollmentID, PaymentService.MISCELLANEOUS).charges());
				PaymentData.add(con, enrollmentID, payment, "Initial payment");
			}
			ActivityLog.add(con, By.student(student), Activity.ENROLLMENT, "Applied", student,
					ActivityLog.lines(EnrollmentData.find(con, enrollmentID)).add("Initial payment", payment > 0 ? Names.money(payment) : "None"));
			return student.studentID();
		});
		return new Login(studentID, password);
	}

	/** Returns false if the email could not be sent, so the login must be shown on screen instead. */
	public static boolean emailLogin(Map<String, String> form, Login login) {
		if (!Mailer.isConfigured()) {
			return false;
		}
		try {
			Emails.login(form.get("email"), Names.firstLast(form.get("fname"), form.get("mname"), form.get("lname")), login);
			return true;
		} catch (MessagingException e) {
			System.err.println("Email not sent: " + e.getMessage());
			return false;
		}
	}
}
