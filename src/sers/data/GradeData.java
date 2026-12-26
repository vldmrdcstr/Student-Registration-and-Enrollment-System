package sers.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.EnrolledCourse;
import sers.model.Term;

/** SQL for grades, which are kept in applicant_courses. */
public final class GradeData {

	private static final String CLASS = "FROM applicant_courses ac JOIN enrollments e ON e.enrollmentid = ac.enrollmentid "
			+ "JOIN courses c ON c.courseid = ac.courseid JOIN applicants a ON a.applicantid = e.applicantid "
			+ "WHERE e.status = 'Enrolled' AND ac.coursestatus <> 'Dropped' ";

	private GradeData() {
	}

	/** Semesters with enrolled students, newest first. */
	public static List<Term> terms(Connection con) throws SQLException {
		return Database.list(con, "SELECT DISTINCT schoolyear, semester FROM enrollments WHERE status = 'Enrolled' "
				+ "ORDER BY schoolyear DESC, semester DESC", rs -> new Term(rs.getString(1), rs.getString(2)));
	}

	public static List<ClassList> classes(Connection con, Term term) throws SQLException {
		return Database.list(con, "SELECT x.students, x.graded, " + CourseData.COLUMNS + " FROM (SELECT ac.courseid, "
				+ "COUNT(*) AS students, COUNT(ac.grade) AS graded " + CLASS + "AND e.schoolyear = ? AND e.semester = ? "
				+ "GROUP BY ac.courseid) x JOIN courses c ON c.courseid = x.courseid ORDER BY c.program, c.yearlvl, c.coursecode",
				rs -> new ClassList(CourseData.read(rs), rs.getInt("students"), rs.getInt("graded")),
				term.schoolYear(), term.semester());
	}

	public static List<ClassMember> members(Connection con, int courseID, Term term) throws SQLException {
		return Database.list(con, "SELECT ac.applicant_courseid, ac.coursestatus, ac.grade, " + StudentData.COLUMNS + " " + CLASS
				+ "AND ac.courseid = ? AND e.schoolyear = ? AND e.semester = ? ORDER BY LOWER(a.lname), LOWER(a.fname)",
				rs -> new ClassMember(rs.getInt("applicant_courseid"), StudentData.read(rs), rs.getString("coursestatus"),
						rs.getString("grade")),
				courseID, term.schoolYear(), term.semester());
	}

	/** Every course the student was enrolled in before this semester, oldest first. */
	public static List<EnrolledCourse> takenBefore(Connection con, int applicantID, Term term) throws SQLException {
		return Database.list(con, "SELECT " + EnrollmentData.COURSE_COLUMNS + " FROM applicant_courses ac "
				+ "JOIN enrollments en ON en.enrollmentid = ac.enrollmentid JOIN courses c ON c.courseid = ac.courseid "
				+ "WHERE en.applicantid = ? AND en.status = 'Enrolled' AND (en.schoolyear, en.semester) < (?, ?) "
				+ "ORDER BY en.schoolyear, en.semester, c.courseid",
				EnrollmentData::readCourse, applicantID, term.schoolYear(), term.semester());
	}

	/** Returns 0 if the student is no longer in the class, or asked to drop it. */
	public static int save(Connection con, int enrolledCourseID, String grade) throws SQLException {
		return Database.update(con, "UPDATE applicant_courses ac SET grade = ? FROM enrollments e "
				+ "WHERE ac.applicant_courseid = ? AND e.enrollmentid = ac.enrollmentid AND e.status = 'Enrolled' "
				+ "AND ac.coursestatus = 'Active'", grade, enrolledCourseID);
	}
}
