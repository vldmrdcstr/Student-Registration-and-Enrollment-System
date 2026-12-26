package sers.service;

import java.sql.SQLException;

import jakarta.mail.MessagingException;
import sers.data.Database;
import sers.data.StudentData;
import sers.model.Student;

/** One "Forgot Password" request: an emailed code that works for 10 minutes and 5 tries. */
public final class PasswordReset {

	private String studentID, code;
	private long expires;
	private int triesLeft;

	/** Emails a code to the student. */
	public void start(String studentID) throws SQLException {
		if (!Mailer.isConfigured()) {
			throw new RuleException("Password recovery needs email, which is not set up. Please contact the registrar.");
		}
		Student student = Database.read(con -> StudentData.find(con, studentID));
		if (student == null) {
			throw new RuleException("There is no student with that ID.");
		}
		String newCode = Passwords.randomCode();
		try {
			Emails.passwordCode(student.email(), newCode);
		} catch (MessagingException e) {
			System.err.println(e.getMessage());
			throw new RuleException("The email could not be sent. Please try again later.");
		}
		this.studentID = studentID;
		code = newCode;
		expires = System.currentTimeMillis() + 10 * 60 * 1000;
		triesLeft = 5;
	}

	/** False once the code is too old or was guessed wrong too often. */
	public boolean isActive() {
		return code != null && System.currentTimeMillis() <= expires && triesLeft > 0;
	}

	public boolean isCorrect(String typed) {
		if (!isActive()) {
			return false;
		}
		if (typed.equals(code)) {
			return true;
		}
		triesLeft--;
		return false;
	}

	public void finish(char[] newPassword) throws SQLException {
		if (!isActive()) {
			throw new RuleException("This code no longer works. Please ask for a new one.");
		}
		LoginService.changePassword(studentID, newPassword);
		code = null;
	}
}
