package sers.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import sers.util.Names;

/**
 * A course and its class schedule. "taken" is how many students have a seat this school year. "teacherID" is the
 * instructor's account, or null if there is none; "instructor" is always the name to show.
 */
public record Course(int id, String program, String code, String name, String semester, String yearLevel,
		String instructor, int units, String day, String time, String room, int fee, int slots, boolean offered,
		int taken, Integer teacherID) {

	public static final String TO_BE_ANNOUNCED = "To be announced";

	public String schedule() {
		return day + " - (" + time + " " + room + ")";
	}

	public TimeSlot timeSlot() {
		return TimeSlot.parse(day, time);
	}

	/** Compares the accounts, or the names if one of the two has no account. */
	public boolean sameInstructor(Course other) {
		if (teacherID != null && other.teacherID != null) {
			return teacherID.equals(other.teacherID);
		}
		return instructor.equalsIgnoreCase(other.instructor) && !instructor.equals(TO_BE_ANNOUNCED);
	}

	public boolean isFull() {
		return taken >= slots;
	}

	/** Each course code once, where the program first offers it. Closed courses only count if nothing else has that code. */
	public static Map<String, Course> firstOffered(List<Course> program) {
		Map<String, Course> first = new LinkedHashMap<>();
		for (Course course : program) {
			first.merge(course.code(), course, (a, b) -> a.offered() != b.offered() ? (a.offered() ? a : b)
					: b.position() < a.position() ? b : a);
		}
		return first;
	}

	/** Where the course comes in the program. See Names.position. */
	public int position() {
		return Names.position(yearLevel, semester);
	}

	/** "6 / 40" */
	public String seats() {
		return taken + " / " + slots;
	}
}
