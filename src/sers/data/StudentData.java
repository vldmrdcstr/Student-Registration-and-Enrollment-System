package sers.data;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import sers.model.Student;

/** SQL for the applicants table: who the students are and how they sign in. */
public final class StudentData {

	static final String COLUMNS = "a.applicantid, a.studid, a.fname, a.mname, a.lname, a.dob, a.email, a.phone, "
			+ "a.program AS a_program";

	/** The columns filled in by the registration form. */
	private static final List<String> FORM = List.of("fname", "mname", "lname", "dob", "age", "gender", "nationality",
			"permadd", "curradd", "email", "phone", "father", "mother", "guardian", "relationship", "parphone",
			"prevschool", "strand_prog", "schadd", "schemail", "schphone", "program");

	private StudentData() {
	}

	static Student read(ResultSet rs) throws SQLException {
		return new Student(rs.getInt("applicantid"), rs.getString("studid"), rs.getString("fname"), rs.getString("mname"),
				rs.getString("lname"), rs.getString("dob"), rs.getString("email"), rs.getString("phone"),
				rs.getString("a_program"));
	}

	/** Null if there is no such student. */
	public static Student find(Connection con, String studentID) throws SQLException {
		return Database.one(con, "SELECT " + COLUMNS + " FROM applicants a WHERE a.studid = ?", StudentData::read, studentID);
	}

	public static Student ofEnrollment(Connection con, int enrollmentID) throws SQLException {
		return Database.one(con, "SELECT " + COLUMNS + " FROM applicants a JOIN enrollments e "
				+ "ON e.applicantid = a.applicantid WHERE e.enrollmentid = ?", StudentData::read, enrollmentID);
	}

	/** Saves a new person. The database picks the student ID. */
	public static Student insert(Connection con, Map<String, String> form, String passwordHash) throws SQLException {
		List<Object> values = new ArrayList<>();
		for (String column : FORM) {
			values.add(form.get(column));
		}
		values.add(passwordHash);
		String studentID = Database.one(con, "INSERT INTO applicants (" + String.join(", ", FORM) + ", studpass) VALUES ("
				+ "?, ".repeat(FORM.size()) + "?) RETURNING studid", rs -> rs.getString(1), values.toArray());
		return find(con, studentID);
	}

	/** Everything on one application, by column name, for the details page. */
	public static Map<String, String> details(Connection con, int enrollmentID) throws SQLException {
		return Database.one(con, "SELECT a." + String.join(", a.", FORM)
				+ ", e.yearlvl, e.semester, e.schoolyear, e.type, e.block "
				+ "FROM applicants a JOIN enrollments e ON e.applicantid = a.applicantid WHERE e.enrollmentid = ?", rs -> {
					Map<String, String> row = new HashMap<>();
					for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
						row.put(rs.getMetaData().getColumnName(i), rs.getString(i));
					}
					return row;
				}, enrollmentID);
	}

	/** Someone else, not rejected, who already uses this email address. Use 0 to check against everybody. */
	public static boolean emailIsUsed(Connection con, String email, int exceptApplicantID) throws SQLException {
		return Database.number(con, "SELECT COUNT(*) FROM applicants a WHERE LOWER(a.email) = LOWER(?) "
				+ "AND a.applicantid <> ? AND " + NOT_REJECTED, email, exceptApplicantID) > 0;
	}

	public static boolean personExists(Connection con, String firstName, String lastName, String birthDate) throws SQLException {
		return Database.number(con, "SELECT COUNT(*) FROM applicants a WHERE LOWER(a.fname) = LOWER(?) "
				+ "AND LOWER(a.lname) = LOWER(?) AND a.dob = ? AND " + NOT_REJECTED, firstName, lastName, birthDate) > 0;
	}

	private static final String NOT_REJECTED = "EXISTS (SELECT 1 FROM enrollments e "
			+ "WHERE e.applicantid = a.applicantid AND e.status <> 'Rejected')";

	public static void updateProfile(Connection con, Student s, int age) throws SQLException {
		Database.update(con, "UPDATE applicants SET fname = ?, mname = ?, lname = ?, dob = ?, age = ?, email = ?, phone = ? "
				+ "WHERE applicantid = ?", s.firstName(), s.middleName(), s.lastName(), s.birthDate(), String.valueOf(age),
				s.email(), s.phone(), s.id());
	}

	/** Null if there is no such student. */
	public static String password(Connection con, String studentID) throws SQLException {
		return Database.one(con, "SELECT studpass FROM applicants WHERE studid = ?", rs -> rs.getString(1), studentID);
	}

	public static void setPassword(Connection con, String studentID, String passwordHash) throws SQLException {
		Database.update(con, "UPDATE applicants SET studpass = ? WHERE studid = ?", passwordHash, studentID);
	}

	/** Makes other transactions for the same student wait until this one is finished. */
	public static void lock(Connection con, int applicantID) throws SQLException {
		Database.one(con, "SELECT 1 FROM applicants WHERE applicantid = ? FOR UPDATE", rs -> 1, applicantID);
	}
}
