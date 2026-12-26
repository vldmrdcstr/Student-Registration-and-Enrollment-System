package sers.model;

import java.util.List;

/** A student's courses and grades in one semester. */
public record TermGrades(Term term, List<EnrolledCourse> courses) {
}
