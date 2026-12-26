package sers.data;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sers.model.DropRequest;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Filter;
import sers.model.Metrics;
import sers.model.Term;

/** SQL for enrollments (one per student per semester) and the courses in them. */
public final class EnrollmentData {

	private static final String COLUMNS = "e.enrollmentid, e.applicantid AS e_applicantid, e.schoolyear, "
			+ "e.semester AS e_semester, e.yearlvl AS e_yearlvl, e.type, e.block, e.status, e.note, a.program AS a_program";
	private static final String FROM = " FROM enrollments e JOIN applicants a ON a.applicantid = e.applicantid ";

	private EnrollmentData() {
	}

	private static Enrollment read(ResultSet rs) throws SQLException {
		return new Enrollment(rs.getInt("enrollmentid"), rs.getInt("e_applicantid"),
				new Term(rs.getString("schoolyear"), rs.getString("e_semester")), rs.getString("a_program"),
				rs.getString("e_yearlvl"), rs.getString("type"), rs.getString("block"), rs.getString("status"),
				rs.getString("note"));
	}

	public static Enrollment find(Connection con, int enrollmentID) throws SQLException {
		return Database.one(con, "SELECT " + COLUMNS + FROM + "WHERE e.enrollmentid = ?", EnrollmentData::read, enrollmentID);
	}

	/** Reads the enrollment and makes other transactions for it wait until this one is finished. */
	public static Enrollment lock(Connection con, int enrollmentID) throws SQLException {
		return Database.one(con, "SELECT " + COLUMNS + FROM + "WHERE e.enrollmentid = ? FOR UPDATE OF e",
				EnrollmentData::read, enrollmentID);
	}

	/** All of a student's semesters, newest first. */
	public static List<Enrollment> ofStudent(Connection con, int applicantID) throws SQLException {
		return Database.list(con, "SELECT " + COLUMNS + FROM + "WHERE e.applicantid = ? ORDER BY e.schoolyear DESC, e.semester DESC",
				EnrollmentData::read, applicantID);
	}

	public static int insert(Connection con, int applicantID, Term term, String yearLevel, String type, String block)
			throws SQLException {
		return Database.one(con, "INSERT INTO enrollments (applicantid, schoolyear, semester, yearlvl, type, block, status) "
				+ "VALUES (?, ?, ?, ?, ?, ?, 'Pending') RETURNING enrollmentid", rs -> rs.getInt(1),
				applicantID, term.schoolYear(), term.semester(), yearLevel, type, block);
	}

	/** Lets a student ask again for a semester they were rejected for. */
	public static void askAgain(Connection con, int enrollmentID, String yearLevel, String type, String block) throws SQLException {
		Database.update(con, "DELETE FROM applicant_courses WHERE enrollmentid = ?", enrollmentID);
		Database.update(con, "UPDATE enrollments SET status = 'Pending', note = NULL, requested = CURRENT_DATE, "
				+ "yearlvl = ?, type = ?, block = ? WHERE enrollmentid = ?", yearLevel, type, block, enrollmentID);
	}

	public static void setStatus(Connection con, int enrollmentID, String status, String note) throws SQLException {
		Database.update(con, "UPDATE enrollments SET status = ?, note = ? WHERE enrollmentid = ?", status, note, enrollmentID);
	}

	/** The administrator's lists. */
	public static List<EnrollmentRow> list(Connection con, String status, Filter f) throws SQLException {
		return Database.list(con, "SELECT " + COLUMNS + ", " + StudentData.COLUMNS + ", "
				+ "(SELECT COALESCE(SUM(p.amount), 0) FROM payments p WHERE p.enrollmentid = e.enrollmentid) AS paid, "
				+ "EXISTS (SELECT 1 FROM enrollments old WHERE old.applicantid = e.applicantid AND old.status = 'Enrolled' "
				+ "AND old.enrollmentid <> e.enrollmentid) AS returning_student" + FROM
				+ "WHERE e.status = ? AND (CAST(? AS text) IS NULL OR a.program = ?) "
				+ "AND (CAST(? AS text) IS NULL OR e.yearlvl = ?) AND (CAST(? AS text) IS NULL OR e.semester = ?) "
				+ "AND (CAST(? AS text) IS NULL OR e.type = ?) ORDER BY e.enrollmentid",
				rs -> new EnrollmentRow(read(rs), StudentData.read(rs), rs.getInt("paid"), rs.getBoolean("returning_student")),
				status, f.program(), f.program(), f.yearLevel(), f.yearLevel(), f.semester(), f.semester(), f.type(), f.type());
	}

	/** Dashboard counts for one school year. A null semester means both. */
	public static Metrics metrics(Connection con, String schoolYear, String semester) throws SQLException {
		String where = "WHERE e.schoolyear = ? AND (CAST(? AS text) IS NULL OR e.semester = ?) ";
		return new Metrics(
				counts(con, "SELECT a.program, COUNT(*)" + FROM + where + "GROUP BY a.program", schoolYear, semester, semester),
				counts(con, "SELECT LEFT(e.yearlvl, 8), COUNT(*)" + FROM + where + "AND e.status = 'Enrolled' GROUP BY 1",
						schoolYear, semester, semester));
	}

	private static Map<String, Integer> counts(Connection con, String sql, Object... params) throws SQLException {
		Map<String, Integer> counts = new LinkedHashMap<>();
		Database.list(con, sql, rs -> counts.put(rs.getString(1), rs.getInt(2)), params);
		return counts;
	}

	// ---- Courses in an enrollment ----

	static final String COURSE_COLUMNS = "ac.applicant_courseid, ac.fee, ac.coursestatus, ac.dropreason, ac.grade, " + CourseData.COLUMNS;

	static EnrolledCourse readCourse(ResultSet rs) throws SQLException {
		return new EnrolledCourse(rs.getInt("applicant_courseid"), CourseData.read(rs), rs.getInt("fee"),
				rs.getString("coursestatus"), rs.getString("dropreason"), rs.getString("grade"));
	}

	public static List<EnrolledCourse> courses(Connection con, int enrollmentID) throws SQLException {
		return Database.list(con, "SELECT " + COURSE_COLUMNS
				+ " FROM applicant_courses ac JOIN courses c ON c.courseid = ac.courseid WHERE ac.enrollmentid = ? ORDER BY c.courseid",
				EnrollmentData::readCourse, enrollmentID);
	}

	public static void addCourse(Connection con, int enrollmentID, int courseID) throws SQLException {
		Database.update(con, "INSERT INTO applicant_courses (enrollmentid, courseid, fee) "
				+ "SELECT ?, courseid, fees FROM courses WHERE courseid = ?", enrollmentID, courseID);
	}

	/** Gives a regular student every course offered to their program and year level. Returns how many. */
	public static int addRegularCourses(Connection con, int enrollmentID, String program, String shortYear, String semester)
			throws SQLException {
		return Database.update(con, "INSERT INTO applicant_courses (enrollmentid, courseid, fee) SELECT ?, courseid, fees "
				+ "FROM courses WHERE program = ? AND yearlvl = ? AND semester = ? AND enrollmentstatus = 'Offered' ORDER BY courseid",
				enrollmentID, program, shortYear, semester);
	}

	public static void removeCourse(Connection con, int enrollmentID, int courseID) throws SQLException {
		Database.update(con, "DELETE FROM applicant_courses WHERE enrollmentid = ? AND courseid = ?", enrollmentID, courseID);
	}

	/** Takes out courses that stopped being offered after the student applied. */
	public static void removeClosedCourses(Connection con, int enrollmentID) throws SQLException {
		Database.update(con, "DELETE FROM applicant_courses ac USING courses c WHERE c.courseid = ac.courseid "
				+ "AND ac.enrollmentid = ? AND c.enrollmentstatus <> 'Offered'", enrollmentID);
	}

	/** Null if the course is no longer on anybody's list. */
	public static Integer enrollmentOfCourse(Connection con, int enrolledCourseID) throws SQLException {
		return Database.one(con, "SELECT enrollmentid FROM applicant_courses WHERE applicant_courseid = ?",
				rs -> rs.getInt(1), enrolledCourseID);
	}

	public static void setCourseStatus(Connection con, int enrolledCourseID, String status, String dropReason) throws SQLException {
		Database.update(con, "UPDATE applicant_courses SET coursestatus = ?, dropreason = ? WHERE applicant_courseid = ?",
				status, dropReason, enrolledCourseID);
	}

	public static List<DropRequest> dropRequests(Connection con) throws SQLException {
		return Database.list(con, "SELECT ac.applicant_courseid, ac.dropreason, " + CourseData.COLUMNS + ", " + StudentData.COLUMNS
				+ " FROM applicant_courses ac JOIN courses c ON c.courseid = ac.courseid "
				+ "JOIN enrollments en ON en.enrollmentid = ac.enrollmentid JOIN applicants a ON a.applicantid = en.applicantid "
				+ "WHERE ac.coursestatus = 'Drop Request' AND en.status = 'Enrolled' ORDER BY ac.applicant_courseid",
				rs -> new DropRequest(rs.getInt("applicant_courseid"), StudentData.read(rs), CourseData.read(rs),
						rs.getString("dropreason")));
	}
}
