package sers.ui.parts;

import java.util.Map;

import sers.ui.look.Details;
import sers.util.Names;

/** Everything in an application, for the student before sending it and for the administrator after that. */
public final class ApplicantSummary {

	private ApplicantSummary() {
	}

	/** The map uses the column names of the applicants table, in lower case. */
	public static void fill(Map<String, String> a, Details to) {
		to.title(Names.lastFirst(a.get("lname"), a.get("fname"), a.get("mname")), a.get("program"))
				.row("Date of birth", a.get("dob")).row("Age", a.get("age")).row("Gender", a.get("gender"))
				.row("Nationality", a.get("nationality")).row("Permanent address", a.get("permadd"))
				.row("Current address", a.get("curradd")).row("Email", a.get("email")).row("Phone", a.get("phone"))
				.heading("Parents or guardian").row("Father", a.get("father")).row("Mother", a.get("mother"))
				.row("Guardian", a.get("guardian")).row("Relationship to student", a.get("relationship")).row("Phone", a.get("parphone"))
				.heading("Previous school").row("School", a.get("prevschool")).row("Strand or program", a.get("strand_prog"))
				.row("Address", a.get("schadd")).row("Email", a.get("schemail")).row("Telephone", a.get("schphone"))
				.heading("Enrollment").row("Year level", a.get("yearlvl")).row("Semester", a.get("semester") + ", " + a.get("schoolyear"))
				.row("Type", a.get("type")).row("Block", a.get("block"));
	}
}
