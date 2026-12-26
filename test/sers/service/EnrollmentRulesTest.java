package sers.service;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

import sers.model.Course;
import sers.model.CourseChoice;
import sers.model.DropRequest;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.Filter;
import sers.model.Login;
import sers.model.NextTerm;
import sers.model.Refund;
import sers.model.Student;
import sers.model.Term;
import sers.model.Waiting;
import sers.util.Checks;

/** The enrollment rules. */
class EnrollmentRulesTest extends RulesTestBase {

	// ---- Applying ----

	@Test
	void nobodyCanApplyOutsideTheEnrollmentDates() throws SQLException {
		String yesterday = Checks.text(LocalDate.now().minusDays(1)), tomorrow = Checks.text(LocalDate.now().plusDays(1));
		SettingsService.save("2024-2025", Term.FIRST, tomorrow, "", "", "25");
		refused("opens on", this::regular);
		SettingsService.save("2024-2025", Term.FIRST, "", yesterday, "", "25");
		refused("closed on", this::regular);
		SettingsService.save("2024-2025", Term.FIRST, yesterday, tomorrow, "", "25");
		regular();
	}

	@Test
	void settingsMustMakeSense() {
		refused("School year", () -> SettingsService.save("2026", Term.FIRST, "", "", "", "25"));
		refused("real date", () -> SettingsService.save("2026-2027", Term.FIRST, "02/30/2026", "", "", "25"));
		refused("before it opens", () -> SettingsService.save("2026-2027", Term.FIRST, "07/02/2026", "07/01/2026", "", "25"));
		refused("units", () -> SettingsService.save("2026-2027", Term.FIRST, "", "", "", "many"));
	}

	@Test
	void theSamePersonCannotApplyTwice() throws SQLException {
		Map<String, String> first = form("Regular", YEAR1);
		Login login = RegistrationService.register(first, 0);
		Map<String, String> sameEmail = form("Regular", YEAR1);
		sameEmail.put("email", first.get("email").toUpperCase());
		refused("email", () -> RegistrationService.register(sameEmail, 0));
		Map<String, String> samePerson = form("Regular", YEAR1);
		samePerson.put("lname", first.get("lname").toLowerCase());
		refused("birthday", () -> RegistrationService.register(samePerson, 0));

		EnrollmentService.reject(newest(StudentService.find(login.studentID())).id(), "Missing papers");
		RegistrationService.register(first, 0); // but a rejected person may try again
	}

	@Test
	void nothingIsSavedWhenNoCoursesAreOffered() throws SQLException {
		sql("UPDATE courses SET enrollmentstatus = 'Closed' WHERE yearlvl = '1st Year'");
		refused("No courses are offered", this::regular);
		assertEquals(0, EnrollmentService.list(Enrollment.PENDING, ALL).size());
	}

	@Test
	void initialPaymentHasLimits() throws SQLException {
		refused("minimum", () -> apply("Regular", YEAR1, 500));
		refused("total fees are only Php 4750", () -> apply("Regular", YEAR1, 4751));
		assertEquals(3750, PaymentService.balance(newest(apply("Regular", YEAR1, 1000)).id()).due());
	}

	@Test
	void personalDetailsAreChecked() {
		refused("at least 15", () -> StudentService.checkPerson(Checks.text(LocalDate.now().minusYears(5)), "a@example.com", "09123456789"));
		refused("phone", () -> StudentService.checkPerson("02/29/2004", "a@example.com", "call me"));
		refused("email", () -> StudentService.checkPerson("02/29/2004", "a", "09123456789"));
	}

	// ---- Seats ----

	@Test
	void aFullCourseTakesNobodyElse() throws SQLException {
		sql("UPDATE courses SET slots = 1 WHERE coursecode = 'BSIT101' AND semester = '1st Semester'");
		enrolled(YEAR1);
		Student second = regular();
		refused("BSIT101", () -> EnrollmentService.accept(newest(second).id()));
		assertEquals(Enrollment.PENDING, newest(second).status());

		Enrollment irregular = irregularReadyForCourses();
		refused("full", () -> EnrollmentService.addCourse(irregular.id(), course("BSIT101", Term.FIRST).id()));

		sql("UPDATE courses SET slots = 2 WHERE coursecode = 'BSIT101'");
		EnrollmentService.accept(newest(second).id());
	}

	@Test
	void aDecisionCanBeUndoneUntilSomethingDependsOnIt() throws SQLException {
		int id = newest(enrolled(YEAR1)).id();
		EnrollmentService.undoDecision(id);
		assertEquals(1, EnrollmentService.list(Enrollment.PENDING, ALL).size());
		refused("already waiting", () -> EnrollmentService.undoDecision(id));

		EnrollmentService.reject(id, "Missing papers");
		EnrollmentService.undoDecision(id);
		assertNull(EnrollmentService.list(Enrollment.PENDING, ALL).get(0).enrollment().note(), "the reason is gone too");

		EnrollmentService.accept(id);
		GradeService.save(Map.of(EnrollmentService.courses(id).get(0).id(), "2.00"));
		refused("no longer be undone", () -> EnrollmentService.undoDecision(id));
	}

	@Test
	void anIrregularStudentsAcceptanceCanBeUndoneUntilCoursesAreChosen() throws SQLException {
		int id = irregularReadyForCourses().id();
		EnrollmentService.undoDecision(id);
		EnrollmentService.accept(id);
		EnrollmentService.addCourse(id, course("BSIT101", Term.FIRST).id());
		refused("no longer be undone", () -> EnrollmentService.undoDecision(id));
		EnrollmentService.finishCourses(id);
		refused("no longer be undone", () -> EnrollmentService.undoDecision(id));
	}

	@Test
	void theHomePageCountsWhatIsWaiting() throws SQLException {
		regular();
		irregularReadyForCourses();
		EnrollmentService.reject(newest(apply("Regular", YEAR1, 1000)).id(), "");
		Student student = enrolled(YEAR1);
		List<EnrolledCourse> courses = EnrollmentService.courses(newest(student).id());
		assertEquals(new Waiting(1, 1, courses.size(), 0, 1), OverviewService.waiting());
		assertEquals(Map.of(IT, Map.of("1st Year", 1)), OverviewService.enrolled());

		EnrollmentService.requestDrop(courses.get(0).id(), "Moved");
		assertEquals(1, OverviewService.waiting().drops());
		EnrollmentService.decideDrop(EnrollmentService.dropRequests().get(0), true);
		for (EnrolledCourse course : courses.subList(1, courses.size())) {
			GradeService.save(Map.of(course.id(), "2.00"));
		}
		assertEquals(0, OverviewService.waiting().classes(), "a dropped course needs no grade");
	}

	@Test
	void classesAreAlmostFullWhenATenthOfTheSeatsIsLeft() throws SQLException {
		int id = newest(enrolled(YEAR1)).id();
		assertEquals(0, OverviewService.almostFull().size());
		int first = EnrollmentService.courses(id).get(0).course().id();
		sql("UPDATE courses SET slots = 1 WHERE courseid = " + first);
		assertEquals(List.of(first), OverviewService.almostFull().stream().map(Course::id).toList());
		openTerm("2024-2025", Term.SECOND);
		assertEquals(0, OverviewService.almostFull().size(), "only this semester's classes count");
	}

	@Test
	void twoAdministratorsCannotGiveAwayTheSameLastSeat() throws Exception {
		sql("UPDATE courses SET slots = 1 WHERE coursecode = 'PE101' AND semester = '1st Semester'");
		int a = newest(regular()).id(), b = newest(regular()).id();
		ExecutorService pool = Executors.newFixedThreadPool(2);
		List<Future<Boolean>> results = pool.invokeAll(List.<Callable<Boolean>>of(() -> accepted(a), () -> accepted(b)));
		pool.shutdown();
		assertNotEquals(results.get(0).get(), results.get(1).get(), "exactly one gets the seat");
		assertEquals(1, course("PE101", Term.FIRST).taken());
	}

	private static boolean accepted(int enrollmentID) throws SQLException {
		try {
			EnrollmentService.accept(enrollmentID);
			return true;
		} catch (RuleException e) {
			return false;
		}
	}

	@Test
	void lastYearsStudentsDoNotUseThisYearsSeats() throws SQLException {
		sql("UPDATE courses SET slots = 1 WHERE coursecode = 'BSIT101'");
		enrolled(YEAR1);
		openTerm("2025-2026", Term.FIRST);
		assertEquals(0, course("BSIT101", Term.FIRST).taken());
		enrolled(YEAR1);
		assertEquals(1, course("BSIT101", Term.FIRST).taken());
	}

	@Test
	void coursesClosedAfterApplyingAreLeftOut() throws SQLException {
		Student student = regular();
		int id = newest(student).id(), before = PaymentService.balance(id).due();
		sql("UPDATE courses SET enrollmentstatus = 'Closed' WHERE coursecode = 'PE101'");
		EnrollmentService.accept(id);
		assertEquals(before - 500, PaymentService.balance(id).due());
		refused("already decided", () -> EnrollmentService.accept(id));
	}

	// ---- Irregular students ----

	@Test
	void irregularCoursesFollowTheRules() throws SQLException {
		Enrollment e = irregularReadyForCourses();
		refused("at least one course", () -> EnrollmentService.finishCourses(e.id()));

		Course first = course("BSIT101", Term.FIRST);
		EnrollmentService.addCourse(e.id(), first.id());
		refused("already has", () -> EnrollmentService.addCourse(e.id(), first.id()));

		Course clash = EnrollmentService.choices(e).stream().map(CourseChoice::course)
				.filter(c -> c.id() != first.id() && c.timeSlot().overlaps(first.timeSlot())).findFirst().orElseThrow();
		refused("Schedule conflict", () -> EnrollmentService.addCourse(e.id(), clash.id()));
		refused("not offered to this student", () -> EnrollmentService.addCourse(e.id(), course("BSIT102", Term.SECOND).id()));

		SettingsService.save("2024-2025", Term.FIRST, "", "", "", "5");
		Course free = EnrollmentService.choices(e).stream().map(CourseChoice::course)
				.filter(c -> c.units() == 3 && c.id() != first.id() && !c.timeSlot().overlaps(first.timeSlot())).findFirst().orElseThrow();
		refused("6 units", () -> EnrollmentService.addCourse(e.id(), free.id()));

		EnrollmentService.removeCourse(e.id(), first.id());
		EnrollmentService.addCourse(e.id(), clash.id());
		EnrollmentService.finishCourses(e.id());
		refused("already enrolled", () -> EnrollmentService.removeCourse(e.id(), clash.id()));
	}

	// ---- Dropping ----

	@Test
	void droppingFollowsTheRules() throws SQLException {
		Student pending = regular();
		int pendingCourse = EnrollmentService.courses(newest(pending).id()).get(0).id();
		refused("after your enrollment is approved", () -> EnrollmentService.requestDrop(pendingCourse, "x"));

		int id = newest(enrolled(YEAR1)).id();
		List<EnrolledCourse> mine = EnrollmentService.courses(id);
		refused("reason", () -> EnrollmentService.requestDrop(mine.get(0).id(), " "));
		SettingsService.save("2024-2025", Term.FIRST, "", "", Checks.text(LocalDate.now().minusDays(1)), "25");
		refused("last day to drop", () -> EnrollmentService.requestDrop(mine.get(0).id(), "x"));
		openTerm("2024-2025", Term.SECOND);
		refused("is over", () -> EnrollmentService.requestDrop(mine.get(0).id(), "x"));
		openTerm("2024-2025", Term.FIRST);

		int due = PaymentService.balance(id).due();
		for (int i = 0; i < mine.size() - 1; i++) {
			EnrollmentService.requestDrop(mine.get(i).id(), "Too many units");
		}
		refused("only course left", () -> EnrollmentService.requestDrop(mine.get(mine.size() - 1).id(), "x"));
		DropRequest request = EnrollmentService.dropRequests().get(0);
		EnrollmentService.decideDrop(request, true);
		refused("already decided", () -> EnrollmentService.decideDrop(request, true));
		assertEquals(due - request.course().fee(), PaymentService.balance(id).due());
		assertEquals(0, course(request.course().code(), Term.FIRST).taken(), "the seat is free again");
	}

	// ---- Money ----

	@Test
	void paymentsCanBeSplitButNeverExceedTheBalance() throws SQLException {
		int waiting = newest(regular()).id();
		refused("after your enrollment is approved", () -> PaymentService.pay(waiting, 1000, "Test"));
		Student student = enrolled(YEAR1);
		int id = newest(student).id();
		refused("from 1 to 4750", () -> PaymentService.pay(id, 4751, "Test"));
		refused("from 1 to 4750", () -> PaymentService.pay(id, -5, "Test"));
		assertEquals(1750, PaymentService.pay(id, 3000, "Test"));
		assertEquals(0, PaymentService.pay(id, 1750, "Test"));
		refused("already fully paid", () -> PaymentService.pay(id, 1, "Test"));
		assertEquals(2, PaymentService.history(student.id()).size());
	}

	@Test
	void raisingAPriceDoesNotChangeOldBills() throws SQLException {
		int id = newest(enrolled(YEAR1)).id();
		sql("UPDATE courses SET fees = 9999");
		assertEquals(4750, PaymentService.balance(id).due());
	}

	@Test
	void overpaidAndRejectedStudentsAreListedForRefunds() throws SQLException {
		Student rejected = apply("Regular", YEAR1, 1000);
		EnrollmentService.reject(newest(rejected).id(), "");
		Student dropped = enrolled(YEAR1);
		payAll(dropped);
		EnrollmentService.requestDrop(EnrollmentService.courses(newest(dropped).id()).get(0).id(), "Moved");
		EnrollmentService.decideDrop(EnrollmentService.dropRequests().get(0), true);

		List<Refund> refunds = PaymentService.refunds();
		assertEquals(List.of(1000, 750), refunds.stream().map(Refund::amount).toList());
		PaymentService.refund(refunds.get(0));
		refused("has changed", () -> PaymentService.refund(refunds.get(0)));
		assertEquals(1, PaymentService.refunds().size());
	}

	// ---- Coming back next semester ----

	@Test
	void aStudentCanContinueToTheNextSemesterOnceTheyHavePaid() throws SQLException {
		Student student = enrolled(YEAR1);
		refused("already enrolled", () -> EnrollmentService.nextTerm(student.id()));
		openTerm("2024-2025", Term.SECOND);
		refused("still owe Php 4750", () -> EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 1104"));
		payAll(student);
		passAll(student);
		refused("block", () -> EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 4104"));

		Enrollment second = EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 1104");
		assertEquals(YEAR1, second.yearLevel());
		assertTrue(EnrollmentService.courses(second.id()).stream().allMatch(c -> c.course().semester().equals(Term.SECOND)));
		refused("still being processed", () -> EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 1104"));
		assertTrue(EnrollmentService.list(Enrollment.PENDING, ALL).get(0).returning());
		EnrollmentService.accept(second.id());
		assertEquals(2, EnrollmentService.ofStudent(student.id()).size(), "the first semester is kept");
		payAll(student);
		passAll(student);

		openTerm("2025-2026", Term.FIRST);
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals("2nd Year (Sophomore)", next.yearLevel());
		assertNull(next.whyIrregular());
	}

	@Test
	void skippingASemesterDoesNotMoveTheStudentUp() throws SQLException {
		Student student = enrolled(YEAR1);
		payAll(student);
		passAll(student);
		openTerm("2025-2026", Term.FIRST);
		assertEquals(YEAR1, EnrollmentService.nextTerm(student.id()).yearLevel());
	}

	@Test
	void afterTheLastSemesterThereIsNothingLeftToEnrollIn() throws SQLException {
		Student student = enrolled(YEAR4);
		payAll(student);
		passAll(student);
		openTerm("2024-2025", Term.SECOND);
		EnrollmentService.accept(EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 4104").id());
		payAll(student);
		passAll(student);
		openTerm("2025-2026", Term.FIRST);
		refused("graduation", () -> EnrollmentService.nextTerm(student.id()));
	}

	@Test
	void aRejectedStudentCanAskAgain() throws SQLException {
		Student student = apply("Regular", YEAR1, 1000);
		int id = newest(student).id();
		EnrollmentService.reject(id, "Missing papers");
		assertEquals("Missing papers", newest(student).note());
		Enrollment again = EnrollmentService.enrollAgain(student.id(), "Irregular", null);
		assertEquals(id, again.id());
		assertEquals(Enrollment.PENDING, again.status());
		assertNull(again.note());
		assertEquals(0, EnrollmentService.courses(id).size());
		assertEquals(1000, PaymentService.balance(id).paid(), "the first payment still counts");
	}

	// ---- Courses ----

	@Test
	void coursesAreCheckedBeforeSaving() throws SQLException {
		Course c = course("BSIT101", Term.FIRST);
		refused("Time must look like", () -> CourseService.check(with(c, "8 to 10", c.room(), 40, true)));
		refused("Slots", () -> CourseService.check(with(c, c.time(), c.room(), 0, true)));
		refused("already exists", () -> CourseService.check(new Course(0, c.program(), "bsit101", "Copy", c.semester(), c.yearLevel(),
				"Someone", 3, "Saturday", "08:00 AM - 10:00 AM", "999", 750, 40, true, 0)));
		assertEquals("01:00 PM - 02:30 PM", CourseService.check(with(c, "1:00pm-2:30pm", c.room(), 40, true)).time());

		enrolled(YEAR1);
		enrolled(YEAR1);
		refused("2 students", () -> CourseService.check(with(c, c.time(), c.room(), 1, true)));
		refused("cannot change", () -> CourseService.check(new Course(c.id(), c.program(), c.code(), c.name(), Term.SECOND, "2nd Year",
				c.instructor(), c.units(), c.day(), c.time(), c.room(), c.fee(), 40, true, 0)));
	}

	@Test
	void clashingSchedulesGiveAWarning() throws SQLException {
		enrolled(YEAR1);
		Course a = course("BSIT101", Term.FIRST), b = course("BSIT106", Term.FIRST);
		assertEquals(List.of(), CourseService.warnings(a), "saving without changing the schedule is quiet");
		Course moved = new Course(a.id(), a.program(), a.code(), a.name(), a.semester(), a.yearLevel(), b.instructor(), a.units(),
				b.day(), b.time(), b.room(), a.fee(), a.slots(), true, 0);
		String warnings = String.join("\n", CourseService.warnings(moved));
		for (String expected : List.of("Room " + b.room(), b.instructor() + " is teaching", "The same students", "1 student(s)")) {
			assertTrue(warnings.contains(expected), expected + " missing from:\n" + warnings);
		}
	}

	@Test
	void twoStudentsCannotShareAnEmailThroughEditProfile() throws SQLException {
		Student a = regular(), b = regular();
		refused("already uses", () -> StudentService.saveProfile(new Student(b.id(), b.studentID(), b.firstName(), "", b.lastName(),
				b.birthDate(), a.email(), b.phone(), b.program())));
		StudentService.saveProfile(new Student(b.id(), b.studentID(), "New", "", b.lastName(), b.birthDate(), b.email(), b.phone(), b.program()));
		assertEquals("New", StudentService.find(b.studentID()).firstName());
	}
}
