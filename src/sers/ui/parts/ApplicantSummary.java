package sers.ui.parts;

import sers.util.Names;

import java.util.Map;

/** Builds the applicant details page shown to the student before submitting and to the admin on View. */
public final class ApplicantSummary {

	private static final String INDENT = "&nbsp;&nbsp;&nbsp;&nbsp;";
	private static final String LINE = "<p>-------------------------------------------------------------------------------------------------------</p>";

	private ApplicantSummary() {
	}

	/** The map uses the column names of the Applicants table, in lower case. */
	public static String toHtml(Map<String, String> a, int fontSize) {
		return "<html><head><style> body { font-size: " + fontSize + "px; }</style></head><body>"
				+ LINE + heading("PERSONAL INFORMATION")
				+ row("Name", Names.lastFirst(a.get("lname"), a.get("fname"), a.get("mname")))
				+ row("Date of Birth", a.get("dob"))
				+ row("Age", a.get("age"))
				+ row("Gender", a.get("gender"))
				+ row("Nationality", a.get("nationality"))
				+ row("Permanent Address", a.get("permadd"))
				+ row("Current Address", a.get("curradd"))
				+ row("Email", a.get("email"))
				+ row("Phone Number", a.get("phone"))
				+ LINE + heading("GUARDIAN/PARENT INFORMATION")
				+ row("Father", a.get("father"))
				+ row("Mother", a.get("mother"))
				+ row("Guardian", a.get("guardian"))
				+ row("Relationship to Student", a.get("relationship"))
				+ row("Phone Number", a.get("parphone"))
				+ LINE + heading("PREVIOUS SCHOOL INFORMATION")
				+ row("School Name", a.get("prevschool"))
				+ row("Academic Strand/Program Taken", a.get("strand_prog"))
				+ row("School Address", a.get("schadd"))
				+ row("School Email", a.get("schemail"))
				+ row("Telephone Number", a.get("schphone"))
				+ LINE + heading("REGISTRATION INFORMATION")
				+ row("Program", a.get("program"))
				+ row("Year Level", a.get("yearlvl"))
				+ row("Semester", a.get("semester") + ", " + a.get("schoolyear"))
				+ row("Student Type", a.get("type"))
				+ row("Block", a.get("block"))
				+ LINE + "</body></html>";
	}

	private static String heading(String text) {
		return "<b>" + INDENT + text + "</b><br>";
	}

	private static String row(String label, String value) {
		return "<b>" + INDENT + INDENT + label + ":</b> " + escape(value) + "<br>";
	}

	/** Shows typed text as text, even if it contains HTML such as &lt;b&gt;. */
	private static String escape(String text) {
		return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
