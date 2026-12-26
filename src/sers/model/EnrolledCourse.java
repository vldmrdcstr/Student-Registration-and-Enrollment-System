package sers.model;

/** A course on a student's list. The fee is the price when they enrolled. The grade is null until it is in. */
public record EnrolledCourse(int id, Course course, int fee, String status, String dropReason, String grade) {

	public static final String ACTIVE = "Active";
	public static final String DROP_REQUEST = "Drop Request";
	public static final String DROPPED = "Dropped";

	public boolean isDropped() {
		return DROPPED.equals(status);
	}

	public boolean isPassed() {
		return !isDropped() && Grades.isPassed(grade);
	}

	/** "Passed", "Failed", "Incomplete", "Dropped" or "No grade yet" */
	public String result() {
		if (isDropped()) {
			return "Dropped";
		}
		return grade == null ? "No grade yet" : Grades.INCOMPLETE.equals(grade) ? "Incomplete" : isPassed() ? "Passed" : "Failed";
	}
}
