package sers.service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import sers.model.Balance;
import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.Course;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Grades;
import sers.util.ExcelFile;
import sers.util.Names;

/** What goes into the Excel files: only saved data, and nothing the person cannot see in the app. */
public final class Reports {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);

	private Reports() {
	}

	/** "December 26, 2026" */
	public static String today() {
		return DATE.format(LocalDate.now());
	}

	/** Everybody in one class, with their grades. Refuses a teacher whose class it is not. */
	public static ExcelFile classList(GradeBook book, ClassList group) throws SQLException {
		List<ClassMember> members = book.members(group.course().id(), group.term());
		Course course = group.course();
		ExcelFile file = new ExcelFile("Class list", course.code() + " " + course.name())
				.line(Names.shortProgram(course.program()) + ", " + course.yearLevel() + ", " + group.term())
				.line("Instructor: " + book.instructor(group))
				.line("Schedule: " + course.day() + ", " + course.time() + ", " + course.room())
				.line(Names.count(members.size(), "student", "students") + " on " + today())
				.number("No.", 6).column("Student ID", 12).column("Name", 30).column("Year level", 12).column("Block", 13)
				.column("Email", 32).number("Grade", 9).column("Result", 15);
		int number = 0;
		for (ClassMember m : members) {
			file.row(++number, m.student().studentID(), m.student().lastFirst(), Names.shortYear(m.yearLevel()), block(m.block()),
					m.student().email(), grade(m.grade()), m.result());
		}
		return file;
	}

	/** These enrollments, in this order. The text says which ones they are, for example "1st Year". */
	public static ExcelFile enrolled(List<EnrollmentRow> rows, String which) {
		int students = (int) rows.stream().map(r -> r.student().id()).distinct().count();
		ExcelFile file = new ExcelFile("Enrolled students", "Enrolled students").line(which)
				.line(Names.count(students, "student", "students")
						+ (rows.size() > students ? " in " + rows.size() + " enrollments, one for each semester," : "") + " on " + today())
				.column("Student ID", 12).column("Last name", 18).column("First name", 20).column("Middle name", 16).column("Program", 24)
				.column("Year level", 12).column("Semester", 14).column("School year", 13).column("Type", 11).column("Block", 13)
				.column("Email", 32).column("Phone", 16)
				.number("To pay (Php)", 14).number("Paid (Php)", 13).number("Still to pay (Php)", 19).number("To give back (Php)", 20);
		for (EnrollmentRow r : rows) {
			Enrollment e = r.enrollment();
			Balance b = r.balance();
			file.row(r.student().studentID(), r.student().lastName(), r.student().firstName(), r.student().middleName(),
					Names.shortProgram(e.program()), Names.shortYear(e.yearLevel()), e.term().semester(), e.term().schoolYear(), e.type(),
					block(e.block()), r.student().email(), r.student().phone(), b.charges(), b.paid(), b.due(), b.refund());
		}
		return file;
	}

	/** Irregular students have no block. */
	private static String block(String block) {
		return "N/A".equals(block) ? null : block;
	}

	/** A number, so Excel can sort and count it. INC stays text. */
	private static Object grade(String grade) {
		return grade == null || grade.equals(Grades.INCOMPLETE) ? grade : new BigDecimal(grade);
	}
}
