package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import sers.data.Database;
import sers.data.EnrollmentData;
import sers.data.PaymentData;
import sers.data.StudentData;
import sers.model.Activity;
import sers.model.Balance;
import sers.model.Enrollment;
import sers.model.Payment;
import sers.model.Refund;
import sers.model.Student;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Names;

/** Fees, payments and refunds. */
public final class PaymentService {

	public static final int MISCELLANEOUS = 2000;
	public static final int MIN_INITIAL_PAYMENT = 1000;

	private PaymentService() {
	}

	public static Balance balance(int enrollmentID) throws SQLException {
		return Database.read(con -> balance(con, enrollmentID));
	}

	static Balance balance(Connection con, int enrollmentID) throws SQLException {
		return PaymentData.balance(con, enrollmentID, MISCELLANEOUS);
	}

	/** An irregular student's total is not known yet, so only the minimum applies to them. */
	public static void checkInitialPayment(int amount, String type, int totalFees) {
		if (amount < MIN_INITIAL_PAYMENT) {
			throw new RuleException("The minimum initial payment is " + Names.money(MIN_INITIAL_PAYMENT) + ".");
		}
		if (type.equals(Enrollment.REGULAR) && amount > totalFees) {
			throw new RuleException("Your total fees are only " + Names.money(totalFees) + ".");
		}
	}

	/** Records a full or partial payment and returns what is still owed. */
	public static int pay(int enrollmentID, int amount, String method) throws SQLException {
		Student student = Database.read(con -> StudentData.ofEnrollment(con, enrollmentID));
		int due = Database.inTransaction(con -> {
			// The lock stops two windows from paying the same balance at the same time.
			Enrollment enrollment = EnrollmentData.lock(con, enrollmentID);
			if (!enrollment.isEnrolled()) {
				throw new RuleException("You can pay after your enrollment is approved.");
			}
			int owed = balance(con, enrollmentID).due();
			if (owed == 0) {
				throw new RuleException("Your fees are already fully paid.");
			}
			if (amount < 1 || amount > owed) {
				throw new RuleException("Please enter an amount from 1 to " + owed + ".");
			}
			PaymentData.add(con, enrollmentID, amount, method);
			ActivityLog.add(con, By.student(student), Activity.PAYMENTS, "Paid fees", student, new Lines().add("Amount", Names.money(amount))
					.add("Method", method).add("Still to pay", Names.money(owed - amount)).add("Semester", enrollment.term()));
			return owed - amount;
		});
		Emails.payment(student, amount, due);
		return due;
	}

	public static List<Payment> history(int applicantID) throws SQLException {
		return Database.read(con -> PaymentData.ofStudent(con, applicantID));
	}

	/** Students who paid more than they owe, for example after dropping a course or being rejected. */
	public static List<Refund> refunds() throws SQLException {
		return Database.read(con -> PaymentData.refunds(con, MISCELLANEOUS));
	}

	/** Records that the cashier gave this money back. */
	public static void refund(Refund refund) throws SQLException {
		Database.inTransaction(con -> {
			Enrollment enrollment = EnrollmentData.lock(con, refund.enrollmentID());
			if (balance(con, refund.enrollmentID()).refund() != refund.amount()) {
				throw new RuleException("This refund has changed. Please open the list again.");
			}
			PaymentData.add(con, refund.enrollmentID(), -refund.amount(), "Refund");
			ActivityLog.add(con, By.ADMIN, Activity.PAYMENTS, "Recorded a refund", StudentData.ofEnrollment(con, enrollment.id()),
					new Lines().add("Amount", Names.money(refund.amount())).add("Why", enrollment.isRejected() ? "Rejected" : "Overpaid")
							.add("Semester", enrollment.term()));
			return null;
		});
	}
}
