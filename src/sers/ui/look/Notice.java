package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A line at the top of a page that says what just happened, sometimes with a button to undo it or to do something next. */
public final class Notice extends JPanel {

	private final JLabel text = Theme.label("", Theme.strong(15), Theme.INFO_TEXT);
	private Runnable next;
	private final FlatButton button = new FlatButton("Undo", FlatButton.Kind.LINK, () -> {
		Runnable action = next;
		clear();
		if (action != null) {
			action.run();
		}
	});

	public Notice() {
		super(new BorderLayout(16, 0));
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(9, 16, 9, 16));
		add(text, BorderLayout.CENTER);
		add(button, BorderLayout.EAST);
		clear();
	}

	/** Undo may be null. */
	public void say(String message, Runnable undo) {
		say(message, "Undo", undo);
	}

	/** The button does the action, which may be null. */
	public void say(String message, String name, Runnable action) {
		text.setText(message);
		next = action;
		button.setText(name);
		button.setVisible(action != null);
		setVisible(true);
	}

	public void clear() {
		next = null;
		setVisible(false);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = Theme.smooth(g);
		g2.setColor(Theme.INFO);
		g2.fill(Theme.round(this, 0));
		g2.dispose();
	}
}
