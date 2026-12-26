package sers.model;

/** A student in a class, with their year level and block in that semester. The grade is null until it is in. */
public record ClassMember(int enrolledCourseID, Student student, String yearLevel, String block, String status, String grade) {

	/** "Passed", "Failed", "Incomplete", "Asked to drop" or "No grade yet" */
	public String result() {
		return EnrolledCourse.DROP_REQUEST.equals(status) ? "Asked to drop" : Grades.result(grade);
	}
}
