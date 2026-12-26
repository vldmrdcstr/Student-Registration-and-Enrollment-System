package sers.model;

import java.util.List;

/** A student's courses and grades in one semester. */
public record TermGrades(Enrollment enrollment, List<EnrolledCourse> courses) {

	public Term term() {
		return enrollment.term();
	}

	/** False as long as there is nothing to print. */
	public boolean hasGrades() {
		return courses.stream().anyMatch(c -> c.grade() != null);
	}

	/** False while a grade is still missing, so the average can change. */
	public boolean isComplete() {
		return courses.stream().allMatch(c -> c.isDropped() || c.grade() != null);
	}
}
