package sers.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import sers.model.ClassList;
import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.GradeChange;
import sers.model.Login;
import sers.model.Student;
import sers.model.Teacher;
import sers.model.Term;

/** Teacher accounts, and that a teacher only ever sees and grades their own classes. */
class TeacherRulesTest extends RulesTestBase {

	private static final Term TERM = new Term("2024-2025", Term.FIRST);

	private static Teacher teacher(String username, String... courses) throws SQLException {
		TeacherService.add("Teacher " + username, username);
		int id = find(username).id();
		for (String code : courses) {
			TeacherService.changeCourses(id, Set.of(course(code, Term.FIRST).id()), Set.of());
		}
		return find(username);
	}

	private static Teacher find(String username) throws SQLException {
		return TeacherService.list().stream().filter(t -> t.username().equals(username)).findFirst().orElseThrow();
	}

	private static int in(Student student, String code) throws SQLException {
		return EnrollmentService.courses(newest(student).id()).stream().filter(c -> c.course().code().equals(code)).findFirst().orElseThrow().id();
	}

	private static String grade(Student student, String code) throws SQLException {
		int id = in(student, code);
		return EnrollmentService.courses(newest(student).id()).stream().filter(c -> c.id() == id).map(EnrolledCourse::grade).toList().get(0);
	}

	private static List<GradeChange> change(int id, String before, String after) {
		return List.of(new GradeChange(id, before, after));
	}

	private static List<String> codes(Teacher teacher) throws SQLException {
		return GradeBook.of(teacher).classes(TERM).stream().map(c -> c.course().code()).toList();
	}

	// ---- Accounts ----

	@Test
	void usernamesAreCheckedAndUnique() throws SQLException {
		refused("name", () -> TeacherService.add(" ", "msantos"));
		refused("real name", () -> TeacherService.add("to be announced", "msantos"));
		for (String bad : List.of("", "ab", "42-31877", "m santos", "-abc", "a".repeat(31))) {
			refused("has to start with a letter", () -> TeacherService.add("Maria Santos", bad));
		}
		assertEquals("msantos", TeacherService.add(" Maria Santos ", " MSantos ").username());
		assertEquals("Maria Santos", find("msantos").name());
		refused("already used", () -> TeacherService.add("Mario Santos", "MSANTOS"));
		sql("INSERT INTO admins VALUES ('principal', 'x') ON CONFLICT DO NOTHING");
		refused("already used", () -> TeacherService.add("Mario Santos", "Principal"));

		TeacherService.add("Jose Cruz", "jcruz");
		refused("already used", () -> TeacherService.change(find("jcruz").id(), "Jose Cruz", "msantos"));
		TeacherService.change(find("jcruz").id(), "Jose P. Cruz", "jcruz");
		assertEquals("Jose P. Cruz", find("jcruz").name());
	}

	@Test
	void teachersChooseTheirOwnPasswordFirst() throws SQLException {
		Login login = TeacherService.add("Maria Santos", "msantos");
		assertNull(LoginService.signInTeacher("msantos", "wrong-password".toCharArray()));
		assertNull(LoginService.signInTeacher("nobody", login.password().toCharArray()));
		Teacher first = LoginService.signInTeacher("MSantos", login.password().toCharArray());
		assertTrue(first.newPassword());
		refused("another password", () -> LoginService.chooseTeacherPassword(first.id(), login.password().toCharArray()));
		LoginService.chooseTeacherPassword(first.id(), "my-own-password".toCharArray());
		assertNull(LoginService.signInTeacher("msantos", login.password().toCharArray()), "the given password stops working");
		assertFalse(LoginService.signInTeacher("msantos", "my-own-password".toCharArray()).newPassword());

		Login again = TeacherService.resetPassword(first.id());
		assertNull(LoginService.signInTeacher("msantos", "my-own-password".toCharArray()));
		assertTrue(LoginService.signInTeacher("msantos", again.password().toCharArray()).newPassword());
	}

	@Test
	void aClosedAccountCannotDoAnything() throws SQLException {
		Student student = enrolled(YEAR1);
		Login login = TeacherService.add("Maria Santos", "msantos");
		Teacher teacher = find("msantos");
		TeacherService.changeCourses(teacher.id(), Set.of(course("BSIT101", Term.FIRST).id()), Set.of());
		GradeBook open = GradeBook.of(teacher); // still signed in while the account gets closed
		TeacherService.setActive(teacher.id(), false);
		refused("closed", () -> LoginService.signInTeacher("msantos", login.password().toCharArray()));
		assertNull(LoginService.signInTeacher("msantos", "wrong-password".toCharArray()), "a wrong password says nothing about the account");
		refused("closed", () -> open.classes(TERM));
		refused("closed", () -> open.save(change(in(student, "BSIT101"), null, "1.00")));
		refused("closed", () -> TeacherService.resetPassword(teacher.id()));
		refused("closed", () -> TeacherService.changeCourses(teacher.id(), Set.of(course("BSIT106", Term.FIRST).id()), Set.of()));
		assertEquals("Maria Santos", course("BSIT101", Term.FIRST).instructor(), "the course keeps its teacher");
		TeacherService.setActive(teacher.id(), true);
		assertNotNull(LoginService.signInTeacher("msantos", login.password().toCharArray()));
	}

	// ---- Whose class it is ----

	@Test
	void teachersOnlySeeAndGradeTheirOwnClasses() throws SQLException {
		Student a = enrolled(YEAR1), b = enrolled(YEAR1);
		Teacher maria = teacher("maria", "BSIT101"), jose = teacher("jose", "BSIT106", "PE101"), new1 = teacher("newbie");
		assertEquals(List.of("BSIT101"), codes(maria));
		assertEquals(List.of("BSIT106", "PE101"), codes(jose));
		assertEquals(List.of(), GradeBook.of(new1).terms());
		assertEquals(List.of(TERM), GradeBook.of(maria).terms());
		assertEquals(4, GradeBook.ADMIN.classes(TERM).size(), "the administrator still sees every class");

		int theirs = course("BSIT106", Term.FIRST).id();
		refused("not one of your classes", () -> GradeBook.of(maria).members(theirs, TERM));
		assertEquals(2, GradeBook.of(jose).members(theirs, TERM).size());

		GradeBook.of(maria).save(change(in(a, "BSIT101"), null, "1.50"));
		assertEquals("1.50", grade(a, "BSIT101"));
		List<GradeChange> mixed = List.of(new GradeChange(in(b, "BSIT101"), null, "1.00"), new GradeChange(in(b, "BSIT106"), null, "1.00"));
		refused("not one of your classes", () -> GradeBook.of(maria).save(mixed));
		assertNull(grade(b, "BSIT101"), "nothing is saved if one of them is not theirs");
		assertNull(grade(b, "BSIT106"));

		GradeBook.ADMIN.save(change(in(a, "BSIT101"), "1.50", "1.75"));
		assertEquals("1.75", grade(a, "BSIT101"), "the administrator can still correct any grade");
	}

	@Test
	void aFinishedClassStaysWithWhoeverGradedIt() throws SQLException {
		Student a = enrolled(YEAR1), b = enrolled(YEAR1);
		Teacher maria = teacher("maria", "BSIT101", "BSIT106"), jose = teacher("jose");
		for (Student s : List.of(a, b)) {
			GradeBook.of(maria).save(change(in(s, "BSIT101"), null, "2.00"));
		}
		GradeBook.of(maria).save(change(in(a, "BSIT106"), null, "2.00")); // only half of this class
		TeacherService.changeCourses(jose.id(), Set.of(course("BSIT101", Term.FIRST).id(), course("BSIT106", Term.FIRST).id()), Set.of());

		assertEquals(List.of("BSIT101"), codes(maria));
		assertEquals(List.of("BSIT106"), codes(jose));
		refused("not one of your classes", () -> GradeBook.of(jose).save(change(in(a, "BSIT101"), "2.00", "5.00")));
		refused("not one of your classes", () -> GradeBook.of(maria).save(change(in(b, "BSIT106"), null, "1.00")));
		GradeBook.of(maria).save(change(in(a, "BSIT101"), "2.00", "2.25"));
		GradeBook.of(jose).save(change(in(b, "BSIT106"), null, "3.00"));
		assertEquals(List.of("BSIT101", "BSIT106"), codes(maria), "both of them graded this one");
		assertEquals(List.of("BSIT106"), codes(jose));

		// Removing the grades makes the class unfinished, so it goes to the new teacher. All of it is saved, or nothing.
		GradeBook.of(maria).save(List.of(new GradeChange(in(a, "BSIT101"), "2.25", ""), new GradeChange(in(b, "BSIT101"), "2.00", "")));
		assertNull(grade(b, "BSIT101"));
		assertEquals(List.of("BSIT101", "BSIT106"), codes(jose));
	}

	@Test
	void classesGradedByTheAdministratorBelongToTheTeacherOfTheCourse() throws SQLException {
		Student a = enrolled(YEAR1);
		Teacher maria = teacher("maria", "BSIT101"), jose = teacher("jose");
		GradeBook.ADMIN.save(change(in(a, "BSIT101"), null, "2.00"));
		assertEquals(List.of("BSIT101"), codes(maria));
		TeacherService.changeCourses(jose.id(), Set.of(course("BSIT101", Term.FIRST).id()), Set.of());
		assertEquals(List.of(), codes(maria));
		assertEquals(List.of("BSIT101"), codes(jose));
		GradeBook.of(jose).save(change(in(a, "BSIT101"), "2.00", "1.00"));
		GradeBook.ADMIN.save(change(in(a, "BSIT101"), "1.00", "1.25"));
		TeacherService.changeCourses(maria.id(), Set.of(course("BSIT101", Term.FIRST).id()), Set.of());
		assertEquals(List.of("BSIT101"), codes(jose), "a correction by the administrator does not take the class away");
	}

	@Test
	void nobodyOverwritesAGradeTheyHaveNotSeen() throws SQLException {
		Student student = enrolled(YEAR1);
		Teacher maria = teacher("maria", "BSIT101");
		int id = in(student, "BSIT101");
		GradeBook.ADMIN.save(change(id, null, "1.00"));
		refused("somebody else just changed the grade of " + student.lastFirst(), () -> GradeBook.of(maria).save(change(id, null, "3.00")));
		assertEquals("1.00", grade(student, "BSIT101"));
	}

	@Test
	void teachersCannotGradeADropRequest() throws SQLException {
		Student student = enrolled(YEAR1);
		Teacher maria = teacher("maria", "BSIT101");
		int id = in(student, "BSIT101");
		EnrollmentService.requestDrop(id, "Too many units");
		refused("administrator has to decide", () -> GradeBook.of(maria).save(change(id, null, "3.00")));
		ClassList list = GradeBook.of(maria).classes(null).get(0);
		assertEquals(List.of(TERM, 1, 0, false), List.of(list.term(), list.students(), list.graded(), list.isGraded()));
		EnrollmentService.decideDrop(EnrollmentService.dropRequests().get(0), true);
		assertEquals(List.of(), codes(maria), "a class without students is not on the list");
	}

	// ---- Courses ----

	@Test
	void coursesShowTheNameOfTheAccount() throws SQLException {
		Course before = course("BSIT101", Term.FIRST);
		Teacher maria = teacher("maria", "BSIT101");
		assertEquals("Teacher maria", course("BSIT101", Term.FIRST).instructor());
		TeacherService.change(maria.id(), "Maria Reyes", "maria");
		Course now = course("BSIT101", Term.FIRST);
		assertEquals("Maria Reyes", now.instructor());
		assertEquals(1, find("maria").courses());

		CourseService.save(CourseService.check(with(now, now.time(), "Room 900", 40, true)));
		assertEquals(maria.id(), course("BSIT101", Term.FIRST).teacherID(), "changing the room keeps the teacher");
		TeacherService.changeCourses(maria.id(), Set.of(), Set.of(now.id()));
		assertNull(course("BSIT101", Term.FIRST).teacherID());
		assertEquals(before.instructor(), course("BSIT101", Term.FIRST).instructor(), "the typed name from before comes back");
	}

	@Test
	void coursesCanBeGivenInTheCourseForm() throws SQLException {
		Teacher maria = teacher("maria"), jose = teacher("jose");
		Course c = course("BSIT101", Term.FIRST);
		CourseService.save(CourseService.check(taughtBy(c, maria.name(), maria.id())));
		assertEquals("Teacher maria", course("BSIT101", Term.FIRST).instructor());
		CourseService.save(CourseService.check(taughtBy(c, Course.TO_BE_ANNOUNCED, null)));
		assertEquals(Course.TO_BE_ANNOUNCED, course("BSIT101", Term.FIRST).instructor());
		CourseService.save(CourseService.check(taughtBy(c, c.instructor(), null)));
		assertEquals(c.instructor(), course("BSIT101", Term.FIRST).instructor());
		TeacherService.setActive(jose.id(), false);
		refused("closed", () -> CourseService.check(taughtBy(c, jose.name(), jose.id())));

		Course fresh = new Course(0, c.program(), "NEW1", "New course", c.semester(), c.yearLevel(), maria.name(), 3, "Saturday",
				"08:00 AM - 10:00 AM", "Room 1", 750, 40, true, 0, maria.id());
		CourseService.save(CourseService.check(fresh));
		assertEquals(maria.id(), course("NEW1", Term.FIRST).teacherID());
		TeacherService.changeCourses(maria.id(), Set.of(), Set.of(course("NEW1", Term.FIRST).id()));
		assertEquals(Course.TO_BE_ANNOUNCED, course("NEW1", Term.FIRST).instructor(), "there was no typed name before");
		sql("DELETE FROM courses WHERE coursecode = 'NEW1'");
	}

	private static Course taughtBy(Course c, String name, Integer teacherID) {
		return new Course(c.id(), c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), name, c.units(), c.day(), c.time(), c.room(),
				c.fee(), c.slots(), c.offered(), c.taken(), teacherID);
	}

	@Test
	void movingCoursesWarnsFirst() throws SQLException {
		Teacher maria = teacher("maria", "BSIT101"), jose = teacher("jose", "BSIT106");
		Course a = course("BSIT101", Term.FIRST), b = course("BSIT106", Term.FIRST), c = course("BSIT107", Term.FIRST);
		assertEquals(List.of(), TeacherService.warnings(jose.id(), Set.of(c.id()), Set.of()));
		assertEquals(List.of("BSIT101 " + a.name() + " is with Teacher maria now"), TeacherService.warnings(jose.id(), Set.of(a.id()), Set.of()));

		CourseService.save(new Course(c.id(), c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), c.instructor(), c.units(), b.day(),
				b.time(), "Another room", c.fee(), c.slots(), true, 0, null));
		String clash = String.join("\n", TeacherService.warnings(jose.id(), Set.of(c.id()), Set.of()));
		assertTrue(clash.contains("BSIT106 and BSIT107 are at the same time"), clash);
		assertEquals(List.of(), TeacherService.warnings(jose.id(), Set.of(c.id()), Set.of(b.id())), "not if the other one is taken away");

		TeacherService.changeCourses(jose.id(), Set.of(a.id()), Set.of());
		TeacherService.changeCourses(maria.id(), Set.of(), Set.of(a.id())); // from an old screen: it is not hers any more
		assertEquals(jose.id(), course("BSIT101", Term.FIRST).teacherID());
		CourseService.save(new Course(c.id(), c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), c.instructor(), c.units(), c.day(),
				c.time(), c.room(), c.fee(), c.slots(), true, 0, null));
	}

	@Test
	void coursesWithATypedNameCanBeFound() throws SQLException {
		String name = course("BSIT101", Term.FIRST).instructor();
		int all = TeacherService.coursesNamed(" " + name.toUpperCase() + " ").size();
		assertTrue(all > 0);
		teacher("maria", "BSIT101");
		assertEquals(all - 1, TeacherService.coursesNamed(name).size(), "not the ones that already have an account");
		int id = course("BSIT102", Term.SECOND).id();
		assertTrue(TeacherService.courses().stream().anyMatch(c -> c.id() == id));
		sql("UPDATE courses SET enrollmentstatus = 'Closed' WHERE courseid = " + id);
		assertTrue(TeacherService.courses().stream().noneMatch(c -> c.id() == id), "closed, and nobody is in it");
		Student student = enrolled(YEAR1);
		sql("UPDATE applicant_courses SET courseid = " + id + " WHERE applicant_courseid = " + in(student, "BSIT106"));
		assertTrue(TeacherService.courses().stream().anyMatch(c -> c.id() == id), "closed, but it has a student to grade");
	}
}
