package sers.model;

/** One student in one semester. */
public record Enrollment(int id, int applicantID, Term term, String program, String yearLevel, String type,
		String block, String status, String note) {

	public static final String PENDING = "Pending";
	/** Accepted, but the administrator still has to add an irregular student's courses. */
	public static final String COURSE_PENDING = "Course Pending";
	public static final String ENROLLED = "Enrolled";
	public static final String REJECTED = "Rejected";

	public static final String REGULAR = "Regular";
	public static final String IRREGULAR = "Irregular";

	public boolean isEnrolled() {
		return status.equals(ENROLLED);
	}

	public boolean isRejected() {
		return status.equals(REJECTED);
	}

	public boolean isWaiting() {
		return status.equals(PENDING) || status.equals(COURSE_PENDING);
	}

	public boolean isRegular() {
		return type.equals(REGULAR);
	}
}
