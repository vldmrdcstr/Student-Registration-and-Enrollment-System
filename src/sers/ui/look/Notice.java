package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** A line at the top of a page that says what just happened, sometimes with a button to undo it. */
public final class Notice extends JPanel {

	private final JLabel text = Theme.label("", Theme.strong(15), Theme.INFO_TEXT);
	private Runnable undo;
	private final FlatButton button = new FlatButton("Undo", FlatButton.Kind.LINK, () -> {
		Runnable action = undo;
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
	public void say(String message, Runnable undoAction) {
		text.setText(message);
		undo = undoAction;
		button.setVisible(undoAction != null);
		setVisible(true);
	}

	public void clear() {
		undo = null;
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
