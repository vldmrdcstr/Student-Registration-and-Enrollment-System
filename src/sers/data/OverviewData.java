package sers.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sers.model.Course;
import sers.model.Term;
import sers.model.Waiting;

/** SQL for the administrator's home page. */
public final class OverviewData {

	private OverviewData() {
	}

	public static Waiting waiting(Connection con, int miscellaneous) throws SQLException {
		int refunds = PaymentData.refunds(con, miscellaneous).size();
		return Database.one(con, "SELECT (SELECT COUNT(*) FROM enrollments WHERE status = 'Pending'), "
				+ "(SELECT COUNT(*) FROM enrollments WHERE status = 'Course Pending'), "
				+ "(SELECT COUNT(DISTINCT (ac.courseid, e.schoolyear, e.semester)) FROM applicant_courses ac "
				+ "JOIN enrollments e ON e.enrollmentid = ac.enrollmentid "
				+ "WHERE e.status = 'Enrolled' AND ac.coursestatus <> 'Dropped' AND ac.grade IS NULL), "
				+ "(SELECT COUNT(*) FROM applicant_courses ac JOIN enrollments e ON e.enrollmentid = ac.enrollmentid "
				+ "WHERE ac.coursestatus = 'Drop Request' AND e.status = 'Enrolled')",
				rs -> new Waiting(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), refunds));
	}

	/** Enrolled students in one semester: program, then "1st Year" to "4th Year", then how many. */
	public static Map<String, Map<String, Integer>> enrolled(Connection con, Term term) throws SQLException {
		Map<String, Map<String, Integer>> counts = new LinkedHashMap<>();
		Database.list(con, "SELECT a.program, LEFT(e.yearlvl, 8), COUNT(*) FROM enrollments e "
				+ "JOIN applicants a ON a.applicantid = e.applicantid WHERE e.status = 'Enrolled' AND e.schoolyear = ? AND e.semester = ? "
				+ "GROUP BY 1, 2 ORDER BY 1, 2",
				rs -> counts.computeIfAbsent(rs.getString(1), p -> new LinkedHashMap<>()).put(rs.getString(2), rs.getInt(3)),
				term.schoolYear(), term.semester());
		return counts;
	}

	/** Courses of this semester with at most a tenth of their slots left, fullest first. */
	public static List<Course> almostFull(Connection con, String semester) throws SQLException {
		return Database.list(con, "SELECT * FROM (SELECT " + CourseData.COLUMNS + " FROM courses c "
				+ "WHERE c.semester = ? AND c.enrollmentstatus = 'Offered') x "
				+ "WHERE (slots - taken) * 10 <= slots ORDER BY slots - taken, coursecode LIMIT 5", CourseData::read, semester);
	}
}
