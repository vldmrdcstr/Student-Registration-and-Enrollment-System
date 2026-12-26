package sers.model;

/** How many things wait for the administrator: applications, irregular students without courses, classes without all grades... */
public record Waiting(int applicants, int irregular, int classes, int drops, int refunds) {
}
