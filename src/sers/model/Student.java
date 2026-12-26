package sers.model;

import sers.util.Names;

/** A person who applied, whether or not they are enrolled. */
public record Student(int id, String studentID, String firstName, String middleName, String lastName,
		String birthDate, String email, String phone, String program) {

	/** "Reyes, Ana C." */
	public String lastFirst() {
		return Names.lastFirst(lastName, firstName, middleName);
	}

	/** "Ana C. Reyes" */
	public String firstLast() {
		return Names.firstLast(firstName, middleName, lastName);
	}
}
