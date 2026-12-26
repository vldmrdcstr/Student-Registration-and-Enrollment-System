package sers.ui.look;

/** Says in red what is wrong. It takes no space while everything is fine. */
public final class Problem extends Para {

	public Problem(int width) {
		super("", width, Theme.strong(14), Theme.BAD);
		setVisible(false);
	}

	public void say(String text) {
		setText(text);
		setVisible(true);
		revalidate();
	}

	public void clear() {
		setVisible(false);
	}
}
