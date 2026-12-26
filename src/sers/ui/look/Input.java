package sers.ui.look;

/** Something a user fills in, which can be marked in red. */
public interface Input {

	void setWrong(boolean wrong);

	/** Runs the action after every change. */
	void onChange(Runnable action);
}
