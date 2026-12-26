package sers.ui.look;

import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.BorderFactory;
import javax.swing.JPasswordField;

/** A password field that looks like a TextBox. */
public final class PasswordBox extends JPasswordField {

	private final char dot;
	private boolean wrong;

	public PasswordBox() {
		setFont(Theme.text(15));
		setForeground(Theme.TEXT);
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
		setPreferredSize(new Dimension(200, Theme.CONTROL));
		setSelectionColor(Theme.CHOSEN);
		setSelectedTextColor(Theme.TEXT);
		dot = getEchoChar();
	}

	public void setWrong(boolean wrong) {
		this.wrong = wrong;
		repaint();
	}

	/** Shows the letters instead of dots. */
	public void reveal(boolean show) {
		setEchoChar(show ? (char) 0 : dot);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Theme.paintField(this, g, wrong);
		super.paintComponent(g);
	}
}
