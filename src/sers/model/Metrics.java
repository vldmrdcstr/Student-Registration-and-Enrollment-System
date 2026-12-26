package sers.model;

import java.util.Map;

/** Dashboard counts, by program and by year level. */
public record Metrics(Map<String, Integer> applicationsByProgram, Map<String, Integer> enrolledByYear) {
}
