package sers.model;

/** The semester a returning student can enroll in now, and their year level in it. */
public record NextTerm(Term term, String program, String yearLevel, String type) {
}
