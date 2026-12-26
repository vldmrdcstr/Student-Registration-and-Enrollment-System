package sers.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What a student has passed, failed or not taken yet, by course code, and what they can take next. */
public final class AcademicRecord {

	private final List<Course> program;
	private final Map<String, EnrolledCourse> results = new HashMap<>();
	private final Map<String, Course> firstOffered;
	private final Map<String, List<String>> needs;
	private final int creditedBefore;

	/**
	 * @param program every course of the student's program
	 * @param taken   the courses they took, oldest first
	 * @param needs   the prerequisites of the program: course code to the codes it needs
	 * @param entered the position of their first semester here. Courses from earlier years count as credited,
	 *                because students can enter in a higher year.
	 */
	public AcademicRecord(List<Course> program, List<EnrolledCourse> taken, Map<String, List<String>> needs, int entered) {
		this.program = program;
		this.needs = needs;
		this.creditedBefore = entered - entered % 2; // the start of that year
		this.firstOffered = Course.firstOffered(program);
		for (EnrolledCourse course : taken) { // a pass is kept forever; otherwise the last try counts
			results.merge(course.course().code(), course, (old, newer) -> old.isPassed() ? old : newer);
		}
	}

	public Standing standing(String code) {
		EnrolledCourse result = results.get(code);
		if (result == null) {
			Course course = firstOffered.get(code);
			return course != null && course.position() < creditedBefore ? Standing.CREDITED : Standing.NOT_TAKEN;
		}
		if (result.isDropped()) {
			return Standing.DROPPED;
		}
		if (result.grade() == null) {
			return Standing.NO_GRADE;
		}
		return result.isPassed() ? Standing.PASSED
				: result.grade().equals(Grades.INCOMPLETE) ? Standing.INCOMPLETE : Standing.FAILED;
	}

	/** Why the student cannot take this course, or null if they can. */
	public String problem(Course course) {
		Standing standing = standing(course.code());
		if (standing == Standing.PASSED) {
			return "already passed (" + results.get(course.code()).grade() + ")";
		}
		if (!standing.canTake()) {
			return "already taken, " + standing;
		}
		List<String> missing = needs.getOrDefault(course.code(), List.of()).stream().filter(code -> !standing(code).isDone()).toList();
		return missing.isEmpty() ? null : "needs " + describe(missing);
	}

	/** Offered courses the student still has to finish. */
	public List<String> unfinished() {
		return program.stream().filter(Course::offered).map(Course::code).distinct().filter(code -> !standing(code).isDone()).toList();
	}

	/** Offered courses the student failed or dropped, and has to take again. */
	public List<String> toRetake() {
		return unfinished().stream().filter(code -> standing(code).mustRetake()).toList();
	}

	/** Offered courses from earlier in the program that the student has not taken. */
	public List<String> skippedBefore(int position) {
		return unfinished().stream().filter(code -> standing(code) == Standing.NOT_TAKEN && firstOffered.get(code).position() < position).toList();
	}

	/** True if this course would bring the student further, and they can take it. */
	public boolean canProgressWith(Course course) {
		return !standing(course.code()).isDone() && problem(course) == null;
	}

	/** True if the student took courses of this year ("1st Year") here and has nothing left in it. */
	public boolean finishedYear(String yearLevel) {
		List<String> codes = program.stream().filter(c -> c.offered() && c.yearLevel().equals(yearLevel)).map(Course::code).distinct().toList();
		return codes.stream().allMatch(code -> standing(code).isDone())
				&& codes.stream().anyMatch(code -> standing(code) == Standing.PASSED);
	}

	/** "BSIT101 (failed), PE101 (INC)" */
	public String describe(List<String> codes) {
		return String.join(", ", codes.stream().map(code -> code + " (" + standing(code) + ")").toList());
	}
}
