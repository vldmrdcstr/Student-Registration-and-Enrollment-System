package sers.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** What counts as passed, credited, failed or skipped, without a database. */
class AcademicRecordTest {

	private static final String FIRST = Term.FIRST, SECOND = Term.SECOND;
	private static final Course A = course("A", "1st Year", FIRST), B = course("B", "1st Year", SECOND), C = course("C", "2nd Year", FIRST);
	private static final Map<String, List<String>> NEEDS = Map.of("C", List.of("A", "B"));

	private static Course course(String code, String year, String semester) {
		return new Course(code.hashCode(), "P", code, "Name", semester, year, "Someone", 3, "Monday", "", "", 750, 40, true, 0, null);
	}

	private static EnrolledCourse took(Course course, String grade) {
		return new EnrolledCourse(1, course, 750, EnrolledCourse.ACTIVE, null, grade);
	}

	private static AcademicRecord record(int entered, EnrolledCourse... taken) {
		return new AcademicRecord(List.of(A, B, C), List.of(taken), NEEDS, entered);
	}

	@Test
	void gradesUpToThreePass() {
		for (String grade : Grades.ALL) {
			assertEquals(!grade.equals("5.00") && !grade.equals("INC"), Grades.isPassed(grade), grade);
		}
		assertFalse(Grades.isPassed(null));
	}

	@Test
	void theAverageIsWeightedByUnitsAndSkipsWhatHasNoNumber() {
		Course big = new Course(9, "P", "BIG", "Name", FIRST, "1st Year", "Someone", 6, "Monday", "", "", 750, 40, true, 0, null);
		EnrolledCourse dropped = new EnrolledCourse(1, A, 750, EnrolledCourse.DROPPED, "x", "5.00");
		assertEquals("1.67", Grades.average(List.of(took(A, "1.00"), took(big, "2.00"), took(B, "INC"), took(C, null), dropped)));
		assertEquals("-", Grades.average(List.of(took(A, null))));
	}

	@Test
	void aPrerequisiteMustBePassed() {
		assertNull(record(0, took(A, "3.00"), took(B, "1.00")).problem(C));
		assertEquals("needs B (failed)", record(0, took(A, "3.00"), took(B, "5.00")).problem(C));
		assertEquals("needs A (INC), B (not taken yet)", record(0, took(A, "INC")).problem(C));
		assertEquals("needs B (no grade yet)", record(0, took(A, "1.00"), took(B, null)).problem(C));
	}

	@Test
	void coursesFromBeforeAStudentCameHereAreCredited() {
		assertEquals(Standing.CREDITED, record(2).standing("A"));
		assertNull(record(2).problem(C));
		assertEquals("needs A (not taken yet), B (not taken yet)", record(1).problem(C), "only earlier years are credited");
		assertEquals(Standing.FAILED, record(2, took(A, "5.00")).standing("A"), "but a result from here counts more");
	}

	@Test
	void aCourseCountsWhereItIsStillOffered() {
		Course closed = new Course(7, "P", "B", "Name", FIRST, "1st Year", "Someone", 3, "Monday", "", "", 750, 40, false, 0, null);
		assertEquals(B, Course.firstOffered(List.of(closed, B)).get("B"));
		assertEquals(B, Course.firstOffered(List.of(B, closed)).get("B"));
		assertEquals(closed, Course.firstOffered(List.of(closed)).get("B"));
		assertEquals(List.of(), new AcademicRecord(List.of(closed, B), List.of(), Map.of(), 0).skippedBefore(1));
	}

	@Test
	void aPassIsKeptAndOtherwiseTheLastTryCounts() {
		assertEquals(Standing.PASSED, record(0, took(A, "5.00"), took(A, "2.00")).standing("A"));
		assertEquals(Standing.PASSED, record(0, took(A, "2.00"), took(A, "5.00")).standing("A"));
		assertEquals(Standing.INCOMPLETE, record(0, took(A, "5.00"), took(A, "INC")).standing("A"));
	}

	@Test
	void passedAndOpenCoursesCannotBeTakenAgain() {
		assertEquals("already passed (1.50)", record(0, took(A, "1.50")).problem(A));
		assertEquals("already taken, INC", record(0, took(A, "INC")).problem(A));
		assertNull(record(0, took(A, "5.00")).problem(A));
		assertNull(record(0, new EnrolledCourse(1, A, 750, EnrolledCourse.DROPPED, "x", null)).problem(A));
	}

	@Test
	void knowsWhatIsLeft() {
		AcademicRecord record = record(0, took(A, "5.00"));
		assertEquals(List.of("A", "B", "C"), record.unfinished());
		assertEquals(List.of("A"), record.toRetake());
		assertEquals(List.of("B"), record.skippedBefore(2));
		assertFalse(record.finishedYear("1st Year"));
		assertTrue(record(0, took(A, "1.00"), took(B, "1.00")).finishedYear("1st Year"));
		assertFalse(record(2).finishedYear("1st Year"), "nothing of that year was taken here");
	}
}
