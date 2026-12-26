package sers.model;

/** An enrollment with the student it belongs to, for the administrator's lists. */
public record EnrollmentRow(Enrollment enrollment, Student student, Balance balance, boolean returning) {
}
