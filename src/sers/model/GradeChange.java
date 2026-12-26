package sers.model;

/** A grade to save. "before" is what the screen showed, so nobody overwrites a grade they have not seen. Null means no grade. */
public record GradeChange(int enrolledCourseID, String before, String after) {
}
