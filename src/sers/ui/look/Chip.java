package sers.ui.look;

import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

/** A few words on a round coloured background, such as "Enrollment open". */
public final class Chip extends JLabel {

	private boolean good;

	public Chip() {
		setFont(Theme.strong(14));
		setBorder(BorderFactory.createEmptyBorder(3, 11, 4, 11));
	}

	public void set(String text, boolean good) {
		this.good = good;
		setText(text);
		setForeground(good ? Theme.INFO_TEXT : Theme.DARK);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = Theme.smooth(g);
		g2.setColor(good ? Theme.INFO : Theme.CHOSEN);
		g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
		g2.dispose();
		super.paintComponent(g);
	}
}
