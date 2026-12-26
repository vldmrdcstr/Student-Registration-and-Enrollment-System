package sers.model;

public record DropRequest(int enrolledCourseID, Student student, Course course, String reason) {
}
