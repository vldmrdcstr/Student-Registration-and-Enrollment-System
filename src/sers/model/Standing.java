package sers.model;

/** How a student stands with one course. */
public enum Standing {
	PASSED("passed"), CREDITED("credited"), FAILED("failed"), DROPPED("dropped"), INCOMPLETE("INC"),
	NO_GRADE("no grade yet"), NOT_TAKEN("not taken yet");

	private final String text;

	Standing(String text) {
		this.text = text;
	}

	@Override
	public String toString() {
		return text;
	}

	/** Good enough for the courses that need this one. */
	public boolean isDone() {
		return this == PASSED || this == CREDITED;
	}

	public boolean mustRetake() {
		return this == FAILED || this == DROPPED;
	}

	/** False if taking the course (again) makes no sense: it is passed, or its result is still open. */
	public boolean canTake() {
		return this != PASSED && this != INCOMPLETE && this != NO_GRADE;
	}
}
