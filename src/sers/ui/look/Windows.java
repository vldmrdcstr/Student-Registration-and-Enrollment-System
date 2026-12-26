package sers.ui.look;

import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

import javax.swing.JFrame;

/** Opens the big windows: full screen at first, and any size the user likes after that. */
public final class Windows {

	private static final int WIDTH = 1024, HEIGHT = 700; // the smallest size everything fits in

	private Windows() {
	}

	/** The new window takes the place of the previous one, if there is one: same size, same monitor. */
	public static void open(JFrame window, JFrame previous) {
		Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
		window.setIconImage(Picture.icon());
		window.setMinimumSize(new Dimension(Math.min(WIDTH, screen.width), Math.min(HEIGHT, screen.height)));
		if (previous != null && previous.getExtendedState() == Frame.NORMAL) {
			window.setBounds(previous.getBounds());
		} else {
			window.setSize(Math.min(1366, screen.width * 9 / 10), Math.min(820, screen.height * 9 / 10));
			window.setLocationRelativeTo(previous);
			window.setExtendedState(Frame.MAXIMIZED_BOTH);
		}
		window.setVisible(true);
		if (previous != null) {
			previous.dispose();
		}
	}
}
