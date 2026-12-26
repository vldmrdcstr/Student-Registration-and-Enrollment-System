package sers.model;

/** One semester of one school year, such as "1st Semester, 2024-2025". */
public record Term(String schoolYear, String semester) implements Comparable<Term> {

	public static final String FIRST = "1st Semester";
	public static final String SECOND = "2nd Semester";

	/** True for "2024-2025", but not for "2024-2026" or "24-25". */
	public static boolean isSchoolYear(String text) {
		return text.matches("\\d{4}-\\d{4}")
				&& Integer.parseInt(text.substring(5)) == Integer.parseInt(text.substring(0, 4)) + 1;
	}

	@Override
	public int compareTo(Term other) {
		int years = schoolYear.compareTo(other.schoolYear);
		return years != 0 ? years : semester.compareTo(other.semester);
	}

	@Override
	public String toString() {
		return semester + ", " + schoolYear;
	}
}
