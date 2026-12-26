package sers.service;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.NextTerm;
import sers.model.Student;
import sers.model.Term;

/** Grades, prerequisites, and what they mean for the next semester. */
class GradeRulesTest extends RulesTestBase {

	private static final Term FIRST = new Term("2024-2025", Term.FIRST);

	@AfterEach
	void undoRenames() throws SQLException {
		sql("UPDATE courses SET coursecode = 'BSIT101' WHERE coursecode = 'NEW101'");
		sql("DELETE FROM courses WHERE coursename = 'Second copy'");
	}

	private static List<EnrolledCourse> courses(Student student) throws SQLException {
		return EnrollmentService.courses(newest(student).id());
	}

	private static void grade(Student student, String code, String grade) throws SQLException {
		for (EnrolledCourse c : courses(student)) {
			if (c.course().code().equals(code)) {
				GradeService.save(Map.of(c.id(), grade));
			}
		}
	}

	/** Gives every course of the newest semester this grade. */
	private static void gradeAll(Student student, String grade) throws SQLException {
		Map<Integer, String> grades = new HashMap<>();
		for (EnrolledCourse c : courses(student)) {
			grades.put(c.id(), grade);
		}
		GradeService.save(grades);
	}

	private static List<String> codes(Student student) throws SQLException {
		return courses(student).stream().map(c -> c.course().code()).toList();
	}

	private static String problem(Enrollment enrollment, String code) throws SQLException {
		return EnrollmentService.choices(enrollment).stream().filter(c -> c.course().code().equals(code)).findFirst().orElseThrow().problem();
	}

	/** A 1st year student who finished the 1st semester with this grade in BSIT101 and 2.00 in the rest. */
	private Student finishedFirstSemester(String gradeOf101) throws SQLException {
		Student student = enrolled(YEAR1);
		payAll(student);
		gradeAll(student, "2.00");
		grade(student, "BSIT101", gradeOf101);
		openTerm("2024-2025", Term.SECOND);
		return student;
	}

	// ---- Entering grades ----

	@Test
	void aClassListShowsWhoStillNeedsAGrade() throws SQLException {
		assertEquals(List.of(), GradeService.terms());
		Student a = enrolled(YEAR1), b = enrolled(YEAR1);
		regular(); // not approved, so not in any class
		assertEquals(List.of(FIRST), GradeService.terms());
		grade(a, "BSIT101", "1.25");
		ClassList list = GradeService.classes(FIRST).stream().filter(c -> c.course().code().equals("BSIT101")).findFirst().orElseThrow();
		assertEquals(2, list.students());
		assertEquals(1, list.graded());
		List<ClassMember> members = GradeService.members(list.course().id(), FIRST);
		assertEquals(List.of(a.studentID(), b.studentID()), members.stream().map(m -> m.student().studentID()).toList());
		assertEquals("1.25", members.get(0).grade());
		assertNull(members.get(1).grade());
	}

	@Test
	void onlyRealGradesAreSavedAndAllOrNothing() throws SQLException {
		Student student = enrolled(YEAR1);
		int first = courses(student).get(0).id(), second = courses(student).get(1).id();
		Map<Integer, String> grades = new LinkedHashMap<>();
		grades.put(first, "1.00");
		grades.put(second, "4.10");
		refused("4.10 is not a grade", () -> GradeService.save(grades));
		assertNull(courses(student).get(0).grade(), "nothing is saved if one grade is wrong");
		GradeService.save(Map.of(first, "INC"));
		assertEquals("Incomplete", courses(student).get(0).result());
		GradeService.save(Map.of(first, ""));
		assertNull(courses(student).get(0).grade(), "an empty grade removes it");

		int waiting = courses(regular()).get(0).id();
		refused("Nothing was saved", () -> GradeService.save(Map.of(waiting, "1.00")));
	}

	@Test
	void droppingAndGradingExcludeEachOther() throws SQLException {
		Student student = enrolled(YEAR1);
		int first = courses(student).get(0).id(), second = courses(student).get(1).id();
		GradeService.save(Map.of(first, "5.00"));
		refused("already has a grade", () -> EnrollmentService.requestDrop(first, "I failed"));
		EnrollmentService.requestDrop(second, "Too many units");
		refused("Drop Requests", () -> GradeService.save(Map.of(second, "1.00")));
	}

	// ---- Prerequisites ----

	@Test
	void aPrerequisiteMustComeEarlierInTheProgram() throws SQLException {
		Course year1 = course("BSIT101", Term.FIRST), year2 = course("BSIT108", Term.FIRST);
		assertEquals(List.of(), PrerequisiteService.candidates(year1));
		List<String> before = PrerequisiteService.candidates(year2).stream().map(Course::code).toList();
		assertTrue(before.contains("BSIT101") && !before.contains("BSIT109") && !before.contains("BSIT112"), before.toString());
		refused("earlier semester", () -> PrerequisiteService.save(year1, List.of("BSIT108")));
		assertEquals(Map.of(), PrerequisiteService.all());
		assertEquals(List.of("BSIT101", "BSIT106", "BSIT107", "PE101"),
				PrerequisiteService.candidates(course("BSIT102", Term.SECOND)).stream().map(Course::code).toList());
		PrerequisiteService.save(year2, List.of("BSIT101", "BSIT102"));
		assertEquals(List.of("BSIT101", "BSIT102"), PrerequisiteService.all().get(IT).get("BSIT108"));
	}

	@Test
	void prerequisitesFollowARenamedCourse() throws SQLException {
		PrerequisiteService.save(course("BSIT108", Term.FIRST), List.of("BSIT101"));
		Course c = course("BSIT101", Term.FIRST);
		CourseService.save(new Course(0, c.program(), c.code(), "Second copy", Term.SECOND, c.yearLevel(), c.instructor(), c.units(),
				c.day(), c.time(), c.room(), c.fee(), c.slots(), true, 0));
		rename(c);
		assertEquals(List.of("BSIT101"), PrerequisiteService.all().get(IT).get("BSIT108"), "the 2nd semester still offers the old code");
		rename(course("BSIT101", Term.SECOND));
		assertEquals(List.of("NEW101"), PrerequisiteService.all().get(IT).get("BSIT108"));
	}

	private static void rename(Course c) throws SQLException {
		CourseService.save(CourseService.check(new Course(c.id(), c.program(), "NEW101", c.name(), c.semester(), c.yearLevel(),
				c.instructor(), c.units(), c.day(), c.time(), c.room(), c.fee(), c.slots(), c.offered(), c.taken())));
	}

	@Test
	void newStudentsInAHigherYearAreNotAskedForEarlierCourses() throws SQLException {
		PrerequisiteService.save(course("BSIT108", Term.FIRST), List.of("BSIT101"));
		Student student = enrolled("2nd Year (Sophomore)");
		assertTrue(codes(student).contains("BSIT108"));
	}

	@Test
	void irregularStudentsSeeWhyTheyCannotTakeACourse() throws SQLException {
		PrerequisiteService.save(course("BSIT108", Term.FIRST), List.of("BSIT101"));
		Enrollment enrollment = irregularReadyForCourses();
		assertEquals("needs BSIT101 (not taken yet)", problem(enrollment, "BSIT108"));
		assertNull(problem(enrollment, "BSIT101"));
		refused("needs BSIT101 (not taken yet)", () -> EnrollmentService.addCourse(enrollment.id(), course("BSIT108", Term.FIRST).id()));
	}

	@Test
	void freshmenWhoStartInTheSecondSemesterCatchUpLater() throws SQLException {
		openTerm("2024-2025", Term.SECOND);
		Student student = enrolled(YEAR1);
		assertEquals(List.of("BSIT102", "BSIT103", "BSIT104", "BSIT105"), codes(student));
		payAll(student);
		gradeAll(student, "1.00");
		openTerm("2025-2026", Term.FIRST);
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals("2nd Year (Sophomore)", next.yearLevel());
		assertTrue(next.whyIrregular().contains("BSIT101 (not taken yet)"), next.whyIrregular());

		openTerm("2024-2025", Term.SECOND);
		Student rejected = regular();
		EnrollmentService.reject(newest(rejected).id(), "");
		PrerequisiteService.save(course("BSIT102", Term.SECOND), List.of("BSIT101"));
		refused("BSIT102 yet: needs BSIT101 (not taken yet). Please choose Irregular", this::regular);
		assertEquals(Enrollment.IRREGULAR, EnrollmentService.nextTerm(rejected.id()).type());
		irregularReadyForCourses();
	}

	// ---- The next semester ----

	/** Enrolls as Irregular in the open semester, takes these courses, pays and gets this grade in all of them. */
	private static void study(Student student, String grade, String... codes) throws SQLException {
		if (!newest(student).status().equals(Enrollment.COURSE_PENDING)) {
			EnrollmentService.accept(EnrollmentService.enrollAgain(student.id(), "Irregular", null).id());
		}
		Enrollment enrollment = newest(student);
		for (String code : codes) {
			EnrollmentService.addCourse(enrollment.id(), course(code, enrollment.term().semester()).id());
		}
		EnrollmentService.finishCourses(enrollment.id());
		payAll(student);
		gradeAll(student, grade);
	}

	@Test
	void theNextSemesterWaitsForTheGrades() throws SQLException {
		Student student = enrolled(YEAR1);
		payAll(student);
		openTerm("2024-2025", Term.SECOND);
		refused("not complete yet", () -> EnrollmentService.nextTerm(student.id()));
		gradeAll(student, "INC");
		EnrollmentService.nextTerm(student.id()); // INC is a result too
	}

	@Test
	void eachSemesterHasItsOwnCourses() throws SQLException {
		Student student = finishedFirstSemester("1.00");
		List<String> first = codes(student);
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals(YEAR1, next.yearLevel());
		assertNull(next.whyIrregular());
		EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 1104");
		assertEquals(4, codes(student).size());
		assertTrue(codes(student).stream().noneMatch(first::contains));
	}

	@Test
	void whoeverTookAWholeYearAtOnceMovesUp() throws SQLException {
		Student student = enrolled(YEAR1); // as in the old course list, where both semesters had every course
		sql("INSERT INTO applicant_courses (enrollmentid, courseid, fee) SELECT " + newest(student).id() + ", courseid, fees FROM courses "
				+ "WHERE program = '" + IT + "' AND yearlvl = '1st Year' AND semester = '2nd Semester'");
		payAll(student);
		gradeAll(student, "2.00");
		openTerm("2024-2025", Term.SECOND);
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals("2nd Year (Sophomore)", next.yearLevel());
		assertTrue(next.whyIrregular().contains("BSIT108 (not taken yet)"), "the 1st semester of 2nd year is still open");

		openTerm("2025-2026", Term.FIRST); // but after a semester off, they join a regular block
		next = EnrollmentService.nextTerm(student.id());
		assertEquals("2nd Year (Sophomore)", next.yearLevel());
		assertNull(next.whyIrregular());
	}

	@Test
	void aFailedCourseMakesTheStudentIrregular() throws SQLException {
		PrerequisiteService.save(course("BSIT102", Term.SECOND), List.of("BSIT101"));
		Student student = finishedFirstSemester("5.00");
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals(YEAR1, next.yearLevel());
		assertEquals(Enrollment.IRREGULAR, next.type());
		assertTrue(next.whyIrregular().contains("BSIT101 (failed)"), next.whyIrregular());
		refused("BSIT101 (failed)", () -> EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 1104"));
		refused("needs BSIT101 (failed)", () -> study(student, "2.50", "BSIT102"));
		study(student, "2.50", "BSIT103", "BSIT104", "BSIT105");

		openTerm("2025-2026", Term.FIRST);
		next = EnrollmentService.nextTerm(student.id());
		assertEquals("2nd Year (Sophomore)", next.yearLevel());
		assertTrue(next.whyIrregular().contains("BSIT101 (failed), BSIT102 (not taken yet)"), next.whyIrregular());
		study(student, "2.50", "BSIT101", "BSIT111");
		assertEquals("already passed (2.00)", problem(newest(student), "BSIT106"));
		assertEquals(3, GradeService.history(student.id()).size());
	}

	@Test
	void whoeverCaughtUpCanBeRegularAgain() throws SQLException {
		Student student = finishedFirstSemester("2.00");
		grade(student, "PE101", "5.00");
		study(student, "2.50", "BSIT102", "BSIT103", "BSIT104", "BSIT105");
		openTerm("2025-2026", Term.FIRST);
		assertTrue(EnrollmentService.nextTerm(student.id()).whyIrregular().contains("pass PE101 (failed)."));
		study(student, "2.50", "PE101", "BSIT108", "BSIT111");
		openTerm("2025-2026", Term.SECOND);
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals("2nd Year (Sophomore)", next.yearLevel());
		assertNull(next.whyIrregular());
	}

	@Test
	void anIncompleteCourseOnlyBlocksWhatNeedsIt() throws SQLException {
		Student student = finishedFirstSemester("INC");
		assertNull(EnrollmentService.nextTerm(student.id()).whyIrregular());
		PrerequisiteService.save(course("BSIT102", Term.SECOND), List.of("BSIT101"));
		String why = EnrollmentService.nextTerm(student.id()).whyIrregular();
		assertTrue(why.contains("BSIT102") && why.contains("BSIT101 (INC)"), why);
	}

	@Test
	void aGradeChangedAfterApplyingIsNoticedOnApproval() throws SQLException {
		PrerequisiteService.save(course("BSIT102", Term.SECOND), List.of("BSIT101"));
		Student student = finishedFirstSemester("3.00");
		EnrolledCourse taken = courses(student).stream().filter(c -> c.course().code().equals("BSIT101")).findFirst().orElseThrow();
		Enrollment second = EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 1104");
		GradeService.save(Map.of(taken.id(), "5.00"));
		refused("BSIT102 now: needs BSIT101 (failed)", () -> EnrollmentService.accept(second.id()));
	}

	@Test
	void nobodyEnrollsInASemesterWithNothingToTake() throws SQLException {
		Student student = enrolled(YEAR4);
		payAll(student);
		gradeAll(student, "1.50");
		grade(student, "BSIT116", "5.00");
		openTerm("2024-2025", Term.SECOND);
		study(student, "1.50", "BSIT117", "BSIT119");
		openTerm("2025-2026", Term.SECOND);
		refused("You still need BSIT116 (failed)", () -> EnrollmentService.nextTerm(student.id()));
		openTerm("2025-2026", Term.FIRST);
		assertEquals(YEAR4, EnrollmentService.nextTerm(student.id()).yearLevel());
	}

	@Test
	void seniorsStayUntilEverythingIsPassed() throws SQLException {
		Student student = enrolled(YEAR4);
		payAll(student);
		gradeAll(student, "1.50");
		openTerm("2024-2025", Term.SECOND);
		EnrollmentService.accept(EnrollmentService.enrollAgain(student.id(), "Regular", "BSIT 4104").id());
		payAll(student);
		gradeAll(student, "1.50");
		grade(student, "BSIT117", "5.00");
		openTerm("2025-2026", Term.SECOND);
		NextTerm next = EnrollmentService.nextTerm(student.id());
		assertEquals(YEAR4, next.yearLevel());
		assertEquals(Enrollment.IRREGULAR, next.type());
		grade(student, "BSIT117", "INC");
		refused("still have to complete BSIT117 (INC)", () -> EnrollmentService.nextTerm(student.id()));
		grade(student, "BSIT117", "3.00");
		refused("finished all your courses", () -> EnrollmentService.nextTerm(student.id()));
	}
}
