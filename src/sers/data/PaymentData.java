package sers.data;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import sers.model.Balance;
import sers.model.Payment;
import sers.model.Refund;
import sers.model.Term;

/** SQL for payments and what each enrollment costs. */
public final class PaymentData {

	/** Courses not dropped, plus miscellaneous fees (the ?). A rejected application costs nothing. */
	private static final String CHARGES = "CASE WHEN e.status = 'Rejected' THEN 0 ELSE ? + (SELECT COALESCE(SUM(ac.fee), 0) "
			+ "FROM applicant_courses ac WHERE ac.enrollmentid = e.enrollmentid AND ac.coursestatus <> 'Dropped') END";
	private static final String PAID = "(SELECT COALESCE(SUM(p.amount), 0) FROM payments p WHERE p.enrollmentid = e.enrollmentid)";

	private PaymentData() {
	}

	public static void add(Connection con, int enrollmentID, int amount, String method) throws SQLException {
		Database.update(con, "INSERT INTO payments (enrollmentid, amount, method) VALUES (?, ?, ?)", enrollmentID, amount, method);
	}

	public static Balance balance(Connection con, int enrollmentID, int miscellaneous) throws SQLException {
		return Database.one(con, "SELECT " + CHARGES + " AS charges, " + PAID + " AS paid FROM enrollments e WHERE e.enrollmentid = ?",
				rs -> new Balance(rs.getInt("charges"), rs.getInt("paid")), miscellaneous, enrollmentID);
	}

	/** Everything a student ever paid, oldest first. */
	public static List<Payment> ofStudent(Connection con, int applicantID) throws SQLException {
		return Database.list(con, "SELECT e.schoolyear, e.semester, p.amount, p.method, p.paid_on FROM payments p "
				+ "JOIN enrollments e ON e.enrollmentid = p.enrollmentid WHERE e.applicantid = ? ORDER BY p.paymentid",
				rs -> new Payment(new Term(rs.getString(1), rs.getString(2)), rs.getInt(3), rs.getString(4),
						rs.getObject(5, LocalDateTime.class)), applicantID);
	}

	/** Enrolled or rejected students who paid more than they owe. */
	public static List<Refund> refunds(Connection con, int miscellaneous) throws SQLException {
		return Database.list(con, "SELECT * FROM (SELECT e.enrollmentid, e.schoolyear, e.semester, e.status, "
				+ PAID + " - (" + CHARGES + ") AS refund, " + StudentData.COLUMNS
				+ " FROM enrollments e JOIN applicants a ON a.applicantid = e.applicantid WHERE e.status IN ('Enrolled', 'Rejected')) x "
				+ "WHERE refund > 0 ORDER BY enrollmentid",
				rs -> new Refund(rs.getInt("enrollmentid"), StudentData.read(rs),
						new Term(rs.getString("schoolyear"), rs.getString("semester")), rs.getString("status"), rs.getInt("refund")),
				miscellaneous);
	}
}
