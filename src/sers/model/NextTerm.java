package sers.model;

/**
 * The semester a returning student can enroll in now, and their year level in it. "whyIrregular" says why they
 * cannot join a regular block, or is null if they can.
 */
public record NextTerm(Term term, String program, String yearLevel, String type, String whyIrregular) {
}
