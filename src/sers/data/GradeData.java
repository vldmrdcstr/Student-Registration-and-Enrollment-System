package sers.data;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.EnrolledCourse;
import sers.model.Term;

/** SQL for grades, which are kept in applicant_courses. */
public final class GradeData {

	private static final String STUDENTS = "FROM applicant_courses ac JOIN enrollments e ON e.enrollmentid = ac.enrollmentid "
			+ "JOIN courses c ON c.courseid = ac.courseid JOIN applicants a ON a.applicantid = e.applicantid "
			+ "WHERE e.status = 'Enrolled' AND ac.coursestatus <> 'Dropped' ";
	/**
	 * Every class with students, or only those of one teacher (the ? marks; null means every class). Once all grades are
	 * in, a class stays with the teachers who gave them. Until then, and if the administrator gave them all, it belongs to
	 * the teacher of the course.
	 */
	private static final String CLASSES = "FROM (SELECT ac.courseid, e.schoolyear, e.semester, COUNT(*) AS students, "
			+ "COUNT(ac.grade) AS graded, COUNT(ac.gradedby) AS byteachers, ARRAY_AGG(ac.gradedby) AS graders " + STUDENTS
			+ "GROUP BY ac.courseid, e.schoolyear, e.semester) x JOIN courses c ON c.courseid = x.courseid "
			+ "WHERE (CAST(? AS integer) IS NULL OR CASE WHEN x.graded = x.students AND x.byteachers > 0 "
			+ "THEN CAST(? AS integer) = ANY(x.graders) ELSE c.teacherid = CAST(? AS integer) END) ";

	private GradeData() {
	}

	/** Semesters with classes, newest first. */
	public static List<Term> terms(Connection con, Integer teacherID) throws SQLException {
		return Database.list(con, "SELECT DISTINCT x.schoolyear, x.semester " + CLASSES + "ORDER BY x.schoolyear DESC, x.semester DESC",
				rs -> new Term(rs.getString(1), rs.getString(2)), teacherID, teacherID, teacherID);
	}

	/** Without a term: the classes of every semester, newest first. */
	public static List<ClassList> classes(Connection con, Term term, Integer teacherID) throws SQLException {
		String year = term == null ? null : term.schoolYear(), semester = term == null ? null : term.semester();
		return Database.list(con, "SELECT x.schoolyear, x.semester AS x_semester, x.students, x.graded, " + CourseData.COLUMNS + " " + CLASSES
				+ "AND (CAST(? AS text) IS NULL OR x.schoolyear = ? AND x.semester = ?) "
				+ "ORDER BY x.schoolyear DESC, x.semester DESC, c.program, c.yearlvl, c.coursecode",
				rs -> new ClassList(new Term(rs.getString("schoolyear"), rs.getString("x_semester")), CourseData.read(rs),
						rs.getInt("students"), rs.getInt("graded")),
				teacherID, teacherID, teacherID, year, year, semester);
	}

	public static List<ClassMember> members(Connection con, int courseID, Term term) throws SQLException {
		return Database.list(con, MEMBER + "AND ac.courseid = ? AND e.schoolyear = ? AND e.semester = ? "
				+ "ORDER BY LOWER(a.lname), LOWER(a.fname)", GradeData::member, courseID, term.schoolYear(), term.semester());
	}

	/** The teachers who gave the grades of a class. Empty until all grades are in, or if the administrator gave them all. */
	public static List<String> graders(Connection con, int courseID, Term term) throws SQLException {
		return Database.list(con, "SELECT t.name FROM teachers t JOIN (SELECT ac.gradedby, bool_and(ac.grade IS NOT NULL) OVER () AS complete "
				+ STUDENTS + "AND ac.courseid = ? AND e.schoolyear = ? AND e.semester = ?) x ON x.gradedby = t.teacherid "
				+ "WHERE x.complete GROUP BY t.teacherid, t.name ORDER BY t.name",
				rs -> rs.getString(1), courseID, term.schoolYear(), term.semester());
	}

	private static final String MEMBER = "SELECT ac.applicant_courseid, ac.coursestatus, ac.grade, e.yearlvl AS e_yearlvl, e.block, "
			+ StudentData.COLUMNS + " " + STUDENTS;

	private static ClassMember member(ResultSet rs) throws SQLException {
		return new ClassMember(rs.getInt("applicant_courseid"), StudentData.read(rs), rs.getString("e_yearlvl"), rs.getString("block"),
				rs.getString("coursestatus"), rs.getString("grade"));
	}

	/** Reads one student of a class and makes others wait before they change the grade. Null if they are not in it any more. */
	public static ClassMember lock(Connection con, int enrolledCourseID) throws SQLException {
		return Database.one(con, MEMBER + "AND ac.applicant_courseid = ? FOR UPDATE OF ac", GradeData::member, enrolledCourseID);
	}

	/** True if this student is in a class that belongs to the teacher. */
	public static boolean isInClassOf(Connection con, int enrolledCourseID, int teacherID) throws SQLException {
		return Database.number(con, "SELECT COUNT(*) " + CLASSES + "AND (x.courseid, x.schoolyear, x.semester) IN "
				+ "(SELECT ac.courseid, e.schoolyear, e.semester FROM applicant_courses ac JOIN enrollments e "
				+ "ON e.enrollmentid = ac.enrollmentid WHERE ac.applicant_courseid = ?)",
				teacherID, teacherID, teacherID, enrolledCourseID) > 0;
	}

	/** Every course the student was enrolled in before this semester, oldest first. */
	public static List<EnrolledCourse> takenBefore(Connection con, int applicantID, Term term) throws SQLException {
		return Database.list(con, "SELECT " + EnrollmentData.COURSE_COLUMNS + " FROM applicant_courses ac "
				+ "JOIN enrollments en ON en.enrollmentid = ac.enrollmentid JOIN courses c ON c.courseid = ac.courseid "
				+ "WHERE en.applicantid = ? AND en.status = 'Enrolled' AND (en.schoolyear, en.semester) < (?, ?) "
				+ "ORDER BY en.schoolyear, en.semester, c.courseid",
				EnrollmentData::readCourse, applicantID, term.schoolYear(), term.semester());
	}

	/** The teacher is null for the administrator. A teacher who gave the grade first stays on it when it is corrected. */
	public static void save(Connection con, int enrolledCourseID, String grade, Integer teacherID) throws SQLException {
		Database.update(con, "UPDATE applicant_courses SET grade = ?, "
				+ "gradedby = CASE WHEN CAST(? AS text) IS NULL THEN NULL ELSE COALESCE(CAST(? AS integer), gradedby) END "
				+ "WHERE applicant_courseid = ?", grade, grade, teacherID, enrolledCourseID);
	}
}
