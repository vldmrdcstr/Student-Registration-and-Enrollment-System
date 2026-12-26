package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.EnrollmentData;
import sers.data.GradeData;
import sers.data.PrerequisiteData;
import sers.model.AcademicRecord;
import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.Enrollment;
import sers.model.Filter;
import sers.model.Grades;
import sers.model.Term;
import sers.model.TermGrades;

/** Entering grades, and what they mean for a student. */
public final class GradeService {

	private GradeService() {
	}

	/** Semesters that have enrolled students, newest first. */
	public static List<Term> terms() throws SQLException {
		return Database.read(GradeData::terms);
	}

	public static List<ClassList> classes(Term term) throws SQLException {
		return Database.read(con -> GradeData.classes(con, term));
	}

	public static List<ClassMember> members(int courseID, Term term) throws SQLException {
		return Database.read(con -> GradeData.members(con, courseID, term));
	}

	/** Saves all of these grades or none. The key is the class member's enrolledCourseID; an empty grade removes it. */
	public static void save(Map<Integer, String> grades) throws SQLException {
		Database.inTransaction(con -> {
			for (Map.Entry<Integer, String> entry : grades.entrySet()) {
				String grade = entry.getValue().isBlank() ? null : entry.getValue().trim();
				if (grade != null && !Grades.ALL.contains(grade)) {
					throw new RuleException(grade + " is not a grade. Please use " + String.join(", ", Grades.ALL) + ".");
				}
				if (GradeData.save(con, entry.getKey(), grade) == 0) {
					throw new RuleException("Nothing was saved, because a student in this class dropped it or asked to. "
							+ "Please check Drop Requests first.");
				}
			}
			return null;
		});
	}

	/** A student's courses and grades in every semester they were enrolled, newest first. */
	public static List<TermGrades> history(int applicantID) throws SQLException {
		return Database.read(con -> {
			List<TermGrades> history = new ArrayList<>();
			for (Enrollment enrollment : EnrollmentData.ofStudent(con, applicantID)) {
				if (enrollment.isEnrolled()) {
					history.add(new TermGrades(enrollment.term(), EnrollmentData.courses(con, enrollment.id())));
				}
			}
			return history;
		});
	}

	/** What the student had done before this enrollment. */
	static AcademicRecord record(Connection con, Enrollment enrollment) throws SQLException {
		return record(con, enrollment.applicantID(), enrollment.program(), enrollment.term(), enrollment.position());
	}

	/** What the student had done before a semester. "position" is where they are now, for students who are new here. */
	static AcademicRecord record(Connection con, int applicantID, String program, Term before, int position) throws SQLException {
		int entered = position;
		for (Enrollment enrollment : EnrollmentData.ofStudent(con, applicantID)) { // the oldest one is last
			if (enrollment.isEnrolled() && enrollment.term().compareTo(before) < 0) {
				entered = enrollment.position();
			}
		}
		return new AcademicRecord(CourseData.list(con, new Filter(program, null, null, null), false),
				GradeData.takenBefore(con, applicantID, before), PrerequisiteData.of(con, program), entered);
	}
}
