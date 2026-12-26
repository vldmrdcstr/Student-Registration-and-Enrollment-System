package sers.model;

/** A course an irregular student might take. "problem" says why they cannot, or is null if they can. */
public record CourseChoice(Course course, String problem) {
}
