package sers.model;

/** What a list is narrowed down to. Null means "all". */
public record Filter(String program, String yearLevel, String semester, String type) {
}
