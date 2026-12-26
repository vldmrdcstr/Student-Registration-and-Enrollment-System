package sers.util;

import java.util.List;
import java.util.Locale;

/** Formats names, programs, year levels, blocks and amounts the same way on every screen. */
public final class Names {

	public static final List<String> YEAR_LEVELS = List.of("1st Year (Freshman)", "2nd Year (Sophomore)",
			"3rd Year (Junior)", "4th Year (Senior)");

	public static final List<String> PROGRAMS = List.of("Bachelor of Science in Information Technology",
			"Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering");

	private Names() {
	}

	/** "Php 1,500" */
	public static String money(int amount) {
		return String.format(Locale.ENGLISH, "Php %,d", amount);
	}

	/** "1 course" or "3 courses" */
	public static String count(int number, String one, String many) {
		return number + " " + (number == 1 ? one : many);
	}

	/** "Bachelor of Science in Information Technology" becomes "Information Technology". */
	public static String shortProgram(String program) {
		return program.replace("Bachelor of Science in ", "");
	}

	/** "IT", "CS" or "CpE", for narrow columns. */
	public static String programCode(String program) {
		return switch (shortProgram(program)) {
		case "Information Technology" -> "IT";
		case "Computer Science" -> "CS";
		case "Computer Engineering" -> "CpE";
		default -> shortProgram(program);
		};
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

	/** 0 for the 1st semester of 1st year, 1 for the 2nd semester, 2 for the 1st semester of 2nd year, and so on. */
	public static int position(String yearLevel, String semester) {
		return (yearLevel.charAt(0) - '1') * 2 + (semester.startsWith("2") ? 1 : 0);
	}

	/** "BS in Information Technology - 1st Year" */
	public static String programYear(String program, String yearLevel) {
		return program.replace("Bachelor of Science", "BS") + " - " + shortYear(yearLevel);
	}

	/** The blocks a regular student can join, such as BSIT 1104 and BSIT 1105 for 1st year IT. */
	public static List<String> blocks(String program, String yearLevel) {
		String code = switch (program) {
		case "Bachelor of Science in Information Technology" -> "BSIT";
		case "Bachelor of Science in Computer Science" -> "BSCS";
		case "Bachelor of Science in Computer Engineering" -> "BSCpE";
		default -> null;
		};
		if (code == null || yearLevel.isEmpty()) {
			return List.of();
		}
		String prefix = code + " " + yearLevel.charAt(0);
		return List.of(prefix + "104", prefix + "105");
	}
}
