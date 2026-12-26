package sers.service;

import jakarta.mail.MessagingException;
import sers.model.Enrollment;
import sers.model.Login;
import sers.model.Student;
import sers.util.Names;

/** The text of every email the university sends. */
final class Emails {

	private static final String BYE = "\n\nBest regards,\nFrances University";

	private Emails() {
	}

	static void login(String to, String name, Login login) throws MessagingException {
		Mailer.send(to, "STUDENT CREDENTIALS", "Greetings " + name
				+ "!\n\nYou may now use these credentials to login your account:\n" + text(login)
				+ "\n\n\nWishing you a bright future,\nFrances University");
	}

	static String text(Login login) {
		return "STUDENT ID: " + login.studentID() + "\nPASSWORD: " + login.password();
	}

	static void passwordCode(String to, String code) throws MessagingException {
		Mailer.send(to, "Your Unique 5-digit code", "Here is your unique 5-digit code: " + code + ". It works for 10 minutes.\n\n"
				+ "If you did not ask to reset your password, you can ignore this email." + BYE);
	}

	static void accepted(Student student, Enrollment enrollment) {
		Mailer.sendInBackground(student.email(), "Congratulations on Your Acceptance to Frances University!",
				"Dear " + student.firstLast() + ",\n"
				+ "Congratulations! We are excited to inform you that you have been accepted for the " + enrollment.term() + ". "
				+ (enrollment.isRegular() ? "Sign in to see your courses, schedule and fees."
						: "Our staff will add your courses next. Sign in in a few days to see them.") + BYE);
	}

	static void rejected(Student student, Enrollment enrollment, String reason) {
		Mailer.sendInBackground(student.email(), "Update on Your Application to Frances University",
				"Dear " + student.firstLast() + ",\n"
				+ "Thank you for applying for the " + enrollment.term()
				+ ". After careful review, we regret to inform you that we are unable to accept your application.\n\n"
				+ (reason == null ? "" : "Reason: " + reason + "\n\n")
				+ "If you made a payment, please visit the cashier's office to process your refund." + BYE);
	}

	static void decisionUndone(Student student, Enrollment enrollment) {
		Mailer.sendInBackground(student.email(), "Correction: Your Application Is Still Being Reviewed", "Dear " + student.firstLast() + ",\n"
				+ "Please ignore our last email about your application for the " + enrollment.term()
				+ ". It was sent by mistake, and we are still reviewing your application. We will email you again once it is decided." + BYE);
	}

	static void dropDecision(Student student, String course, boolean approved) {
		Mailer.sendInBackground(student.email(), "Your Request to Drop " + course, "Dear " + student.firstLast() + ",\n"
				+ "Your request to drop " + course + " was " + (approved ? "approved" : "not approved") + ". "
				+ (approved ? "It no longer counts in your fees." : "You are still enrolled in it.") + BYE);
	}

	static void payment(Student student, int amount, int due) {
		Mailer.sendInBackground(student.email(), "Payment Confirmation - Successful Payment", "Dear " + student.firstLast() + ",\n"
				+ "We are pleased to inform you that your payment has been successfully processed.\n\n"
				+ "Amount Paid: " + Names.money(amount) + "\nStill to Pay: " + Names.money(due) + "\n\n"
				+ "Thank you for your prompt payment!" + BYE);
	}
}
