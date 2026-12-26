package sers.model;

/** A student in a class. The grade is null until it is in. */
public record ClassMember(int enrolledCourseID, Student student, String status, String grade) {
}
