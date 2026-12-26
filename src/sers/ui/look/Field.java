package sers.ui.look;

import java.awt.GridLayout;
import java.awt.Rectangle;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A name, something to fill in, and a line below it: a hint, or in red what is wrong. */
public final class Field extends JPanel {

	private static final int WIDTH = 200; // only until the window says how wide it really is

	private final Input input;
	private final String hint;
	private final Para below;

	/** The input has to be a component such as a TextBox. The hint may be empty. */
	public Field(String name, Input input, String hint) {
		super(Stack.layout(true, 4)); // each part keeps its own height, also next to a field with a longer message
		this.input = input;
		this.hint = hint.isEmpty() ? " " : hint; // keeps the space, so nothing moves when there is a problem
		setOpaque(false);
		JComponent box = (JComponent) input;
		JLabel label = Theme.label(name, Theme.strong(15), Theme.TEXT);
		label.setLabelFor(box);
		below = new Para(this.hint, WIDTH, Theme.text(13), Theme.MUTED);
		add(label);
		add(box);
		add(below);
		input.onChange(() -> wrong(null));
	}

	/** Null means nothing is wrong. */
	public void wrong(String problem) {
		String text = problem == null ? hint : problem;
		input.setWrong(problem != null);
		if (!below.getText().equals(text)) {
			below.setText(text);
			below.setForeground(problem == null ? Theme.MUTED : Theme.BAD);
			below.revalidate();
		}
	}

	/** Puts the cursor in it, and scrolls to it. */
	public void focus() {
		((JComponent) input).requestFocusInWindow();
		scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight()));
	}

	/** Fields next to each other, all as wide as each other. */
	public static JPanel row(JComponent... fields) {
		JPanel row = new JPanel(new GridLayout(1, 0, 18, 0));
		row.setOpaque(false);
		for (JComponent field : fields) {
			row.add(field);
		}
		return row;
	}
}
