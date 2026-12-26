package sers.model;

/** An enrollment with the student it belongs to, for the administrator's lists. */
public record EnrollmentRow(Enrollment enrollment, Student student, int paid, boolean returning) {
}
