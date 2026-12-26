package sers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import sers.model.Activity;
import sers.model.Course;
import sers.model.DropRequest;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.GradeChange;
import sers.model.Refund;
import sers.model.Student;
import sers.model.Teacher;
import sers.model.Term;

/** The activity log: every change leaves one entry that says who did it, and nothing else does. */
class ActivityRulesTest extends RulesTestBase {

	private static List<Activity> all() throws SQLException {
		return ActivityLog.list(null, null, null);
	}

	private static List<String> actions() throws SQLException {
		return all().stream().map(Activity::action).toList();
	}

	/** The newest entry, after checking who did what to whom. */
	private static Activity newest(String role, String account, String action, String code) throws SQLException {
		Activity newest = all().get(0);
		assertEquals(List.of(role, account, action, code), List.of(newest.role(), newest.account(), newest.action(), newest.code()));
		return newest;
	}

	private static Activity byAdmin(String action, String code) throws SQLException {
		return newest(Activity.ADMINISTRATOR, "admin", action, code);
	}

	private static Activity byStudent(String action, Student student) throws SQLException {
		return newest(Activity.STUDENT, student.studentID(), action, student.studentID());
	}

	private static void has(Activity entry, String... lines) {
		for (String line : lines) {
			assertTrue(entry.details().lines().toList().contains(line), "no line \"" + line + "\" in: " + entry.details());
		}
	}

	private static EnrolledCourse taken(Student student, int number) throws SQLException {
		return EnrollmentService.courses(newest(student).id()).get(number);
	}

	private static Teacher teacher(String username) throws SQLException {
		return TeacherService.list().stream().filter(t -> t.username().equals(username)).findFirst().orElseThrow();
	}

	@Test
	void gradesSayWhatTheyWereBefore() throws SQLException {
		Student student = enrolled(YEAR1);
		EnrolledCourse taken = taken(student, 0);
		String course = "Course: " + taken.course().code() + " " + taken.course().name();
		save(Map.of(taken.id(), "2.00"));
		has(byAdmin("Gave a grade", student.studentID()), "Grade: none \u2192 2.00", course, "Semester: 1st Semester, 2024-2025");

		TeacherService.add("Maria Santos", "msantos");
		TeacherService.changeCourses(teacher("msantos").id(), Set.of(taken.course().id()), Set.of());
		GradeBook.of(teacher("msantos")).save(List.of(new GradeChange(taken.id(), "2.00", "1.75")));
		Activity change = newest(Activity.TEACHER, "msantos", "Changed a grade", student.studentID());
		has(change, "Grade: 2.00 \u2192 1.75", course);
		assertEquals("Maria Santos", change.who());
		assertEquals(student.lastFirst(), change.about());

		save(Map.of(taken.id(), ""));
		has(byAdmin("Removed a grade", student.studentID()), "Grade: 1.75 \u2192 none");
		int before = all().size();
		GradeBook.ADMIN.save(List.of(new GradeChange(taken.id(), null, " ")));
		assertEquals(before, all().size(), "nothing changed");
	}

	@Test
	void refusedChangesLeaveNoEntry() throws SQLException {
		Student student = enrolled(YEAR1);
		EnrolledCourse first = taken(student, 0), second = taken(student, 1);
		TeacherService.add("Jose Cruz", "jcruz");
		int before = all().size();
		refused("already decided", () -> EnrollmentService.accept(newest(student).id()));
		refused("not one of your classes", () -> GradeBook.of(teacher("jcruz")).save(List.of(new GradeChange(first.id(), null, "1.00"))));
		refused("is not a grade", () -> GradeBook.ADMIN.save(List.of(new GradeChange(first.id(), null, "1.00"), new GradeChange(second.id(), null, "7"))));
		refused("already used", () -> TeacherService.add("Other", "jcruz"));
		refused("from 1 to", () -> PaymentService.pay(newest(student).id(), 1_000_000, "Cash"));
		assertEquals(before, all().size());
	}

	@Test
	void applicationsAndDecisions() throws SQLException {
		Student student = apply("Regular", YEAR1, 1500);
		int id = newest(student).id();
		has(byStudent("Applied", student), "Semester: 1st Semester, 2024-2025", "Program: BS in Information Technology - 1st Year",
				"Type: Regular, block BSIT 1104", "Initial payment: Php 1,500");
		EnrollmentService.accept(id);
		byAdmin("Accepted an application", student.studentID());
		EnrollmentService.undoDecision(id);
		byAdmin("Took back an acceptance", student.studentID());
		EnrollmentService.reject(id, "Missing papers:\nbirth certificate");
		has(byAdmin("Rejected an application", student.studentID()), "Reason: Missing papers: birth certificate");
		EnrollmentService.enrollAgain(student.id(), Enrollment.REGULAR, "BSIT 1105");
		has(byStudent("Asked to enroll again", student), "Type: Regular, block BSIT 1105");
		assertEquals(5, all().size());
	}

	@Test
	void anIrregularStudentsCoursesAreRecordedOnce() throws SQLException {
		Enrollment enrollment = irregularReadyForCourses();
		Course course = course("BSIT101", Term.FIRST);
		int before = all().size();
		EnrollmentService.addCourse(enrollment.id(), course.id());
		assertEquals(before, all().size());
		EnrollmentService.finishCourses(enrollment.id());
		assertEquals(before + 1, all().size());
		has(all().get(0), "Courses: BSIT101", "Units: " + course.units());
	}

	@Test
	void dropRequests() throws SQLException {
		Student student = enrolled(YEAR1);
		EnrolledCourse taken = taken(student, 0);
		String course = "Course: " + taken.course().code() + " " + taken.course().name();
		for (boolean approve : new boolean[] { false, true }) {
			EnrollmentService.requestDrop(taken.id(), "Too many classes");
			has(byStudent("Asked to drop a course", student), course, "Reason: Too many classes");
			DropRequest request = EnrollmentService.dropRequests().get(0);
			EnrollmentService.decideDrop(request, approve);
			has(byAdmin(approve ? "Approved a drop request" : "Refused a drop request", student.studentID()), course,
					"Student's reason: Too many classes");
		}
	}

	@Test
	void paymentsAndRefunds() throws SQLException {
		Student student = enrolled(YEAR1);
		int id = newest(student).id(), owed = PaymentService.balance(id).due();
		PaymentService.pay(id, owed - 500, "GCash");
		has(byStudent("Paid fees", student), "Method: GCash", "Still to pay: Php 500");
		PaymentService.pay(id, 500, "Cash");
		EnrollmentService.requestDrop(taken(student, 0).id(), "Moving");
		EnrollmentService.decideDrop(EnrollmentService.dropRequests().get(0), true);
		Refund refund = PaymentService.refunds().get(0);
		PaymentService.refund(refund);
		has(byAdmin("Recorded a refund", student.studentID()), "Amount: " + sers.util.Names.money(refund.amount()), "Why: Overpaid");
	}

	@Test
	void coursesOnlySayWhatChanged() throws SQLException {
		Course course = course("BSIT101", Term.FIRST);
		CourseService.save(course);
		assertEquals(List.of(), actions());
		CourseService.save(with(course, "01:00 PM - 03:00 PM", "Room 999", 35, true));
		assertEquals("Time: " + course.time() + " \u2192 01:00 PM - 03:00 PM\nRoom: " + course.room() + " \u2192 Room 999\nSlots: 40 \u2192 35",
				byAdmin("Changed a course", "BSIT101").details());
		CourseService.save(course);

		Course later = CourseService.list(new sers.model.Filter(IT, "2nd Year", Term.FIRST, null)).stream().filter(Course::offered).findFirst().orElseThrow();
		PrerequisiteService.save(later, List.of("BSIT101"));
		has(byAdmin("Changed the prerequisites", later.code()), "Needs: none \u2192 BSIT101");
		int before = all().size();
		PrerequisiteService.save(later, List.of("BSIT101"));
		assertEquals(before, all().size());
	}

	@Test
	void teacherAccountsWithoutTheirPasswords() throws SQLException {
		String first = TeacherService.add("Maria Santos", "msantos").password();
		byAdmin("Added a teacher", "msantos");
		int id = teacher("msantos").id();
		TeacherService.change(id, "Maria L. Santos", "msantos");
		assertEquals("Name: Maria Santos \u2192 Maria L. Santos", byAdmin("Changed a teacher's name", "msantos").details());
		String second = TeacherService.resetPassword(id).password();
		byAdmin("Gave a teacher a new password", "msantos");
		LoginService.chooseTeacherPassword(id, "my-own-secret-1".toCharArray());
		newest(Activity.TEACHER, "msantos", "Chose their own password", "msantos");

		Course course = course("BSIT101", Term.FIRST);
		TeacherService.changeCourses(id, Set.of(course.id()), Set.of());
		has(byAdmin("Changed a teacher's courses", "msantos"), "Given: BSIT101 for 1st Year IT");
		TeacherService.add("Jose Cruz", "jcruz");
		TeacherService.changeCourses(teacher("jcruz").id(), Set.of(course.id()), Set.of());
		has(byAdmin("Changed a teacher's courses", "jcruz"), "Given: BSIT101 for 1st Year IT, from Maria L. Santos");
		TeacherService.changeCourses(teacher("jcruz").id(), Set.of(), Set.of(course.id()));
		has(byAdmin("Changed a teacher's courses", "jcruz"), "Taken away: BSIT101 for 1st Year IT");

		TeacherService.setActive(id, false);
		byAdmin("Closed a teacher's account", "msantos");
		int before = all().size();
		TeacherService.setActive(id, false);
		TeacherService.changeCourses(teacher("jcruz").id(), Set.of(), Set.of());
		assertEquals(before, all().size(), "nothing changed");
		for (String secret : List.of(first, second, "my-own-secret-1")) {
			assertFalse(all().toString().contains(secret));
		}
	}

	@Test
	void profilesAndPasswordsOfStudents() throws SQLException {
		Student s = regular();
		StudentService.saveProfile(s);
		byStudent("Applied", s);
		StudentService.saveProfile(new Student(s.id(), s.studentID(), s.firstName(), s.middleName(), s.lastName(), s.birthDate(),
				"new@example.com", s.phone(), s.program()));
		assertEquals("Email: " + s.email() + " \u2192 new@example.com", byStudent("Changed their profile", s).details());
		LoginService.changePassword(s.studentID(), "another-secret-2".toCharArray());
		assertEquals("", byStudent("Reset their password by email", s).details());
		int before = all().size();
		LoginService.signIn(s.studentID(), "another-secret-2".toCharArray());
		assertEquals(before, all().size(), "signing in changes nothing");
	}

	@Test
	void settings() throws SQLException {
		SettingsService.save("2024-2025", Term.SECOND, "01/05/2025", "", "", "25");
		assertEquals("Semester: 1st Semester, 2024-2025 \u2192 2nd Semester, 2024-2025\nEnrollment opens: none \u2192 January 5, 2025",
				byAdmin("Changed the enrollment settings", "").details());
		SettingsService.save("2024-2025", Term.SECOND, "01/05/2025", "", "", "25");
		assertEquals(1, all().size());
	}

	@Test
	void nobodyCanRewriteTheLog() throws SQLException {
		regular();
		for (String text : List.of("UPDATE activity SET who = 'Somebody else'", "DELETE FROM activity")) {
			SQLException e = assertThrows(SQLException.class, () -> sql(text));
			assertTrue(e.getMessage().contains("cannot be changed or deleted"), e.getMessage());
		}
		assertEquals(List.of("Applied"), actions());
	}

	@Test
	void filters() throws SQLException {
		Student student = enrolled(YEAR1);
		save(Map.of(taken(student, 0).id(), "1.00"));
		sql("INSERT INTO activity (happened, role, who, account, kind, action, about, code, details) VALUES "
				+ "(CURRENT_DATE - 1, 'Administrator', 'Administrator', 'admin', 'Grades', 'Old', '', '', '')");
		assertEquals(List.of("Old", "Gave a grade"), ActivityLog.list(Activity.GRADES, null, null).stream().map(Activity::action).toList());
		assertEquals(List.of("Applied"), ActivityLog.list(null, Activity.STUDENT, null).stream().map(Activity::action).toList());
		assertEquals(3, ActivityLog.list(null, null, LocalDate.now()).size());
		assertEquals(4, ActivityLog.list(null, null, LocalDate.now().minusDays(1)).size());
		assertEquals(List.of(), ActivityLog.list(Activity.PAYMENTS, null, null));
	}
}
