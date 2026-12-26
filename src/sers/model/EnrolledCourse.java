package sers.model;

/** A course on a student's list. The fee is the price when they enrolled. */
public record EnrolledCourse(int id, Course course, int fee, String status, String dropReason) {

	public static final String ACTIVE = "Active";
	public static final String DROP_REQUEST = "Drop Request";
	public static final String DROPPED = "Dropped";

	public boolean isDropped() {
		return DROPPED.equals(status);
	}
}
