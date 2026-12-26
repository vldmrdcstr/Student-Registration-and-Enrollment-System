package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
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
import sers.model.Course;
import sers.model.Enrollment;
import sers.model.Filter;
import sers.model.Login;
import sers.model.Student;
import sers.model.Term;
import sers.util.Names;

/** Applying for the first time. */
public final class RegistrationService {

	private static final String ALREADY = " Please sign in with your Student ID instead. "
			+ "If you forgot your password, use \"Forgot Password\" on the login page.";

	private RegistrationService() {
	}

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
	public static Login register(Map<String, String> form, int payment) throws SQLException {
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

	public static String loginText(Login login) {
		return Emails.text(login);
	}
}
