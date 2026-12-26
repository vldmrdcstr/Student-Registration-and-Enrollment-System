package sers.model;

import java.util.List;

/** The grading scale: 1.00 is the highest, 3.00 the lowest passing grade, and 5.00 is failed. */
public final class Grades {

	public static final String FAILED = "5.00";
	public static final String INCOMPLETE = "INC";
	public static final List<String> ALL = List.of("1.00", "1.25", "1.50", "1.75", "2.00", "2.25", "2.50", "2.75", "3.00",
			FAILED, INCOMPLETE);

	private Grades() {
	}

	public static boolean isPassed(String grade) {
		return grade != null && !grade.equals(FAILED) && !grade.equals(INCOMPLETE);
	}

	/** "Passed", "Failed", "Incomplete" or "No grade yet" */
	public static String result(String grade) {
		return grade == null ? "No grade yet" : grade.equals(INCOMPLETE) ? "Incomplete" : isPassed(grade) ? "Passed" : "Failed";
	}

	/** The average weighted by units, such as "1.85". Courses without a number are left out; "-" if there are none. */
	public static String average(List<EnrolledCourse> courses) {
		double points = 0;
		int units = 0;
		for (EnrolledCourse c : courses) {
			if (!c.isDropped() && c.grade() != null && !c.grade().equals(INCOMPLETE)) {
				points += Double.parseDouble(c.grade()) * c.course().units();
				units += c.course().units();
			}
		}
		return units == 0 ? "-" : String.format(java.util.Locale.ENGLISH, "%.2f", points / units);
	}
}
