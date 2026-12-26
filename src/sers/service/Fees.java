package sers.service;

import sers.data.Database;

import java.sql.Connection;
import java.sql.SQLException;

/** Everything about what a student owes. Dropped courses are not charged. */
public final class Fees {

	public static final int MISCELLANEOUS = 2000;
	public static final int MIN_INITIAL_PAYMENT = 1000;

	public record Balance(int initialPayment, int due) {
	}

	private Fees() {
	}

	public static Balance balance(String studentID) throws SQLException {
		try (Connection con = Database.connect()) {
			return balance(con, studentID);
		}
	}

	private static Balance balance(Connection con, String studentID) throws SQLException {
		String sql = "SELECT COALESCE(a.inpayment, 0) AS inpayment, "
				+ "(SELECT COALESCE(SUM(c.fees), 0) FROM Applicant_Courses AS ac JOIN Courses AS c ON ac.courseID = c.courseID "
				+ " WHERE ac.applicantID = a.applicantID AND ac.courseStatus <> 'Dropped') "
				+ "+ ? - COALESCE(a.inpayment, 0) - COALESCE(a.finalpayment, 0) AS due "
				+ "FROM Applicants AS a WHERE a.studID = ?";
		return Database.query(con, sql,
				rs -> rs.next() ? new Balance(rs.getInt("inpayment"), rs.getInt("due")) : new Balance(0, 0),
				MISCELLANEOUS, studentID);
	}

	/** Records a payment only if it is exactly what is still owed. Returns false otherwise. */
	public static boolean payInFull(String studentID, int amount) throws SQLException {
		return Database.inTransaction(con -> {
			// Lock the student's row so two windows cannot pay at the same time.
			Database.query(con, "SELECT 1 FROM Applicants WHERE studID = ? FOR UPDATE", rs -> rs.next(), studentID);
			if (amount <= 0 || balance(con, studentID).due() != amount) {
				return false;
			}
			return Database.update(con,
					"UPDATE Applicants SET finalpayment = COALESCE(finalpayment, 0) + ? WHERE studID = ?",
					amount, studentID) == 1;
		});
	}
}
