package sers.util;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Checks what people type into the forms. */
public final class Checks {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MM/dd/uuuu")
			.withResolverStyle(ResolverStyle.STRICT);

	private Checks() {
	}

	public static boolean isEmail(String text) {
		return text.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
	}

	/** 7 to 15 digits. Spaces, dashes, brackets and a leading + are fine. */
	public static boolean isPhone(String text) {
		return text.matches("\\+?[0-9 ()-]+") && text.replaceAll("\\D", "").matches("\\d{7,15}");
	}

	/** The date for "MM/dd/yyyy" text, or null if it is not a real date. */
	public static LocalDate date(String text) {
		try {
			return LocalDate.parse(text.trim(), DATE);
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/** The date as "MM/dd/yyyy", or "" for null. */
	public static String text(LocalDate date) {
		return date == null ? "" : DATE.format(date);
	}

	/** Age for a MM/dd/yyyy birthday, or -1 if it is not a real date or is in the future. */
	public static int age(String dateOfBirth) {
		LocalDate born = date(dateOfBirth);
		return born == null || born.isAfter(LocalDate.now()) ? -1 : Period.between(born, LocalDate.now()).getYears();
	}

	/** The typed whole number, or -1 if it is not one (or is too large). */
	public static int amount(String text) {
		try {
			return Integer.parseInt(text.trim());
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	public static boolean anyBlank(String... texts) {
		for (String text : texts) {
			if (text == null || text.isBlank()) {
				return true;
			}
		}
		return false;
	}
}
