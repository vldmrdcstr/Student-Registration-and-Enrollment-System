package sers.service;

import java.sql.SQLException;
import java.util.Map;

import sers.data.Database;
import sers.data.StudentData;
import sers.model.Student;
import sers.util.Checks;

/** Students' personal information. */
public final class StudentService {

	static final int MIN_AGE = 15;
	static final int MAX_AGE = 100;

	private StudentService() {
	}

	public static Student find(String studentID) throws SQLException {
		return Database.read(con -> StudentData.find(con, studentID));
	}

	/** Everything on one application, by column name. */
	public static Map<String, String> details(int enrollmentID) throws SQLException {
		return Database.read(con -> StudentData.details(con, enrollmentID));
	}

	/** The rules shared by the registration form and Edit Profile. */
	public static void checkPerson(String birthDate, String email, String phone) {
		int age = Checks.age(birthDate);
		if (age < 0) {
			throw new RuleException("Date of Birth must be a real date in MM/dd/yyyy format.");
		}
		if (age < MIN_AGE || age > MAX_AGE) {
			throw new RuleException("Please check the Date of Birth. Students must be at least " + MIN_AGE + " years old.");
		}
		if (!Checks.isEmail(email)) {
			throw new RuleException("Invalid email address");
		}
		if (!Checks.isPhone(phone)) {
			throw new RuleException("Please enter a valid phone number, such as 09123456789.");
		}
	}

	public static void saveProfile(Student student) throws SQLException {
		if (Checks.anyBlank(student.firstName(), student.lastName(), student.birthDate(), student.email(), student.phone())) {
			throw new RuleException("Please fill in every field. Only the middle name may be empty.");
		}
		checkPerson(student.birthDate(), student.email(), student.phone());
		Database.inTransaction(con -> {
			Student old = StudentData.find(con, student.studentID());
			if (!student.email().equalsIgnoreCase(old.email()) && StudentData.emailIsUsed(con, student.email(), student.id())) {
				throw new RuleException("Another student already uses this email address.");
			}
			StudentData.updateProfile(con, student, Checks.age(student.birthDate()));
			return null;
		});
	}
}
