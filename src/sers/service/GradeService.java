package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.EnrollmentData;
import sers.data.GradeData;
import sers.data.PrerequisiteData;
import sers.model.AcademicRecord;
import sers.model.Enrollment;
import sers.model.Filter;
import sers.model.Term;
import sers.model.TermGrades;

/** What grades mean for a student. Entering them is in GradeBook. */
public final class GradeService {

	private GradeService() {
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
