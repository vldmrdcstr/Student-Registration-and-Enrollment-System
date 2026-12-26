package sers.model;

import java.time.LocalDateTime;

/** Money received, or given back if the amount is negative. The date is null for old payments. */
public record Payment(Term term, int amount, String method, LocalDateTime paidOn) {
}
