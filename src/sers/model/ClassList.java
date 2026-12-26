package sers.model;

/** A course with students in one semester, and how many of them have a grade. */
public record ClassList(Term term, Course course, int students, int graded) {

	public boolean isGraded() {
		return graded == students;
	}
}
