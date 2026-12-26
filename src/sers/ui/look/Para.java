package sers.ui.look;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.JTextArea;

/** Text that continues on the next line when it is wider than the given width. */
public final class Para extends JTextArea {

	private final int width;

	public Para(String text, int width, Font font, Color color) {
		super(text);
		this.width = width;
		setFont(font);
		setForeground(color);
		setOpaque(false);
		setEditable(false);
		setFocusable(false);
		setLineWrap(true);
		setWrapStyleWord(true);
		setBorder(null);
		addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent e) {
				if (getPreferredSize().height != getHeight()) {
					revalidate(); // another width needs another number of lines
				}
			}
		});
	}

	@Override
	public Dimension getPreferredSize() {
		int shown = getWidth() > 0 ? getWidth() : width;
		if (getWidth() == 0) {
			setSize(width, Short.MAX_VALUE); // the height depends on the width
		}
		return new Dimension(Math.min(shown, width), super.getPreferredSize().height);
	}
}
