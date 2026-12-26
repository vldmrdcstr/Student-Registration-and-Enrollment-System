package sers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import sers.model.ClassList;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.GradeChange;
import sers.model.Student;
import sers.model.Teacher;
import sers.model.Term;
import sers.model.TermGrades;
import sers.util.ExcelFileTest;

/** What is in the Excel files and on a grade slip, and that nobody gets somebody else's class. */
class ReportRulesTest extends RulesTestBase {

	private static final Term TERM = new Term("2024-2025", Term.FIRST);

	private static ClassList group(String code) throws SQLException {
		return GradeBook.ADMIN.classes(TERM).stream().filter(c -> c.course().code().equals(code)).findFirst().orElseThrow();
	}

	private static int in(Student student, String code) throws SQLException {
		return EnrollmentService.courses(newest(student).id()).stream().filter(c -> c.course().code().equals(code)).findFirst().orElseThrow().id();
	}

	private static Teacher teacher(String name, String username, String code) throws SQLException {
		TeacherService.add(name, username);
		Teacher teacher = TeacherService.list().stream().filter(t -> t.username().equals(username)).findFirst().orElseThrow();
		TeacherService.changeCourses(teacher.id(), Set.of(course(code, Term.FIRST).id()), Set.of());
		return teacher;
	}

	private static List<String> classList(GradeBook book, String code) throws Exception {
		return ExcelFileTest.rows(Reports.classList(book, group(code)));
	}

	@Test
	void aClassListHasEverybodyWithTheirGrades() throws Exception {
		Student ana = enrolled(YEAR1), ben = enrolled(YEAR1), eva = enrolled(YEAR1), leo = enrolled(YEAR1);
		save(Map.of(in(ana, "BSIT101"), "1.25", in(ben, "BSIT101"), "5.00", in(eva, "BSIT101"), "INC"));
		EnrollmentService.requestDrop(in(leo, "BSIT101"), "Too many units");
		List<String> rows = classList(GradeBook.ADMIN, "BSIT101");
		assertTrue(rows.get(0).startsWith("BSIT101 "), rows.get(0));
		assertEquals("Information Technology, 1st Year, 1st Semester, 2024-2025", rows.get(1));
		assertEquals("4 students on " + Reports.today(), rows.get(4));
		assertEquals("No.|Student ID|Name|Year level|Block|Email|Grade|Result", rows.get(5));
		assertEquals("1|" + ana.studentID() + "|" + ana.lastFirst() + "|1st Year|BSIT 1104|" + ana.email() + "|1.25|Passed", rows.get(6));
		assertTrue(rows.get(7).endsWith("|5.00|Failed") && rows.get(8).endsWith("|INC|Incomplete"), rows.toString());
		assertTrue(rows.get(9).endsWith("|" + leo.email() + "|Asked to drop"), rows.get(9));
		assertEquals(10, rows.size());

		Map<String, String> cells = ExcelFileTest.cells(Reports.classList(GradeBook.ADMIN, group("BSIT101")));
		assertEquals("#1.25", cells.get("G8"), "a grade is a number, so Excel can sort it");
		assertEquals("INC", cells.get("G10"));
	}

	@Test
	void aDroppedStudentIsNotOnTheClassList() throws Exception {
		Student ana = enrolled(YEAR1), ben = enrolled(YEAR1);
		EnrollmentService.requestDrop(in(ana, "BSIT101"), "Too many units");
		EnrollmentService.decideDrop(EnrollmentService.dropRequests().get(0), true);
		List<String> rows = classList(GradeBook.ADMIN, "BSIT101");
		assertTrue(rows.stream().noneMatch(r -> r.contains(ana.studentID())) && rows.stream().anyMatch(r -> r.contains(ben.studentID())));
	}

	@Test
	void teachersOnlyGetTheirOwnClasses() throws Exception {
		Student ana = enrolled(YEAR1);
		Teacher maria = teacher("Maria Santos", "msantos", "BSIT101"), jose = teacher("Jose Cruz", "jcruz", "BSIT106");
		assertTrue(classList(GradeBook.of(maria), "BSIT101").stream().anyMatch(r -> r.contains(ana.studentID())));
		refused("not one of your classes", () -> Reports.classList(GradeBook.of(jose), group("BSIT101")));
		TeacherService.setActive(maria.id(), false);
		refused("closed", () -> Reports.classList(GradeBook.of(maria), group("BSIT101")));
	}

	@Test
	void theInstructorIsWhoeverGaveTheGrades() throws Exception {
		Student ana = enrolled(YEAR1), ben = enrolled(YEAR1);
		Teacher maria = teacher("Maria Santos", "msantos", "BSIT101");
		assertEquals("Instructor: Maria Santos", classList(GradeBook.ADMIN, "BSIT101").get(2));
		GradeBook.of(maria).save(List.of(new GradeChange(in(ana, "BSIT101"), null, "1.00")));
		TeacherService.add("Jose Cruz", "jcruz");
		int jose = TeacherService.list().stream().filter(t -> t.username().equals("jcruz")).findFirst().orElseThrow().id(), id = course("BSIT101", Term.FIRST).id();
		TeacherService.changeCourses(jose, Set.of(id), Set.of());
		assertEquals("Instructor: Jose Cruz", classList(GradeBook.ADMIN, "BSIT101").get(2), "the class is not finished, so it went to the new teacher");

		TeacherService.changeCourses(maria.id(), Set.of(id), Set.of());
		GradeBook.of(maria).save(List.of(new GradeChange(in(ben, "BSIT101"), null, "2.00")));
		TeacherService.changeCourses(jose, Set.of(id), Set.of());
		assertEquals("Instructor: Maria Santos", classList(GradeBook.ADMIN, "BSIT101").get(2), "a finished class stays with who gave the grades");
	}

	@Test
	void theEnrolledStudentsHaveWhatTheyOwe() throws Exception {
		Student ana = enrolled(YEAR1), ben = irregular();
		PaymentService.pay(newest(ana).id(), 500, "Test");
		List<EnrollmentRow> list = EnrollmentService.list(Enrollment.ENROLLED, ALL);
		List<String> rows = ExcelFileTest.rows(Reports.enrolled(list, "All programs"));
		assertEquals("All programs", rows.get(1));
		assertEquals(people(list) + " on " + Reports.today(), rows.get(2));
		int fees = PaymentService.balance(newest(ana).id()).charges();
		String row = rows.stream().filter(r -> r.startsWith(ana.studentID())).findFirst().orElseThrow();
		assertEquals(ana.studentID() + "|" + ana.lastName() + "|Test|Information Technology|1st Year|1st Semester|2024-2025|Regular|BSIT 1104|"
				+ ana.email() + "|09123456789|" + fees + "|500|" + (fees - 500) + "|0", row);
		assertTrue(rows.stream().noneMatch(r -> r.contains("N/A")), "irregular students have no block");
		assertFalse(rows.stream().anyMatch(r -> r.startsWith(ben.studentID())), "still waiting for courses, so not enrolled");
		assertFalse(String.join(" ", rows).contains("02/29/2004"), "birthdays are not in the file");
	}

	private static String people(List<EnrollmentRow> list) {
		return list.size() == 1 ? "1 student" : list.size() + " students";
	}

	private Student irregular() throws SQLException {
		Student student = apply("Irregular", YEAR1, 0);
		EnrollmentService.accept(newest(student).id());
		return student;
	}

	@Test
	void aStudentInTwoSemestersIsCountedOnce() throws Exception {
		Student ana = enrolled(YEAR1);
		payAll(ana);
		passAll(ana);
		openTerm("2024-2025", Term.SECOND);
		EnrollmentService.accept(EnrollmentService.enrollAgain(ana.id(), "Regular", "BSIT 1104").id());
		List<String> rows = ExcelFileTest.rows(Reports.enrolled(EnrollmentService.list(Enrollment.ENROLLED, ALL), "All programs"));
		assertEquals("1 student in 2 enrollments, one for each semester, on " + Reports.today(), rows.get(2));
		assertEquals(6, rows.size());

		List<TermGrades> history = GradeService.history(ana.id());
		assertEquals(List.of(Term.SECOND, Term.FIRST), history.stream().map(t -> t.term().semester()).toList());
		assertFalse(history.get(0).hasGrades() || history.get(0).isComplete(), "nothing to print for the new semester yet");
		assertTrue(history.get(1).hasGrades() && history.get(1).isComplete());
	}
}
