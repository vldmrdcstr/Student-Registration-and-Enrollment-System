package sers.util;

/** Formats names, programs and year levels the same way on every screen. */
public final class Names {

	/** SQL that gives "Reyes, Ana C." and copes with a missing middle name. */
	public static final String SQL_LAST_FIRST = "CONCAT(lname, ', ', fname, "
			+ "CASE WHEN COALESCE(mname, '') = '' THEN '' ELSE CONCAT(' ', LEFT(mname, 1), '.') END)";

	private Names() {
	}

	/** "Reyes, Ana C." */
	public static String lastFirst(String last, String first, String middle) {
		return last + ", " + first + initial(middle);
	}

	/** "Ana C. Reyes" */
	public static String firstLast(String first, String middle, String last) {
		return first + initial(middle) + " " + last;
	}

	private static String initial(String middle) {
		return middle == null || middle.isBlank() ? "" : " " + middle.trim().charAt(0) + ".";
	}

	/** "1st Year (Freshman)" becomes "1st Year", which is how courses store it. */
	public static String shortYear(String yearLevel) {
		int bracket = yearLevel.indexOf(" (");
		return bracket < 0 ? yearLevel : yearLevel.substring(0, bracket);
	}

	/** "BS in Information Technology - 1st Year" */
	public static String programYear(String program, String yearLevel) {
		return program.replace("Bachelor of Science", "BS") + " - " + shortYear(yearLevel);
	}
}
