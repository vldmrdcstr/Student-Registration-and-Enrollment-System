package sers.service;

import java.sql.SQLException;
import java.util.Locale;

import sers.data.AdminData;
import sers.data.Database;
import sers.data.StudentData;
import sers.data.TeacherData;
import sers.model.Activity;
import sers.model.Student;
import sers.model.Teacher;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;

/** Signing in, for administrators, teachers and students. */
public final class LoginService {

	static final String ADMIN = "admin";

	private LoginService() {
	}

	/** The first time the app runs, nobody has chosen the administrator password yet. */
	public static boolean needsFirstAdmin() throws SQLException {
		return Database.read(AdminData::count) == 0;
	}

	public static void createFirstAdmin(char[] password) throws SQLException {
		if (needsFirstAdmin()) {
			String hash = Passwords.hash(password);
			Database.inTransaction(con -> {
				AdminData.add(con, ADMIN, hash);
				ActivityLog.add(con, By.ADMIN, Activity.ACCOUNTS, "Chose the administrator password", "Administrator", ADMIN, new Lines());
				return null;
			});
		}
	}

	public static boolean isAdmin(String username, char[] password) throws SQLException {
		return Passwords.matches(password, Database.read(con -> AdminData.passwordHash(con, username)));
	}

	/** Returns the teacher, or null if the username or password is wrong. */
	public static Teacher signInTeacher(String username, char[] password) throws SQLException {
		return Database.read(con -> {
			Teacher teacher = TeacherData.find(con, username.toLowerCase(Locale.ROOT));
			if (teacher == null || !Passwords.matches(password, TeacherData.passwordHash(con, teacher.id()))) {
				return null;
			}
			return TeacherService.active(con, teacher.id());
		});
	}

	/** Replaces the password the administrator gave to a teacher. */
	public static void chooseTeacherPassword(int teacherID, char[] password) throws SQLException {
		String hash = Passwords.hash(password);
		Database.inTransaction(con -> {
			Teacher teacher = TeacherService.active(con, teacherID);
			if (Passwords.matches(password, TeacherData.passwordHash(con, teacherID))) {
				throw new RuleException("Please choose another password than the one you were given.");
			}
			TeacherData.setPassword(con, teacherID, hash, false);
			ActivityLog.add(con, By.teacher(teacher), Activity.ACCOUNTS, "Chose their own password", teacher, new Lines());
			return null;
		});
	}

	/** Returns the student, or null if the ID or password is wrong. */
	public static Student signIn(String studentID, char[] password) throws SQLException {
		String stored = Database.read(con -> StudentData.password(con, studentID));
		if (!Passwords.matches(password, stored)) {
			return null;
		}
		if (Passwords.isPlainText(stored)) {
			String hash = Passwords.hash(password); // from the original app: replace it with a hash
			Database.inTransaction(con -> {
				StudentData.setPassword(con, studentID, hash);
				return null;
			});
		}
		return Database.read(con -> StudentData.find(con, studentID));
	}

	/** For a student who got a code by email. */
	static void changePassword(String studentID, char[] password) throws SQLException {
		String hash = Passwords.hash(password);
		Database.inTransaction(con -> {
			StudentData.setPassword(con, studentID, hash);
			Student student = StudentData.find(con, studentID);
			ActivityLog.add(con, By.student(student), Activity.ACCOUNTS, "Reset their password by email", student, new Lines());
			return null;
		});
	}
}
