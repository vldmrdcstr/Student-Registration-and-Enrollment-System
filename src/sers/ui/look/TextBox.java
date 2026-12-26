package sers.ui.look;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** A text field that can show a hint while it is empty, and a red edge when something is wrong. */
public final class TextBox extends JTextField {

	private final String hint;
	private boolean wrong;

	public TextBox(String hint) {
		this.hint = hint;
		setFont(Theme.text(15));
		setForeground(Theme.TEXT);
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
		setPreferredSize(new Dimension(200, Theme.CONTROL));
		setSelectionColor(Theme.CHOSEN);
		setSelectedTextColor(Theme.TEXT);
		if (!hint.isEmpty()) {
			getAccessibleContext().setAccessibleName(hint);
		}
	}

	public void setWrong(boolean wrong) {
		this.wrong = wrong;
		repaint();
	}

	/** Runs the action after every change of the text. */
	public void onChange(Runnable action) {
		getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				action.run();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				action.run();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				action.run();
			}
		});
	}

	@Override
	protected void paintComponent(Graphics g) {
		Theme.paintField(this, g, wrong);
		super.paintComponent(g);
		if (getText().isEmpty() && !hint.isEmpty()) {
			Graphics2D g2 = Theme.smooth(g);
			g2.setFont(getFont());
			g2.setColor(Theme.MUTED);
			var fm = g2.getFontMetrics();
			g2.drawString(Theme.clip(hint, fm, getWidth() - 24), 12, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
			g2.dispose();
		}
	}
}
