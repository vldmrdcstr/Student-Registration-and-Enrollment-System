package sers.model;

/** A student in a class, with their year level and block in that semester. The grade is null until it is in. */
public record ClassMember(int enrolledCourseID, Student student, String yearLevel, String block, String status, String grade) {
}
