package sers.model;

public record Refund(int enrollmentID, Student student, Term term, String status, int amount) {
}
