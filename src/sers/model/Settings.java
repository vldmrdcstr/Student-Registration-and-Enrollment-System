package sers.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The semester students can enroll in now, and its rules. A null date means "no limit". */
public record Settings(Term term, LocalDate opens, LocalDate closes, LocalDate dropUntil, int maxUnits) {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);

	/** "June 5, 2026", or empty if there is no limit. */
	public static String day(LocalDate date) {
		return date == null ? "" : DATE.format(date);
	}

	/** Why nobody can enroll on this day, or null if enrollment is open. */
	public String closedReason(LocalDate day) {
		if (opens != null && day.isBefore(opens)) {
			return "Enrollment for the " + term + " opens on " + DATE.format(opens) + ".";
		}
		if (closes != null && day.isAfter(closes)) {
			return "Enrollment for the " + term + " closed on " + DATE.format(closes) + ".";
		}
		return null;
	}

	/** The last day to drop applies to the current semester. Earlier semesters are over. */
	public String cannotDropReason(Term enrolledIn, LocalDate day) {
		if (enrolledIn.compareTo(term) < 0) {
			return "The " + enrolledIn + " is over, so its courses can no longer be dropped.";
		}
		if (dropUntil != null && day.isAfter(dropUntil)) {
			return "The last day to drop a course was " + DATE.format(dropUntil) + ".";
		}
		return null;
	}
}
