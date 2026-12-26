package sers.ui.look;

import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JTextField;

/** Looks like a label, but the text can be selected and copied. For usernames and passwords. */
public final class CopyText extends JTextField {

	public CopyText(String text) {
		super(text);
		setEditable(false);
		setOpaque(false);
		setBorder(BorderFactory.createEmptyBorder());
		setFont(new Font(Font.MONOSPACED, Font.BOLD, 22)); // so 1, l and I look different
		setForeground(Theme.BROWN);
	}
}
