package sers.ui.look;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.BorderFactory;
import javax.swing.JTextArea;

/** A text field for a few sentences. */
public final class NoteBox extends JTextArea implements Input {

	private boolean wrong;

	public NoteBox(int width, int height) {
		setFont(Theme.text(15));
		setForeground(Theme.TEXT);
		setOpaque(false);
		setLineWrap(true);
		setWrapStyleWord(true);
		setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
		setPreferredSize(new Dimension(width, height));
		setSelectionColor(Theme.CHOSEN);
		setSelectedTextColor(Theme.TEXT);
		Theme.tabLeaves(this);
		addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent e) {
				repaint(); // the edge is thicker while typing
			}

			@Override
			public void focusLost(FocusEvent e) {
				repaint();
			}
		});
	}

	@Override
	public void setWrong(boolean wrong) {
		this.wrong = wrong;
		repaint();
	}

	@Override
	public void onChange(Runnable action) {
		Theme.onChange(this, action);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Theme.paintField(this, g, wrong);
		super.paintComponent(g);
	}
}
