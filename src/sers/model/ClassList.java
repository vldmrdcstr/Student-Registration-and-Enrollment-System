package sers.model;

/** A course with students in one semester, and how many of them have a grade. */
public record ClassList(Course course, int students, int graded) {

	@Override
	public String toString() {
		return course.code() + " " + course.name() + " - " + course.program().replace("Bachelor of Science in ", "BS ")
				+ " " + course.yearLevel() + " (" + graded + " of " + students + " graded)";
	}
}
