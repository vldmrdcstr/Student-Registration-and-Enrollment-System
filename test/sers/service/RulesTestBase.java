package sers.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.function.Executable;

import sers.data.Database;
import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.Filter;
import sers.model.GradeChange;
import sers.model.Student;
import sers.model.Term;
import sers.util.AppConfig;

/**
 * What the rule tests share. They run against a real database. These tests DELETE all students, so they only run when the
 * database name in the settings ends in "_test". See "Running the tests" in the README.
 */
abstract class RulesTestBase {

	static final String IT = "Bachelor of Science in Information Technology";
	static final String YEAR1 = "1st Year (Freshman)", YEAR4 = "4th Year (Senior)";
	static final Filter ALL = new Filter(null, null, null, null);
	private int people;

	@BeforeEach
	void emptyDatabase() throws SQLException {
		assumeTrue(AppConfig.get("db.url", "").endsWith("_test"), "not a test database");
		sql("TRUNCATE prerequisites, payments, applicant_courses, enrollments, applicants");
		sql("UPDATE courses SET teacherid = NULL");
		sql("DELETE FROM teachers");
		sql("DELETE FROM admins WHERE username = 'principal'");
		sql("UPDATE courses SET slots = 40, enrollmentstatus = 'Offered', fees = units * 250");
		openTerm("2024-2025", Term.FIRST);
		sql("TRUNCATE activity");
	}

	static void sql(String text) throws SQLException {
		Database.inTransaction(con -> {
			try (Statement statement = con.createStatement()) {
				return statement.execute(text);
			}
		});
	}

	static void openTerm(String schoolYear, String semester) throws SQLException {
		SettingsService.save(schoolYear, semester, "", "", "", "25");
	}

	static void refused(String reason, Executable action) {
		RuleException e = assertThrows(RuleException.class, action);
		assertTrue(e.getMessage().contains(reason), "expected \"" + reason + "\" but got \"" + e.getMessage() + "\"");
	}

	Map<String, String> form(String type, String yearLevel) {
		people++;
		Map<String, String> form = new HashMap<>(Map.of("fname", "Test", "lname", "Person" + people, "dob", "02/29/2004",
				"email", "person" + people + "@example.com", "phone", "09123456789", "program", IT, "yearlvl", yearLevel,
				"type", type, "block", type.equals("Regular") ? "BSIT " + yearLevel.charAt(0) + "104" : "N/A"));
		form.putAll(Map.of("mname", "", "gender", "Female", "nationality", "Filipino", "permadd", "1 Main St", "curradd", "1 Main St",
				"mother", "Maria Person", "parphone", "09123456780"));
		form.putAll(Map.of("prevschool", "Test High", "strand_prog", "STEM", "schadd", "Lipa", "schemail", "school@example.com",
				"schphone", "043-123-4567"));
		return form;
	}

	Student apply(String type, String yearLevel, int payment) throws SQLException {
		return StudentService.find(RegistrationService.register(form(type, yearLevel), payment).username());
	}

	Student regular() throws SQLException {
		return apply("Regular", YEAR1, 0);
	}

	static Enrollment newest(Student student) throws SQLException {
		return EnrollmentService.ofStudent(student.id()).get(0);
	}

	Student enrolled(String yearLevel) throws SQLException {
		Student student = apply("Regular", yearLevel, 0);
		EnrollmentService.accept(newest(student).id());
		return student;
	}

	Enrollment irregularReadyForCourses() throws SQLException {
		Student student = apply("Irregular", YEAR1, 0);
		EnrollmentService.accept(newest(student).id());
		return newest(student);
	}

	static Course course(String code, String semester) throws SQLException {
		return CourseService.list(new Filter(IT, null, semester, null)).stream().filter(c -> c.code().equals(code)).findFirst().orElseThrow();
	}

	static void payAll(Student student) throws SQLException {
		int id = newest(student).id();
		PaymentService.pay(id, PaymentService.balance(id).due(), "Test");
	}

	/** Saves grades as the administrator. The key is the enrolled course's ID. */
	static void save(Map<Integer, String> grades) throws SQLException {
		List<GradeChange> changes = new ArrayList<>();
		for (Map.Entry<Integer, String> grade : grades.entrySet()) {
			changes.add(new GradeChange(grade.getKey(), Database.read(con -> {
				try (Statement statement = con.createStatement();
						ResultSet rs = statement.executeQuery("SELECT grade FROM applicant_courses WHERE applicant_courseid = " + grade.getKey())) {
					return rs.next() ? rs.getString(1) : null;
				}
			}), grade.getValue()));
		}
		GradeBook.ADMIN.save(changes);
	}

	/** A passing grade in every course, so the student can enroll again. */
	static void passAll(Student student) throws SQLException {
		for (EnrolledCourse course : EnrollmentService.courses(newest(student).id())) {
			save(Map.of(course.id(), "2.00"));
		}
	}

	static Course with(Course c, String time, String room, int slots, boolean offered) {
		return new Course(c.id(), c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), c.instructor(), c.units(), c.day(),
				time, room, c.fee(), slots, offered, c.taken(), c.teacherID());
	}
}
