package sers.model;

/** What one enrollment costs and what was paid for it. */
public record Balance(int charges, int paid) {

	/** Still owed, or 0. */
	public int due() {
		return Math.max(0, charges - paid);
	}

	/** Paid too much, or 0. */
	public int refund() {
		return Math.max(0, paid - charges);
	}
}
