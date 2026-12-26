package sers.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** When a class meets. Understands "08:00 AM - 10:00 AM" and also "1:00pm - 4:00pm". */
public record TimeSlot(String day, LocalTime start, LocalTime end) {

	private static final DateTimeFormatter READ = DateTimeFormatter.ofPattern("h:mma", Locale.ENGLISH);
	private static final DateTimeFormatter WRITE = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

	/** Returns null if the text is not a time range, or ends before it starts. */
	public static TimeSlot parse(String day, String text) {
		String[] parts = text == null ? new String[0] : text.toUpperCase(Locale.ENGLISH).replaceAll("\\s", "").split("-");
		if (parts.length != 2) {
			return null;
		}
		try {
			LocalTime start = LocalTime.parse(parts[0], READ);
			LocalTime end = LocalTime.parse(parts[1], READ);
			return start.isBefore(end) ? new TimeSlot(day, start, end) : null;
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/** A class that starts exactly when another ends does not overlap it. */
	public boolean overlaps(TimeSlot other) {
		return other != null && day.equals(other.day) && start.isBefore(other.end) && other.start.isBefore(end);
	}

	/** "08:00 AM - 10:00 AM" */
	public String time() {
		return WRITE.format(start) + " - " + WRITE.format(end);
	}
}
