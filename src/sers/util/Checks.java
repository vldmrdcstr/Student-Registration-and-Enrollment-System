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

	/** Age for a MM/dd/yyyy birthday, or -1 if it is not a real date or is in the future. */
	public static int age(String dateOfBirth) {
		try {
			LocalDate born = LocalDate.parse(dateOfBirth, DATE);
			return born.isAfter(LocalDate.now()) ? -1 : Period.between(born, LocalDate.now()).getYears();
		} catch (DateTimeParseException e) {
			return -1;
		}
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
