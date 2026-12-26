package sers.service;

/** Something the enrollment rules do not allow. The message is written for the user and shown as it is. */
public class RuleException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RuleException(String message) {
		super(message);
	}
}
