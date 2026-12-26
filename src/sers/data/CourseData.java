package sers.data;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import sers.model.Course;
import sers.model.Filter;
import sers.model.TimeSlot;

/** SQL for the courses table. */
public final class CourseData {

	/** Students holding a seat. Dropped courses, and applications not yet accepted, do not count. */
	private static final String SEATS_TAKEN = "(SELECT COUNT(*) FROM applicant_courses ac "
			+ "JOIN enrollments e ON e.enrollmentid = ac.enrollmentid "
			+ "WHERE ac.courseid = c.courseid AND ac.coursestatus <> 'Dropped' "
			+ "AND e.status IN ('Enrolled', 'Course Pending') AND e.schoolyear = ";

	static final String COLUMNS = "c.courseid, c.program AS c_program, c.coursecode, c.coursename, "
			+ "c.semester AS c_semester, c.yearlvl AS c_yearlvl, "
			+ "COALESCE((SELECT t.name FROM teachers t WHERE t.teacherid = c.teacherid), NULLIF(TRIM(c.instructor), ''), '"
			+ Course.TO_BE_ANNOUNCED + "') AS instructor, c.teacherid, c.units, c.dow, c.time, c.room, c.fees, "
			+ "c.slots, c.enrollmentstatus, " + SEATS_TAKEN + "(SELECT schoolyear FROM settings)) AS taken";

	private CourseData() {
	}

	static Course read(ResultSet rs) throws SQLException {
		return new Course(rs.getInt("courseid"), rs.getString("c_program"), rs.getString("coursecode"),
				rs.getString("coursename"), rs.getString("c_semester"), rs.getString("c_yearlvl"),
				rs.getString("instructor"), rs.getInt("units"), rs.getString("dow"), rs.getString("time"),
				rs.getString("room"), rs.getInt("fees"), rs.getInt("slots"),
				"Offered".equals(rs.getString("enrollmentstatus")), rs.getInt("taken"), rs.getObject("teacherid", Integer.class));
	}

	public static List<Course> list(Connection con, Filter f, boolean offeredOnly) throws SQLException {
		return Database.list(con, "SELECT " + COLUMNS + " FROM courses c "
				+ "WHERE (CAST(? AS text) IS NULL OR c.program = ?) AND (CAST(? AS text) IS NULL OR c.yearlvl = ?) "
				+ "AND (CAST(? AS text) IS NULL OR c.semester = ?) "
				+ (offeredOnly ? "AND c.enrollmentstatus = 'Offered' " : "") + "ORDER BY c.program, c.yearlvl, c.courseid",
				CourseData::read, f.program(), f.program(), f.yearLevel(), f.yearLevel(), f.semester(), f.semester());
	}

	/** Reads the course and makes other transactions wait, so two students cannot take the last seat. */
	public static Course lock(Connection con, int courseID) throws SQLException {
		Database.one(con, "SELECT 1 FROM courses WHERE courseid = ? FOR UPDATE", rs -> 1, courseID);
		return find(con, courseID);
	}

	public static Course find(Connection con, int courseID) throws SQLException {
		return Database.one(con, "SELECT " + COLUMNS + " FROM courses c WHERE c.courseid = ?", CourseData::read, courseID);
	}

	public static int seatsTaken(Connection con, int courseID, String schoolYear) throws SQLException {
		return Database.number(con, "SELECT " + SEATS_TAKEN + "?) FROM courses c WHERE c.courseid = ?", schoolYear, courseID);
	}

	public static void insert(Connection con, Course c) throws SQLException {
		Database.update(con, "INSERT INTO courses (program, coursecode, coursename, semester, yearlvl, instructor, units, "
				+ "dow, time, room, fees, slots, enrollmentstatus, teacherid) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, "
				+ "CAST(? AS integer))",
				c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), typedName(c), c.units(), c.day(), c.time(),
				c.room(), c.fee(), c.slots(), c.offered() ? "Offered" : "Closed", c.teacherID());
	}

	/** The name to keep for a course whose instructor has no account. */
	private static String typedName(Course c) {
		return c.teacherID() != null || c.instructor().equals(Course.TO_BE_ANNOUNCED) ? null : c.instructor();
	}

	/** Without an account, the typed name is saved. With one, the old typed name stays, in case the teacher is taken off again. */
	public static void update(Connection con, Course c) throws SQLException {
		Database.update(con, "UPDATE courses SET program = ?, coursecode = ?, coursename = ?, semester = ?, yearlvl = ?, "
				+ "instructor = CASE WHEN CAST(? AS integer) IS NULL THEN ? ELSE instructor END, units = ?, dow = ?, time = ?, room = ?, fees = ?, slots = ?, enrollmentstatus = ?, "
				+ "teacherid = CAST(? AS integer) WHERE courseid = ?",
				c.program(), c.code(), c.name(), c.semester(), c.yearLevel(), c.teacherID(), typedName(c), c.units(), c.day(), c.time(),
				c.room(), c.fee(), c.slots(), c.offered() ? "Offered" : "Closed", c.teacherID(), c.id());
	}

	/** Courses that need a teacher: open ones, ones with enrolled students, and ones that already have a teacher. */
	public static List<Course> toTeach(Connection con) throws SQLException {
		return Database.list(con, "SELECT " + COLUMNS + " FROM courses c WHERE c.enrollmentstatus = 'Offered' OR c.teacherid IS NOT NULL "
				+ "OR EXISTS (SELECT 1 FROM applicant_courses ac JOIN enrollments e ON e.enrollmentid = ac.enrollmentid "
				+ "WHERE ac.courseid = c.courseid AND ac.coursestatus <> 'Dropped' AND e.status = 'Enrolled') "
				+ "ORDER BY c.program, c.yearlvl, c.semester, c.courseid", CourseData::read);
	}

	/** Null takes the teacher off the course. */
	public static void setTeacher(Connection con, int courseID, Integer teacherID) throws SQLException {
		Database.update(con, "UPDATE courses SET teacherid = CAST(? AS integer) WHERE courseid = ?", teacherID, courseID);
	}

	/** True if another course already has this code in the same program, year level and semester. */
	public static boolean codeIsUsed(Connection con, Course c) throws SQLException {
		return Database.number(con, "SELECT COUNT(*) FROM courses WHERE program = ? AND yearlvl = ? AND semester = ? "
				+ "AND LOWER(coursecode) = LOWER(?) AND courseid <> ?",
				c.program(), c.yearLevel(), c.semester(), c.code(), c.id()) > 0;
	}

	/** The code as the program already writes it ("BSIT101"), or as typed if it is new. */
	public static String spelling(Connection con, String program, String code, int exceptID) throws SQLException {
		String known = Database.one(con, "SELECT coursecode FROM courses WHERE program = ? AND LOWER(coursecode) = LOWER(?) "
				+ "AND courseid <> ? LIMIT 1", rs -> rs.getString(1), program, code, exceptID);
		return known == null ? code : known;
	}

	/** True if any student who was not rejected has, or had, this course. */
	public static boolean hasStudents(Connection con, int courseID) throws SQLException {
		return Database.number(con, "SELECT COUNT(*) FROM applicant_courses ac JOIN enrollments e "
				+ "ON e.enrollmentid = ac.enrollmentid WHERE ac.courseid = ? AND e.status <> 'Rejected'", courseID) > 0;
	}

	/** Class times of every other course taken this school year by the students of this course. */
	public static List<StudentClass> otherClassesOfStudents(Connection con, int courseID) throws SQLException {
		return Database.list(con, "SELECT DISTINCT other.enrollmentid, c.dow, c.time FROM applicant_courses mine "
				+ "JOIN enrollments e ON e.enrollmentid = mine.enrollmentid "
				+ "JOIN applicant_courses other ON other.enrollmentid = mine.enrollmentid AND other.courseid <> mine.courseid "
				+ "JOIN courses c ON c.courseid = other.courseid "
				+ "WHERE mine.courseid = ? AND mine.coursestatus <> 'Dropped' AND other.coursestatus <> 'Dropped' "
				+ "AND e.status <> 'Rejected' AND e.schoolyear = (SELECT schoolyear FROM settings)",
				rs -> new StudentClass(rs.getInt(1), TimeSlot.parse(rs.getString(2), rs.getString(3))), courseID);
	}

	public record StudentClass(int enrollmentID, TimeSlot time) {
	}
}
