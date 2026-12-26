package sers.ui.look;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.Icon;
import javax.swing.JCheckBox;

/** A check box in the style of the new screens. */
public final class TickBox extends JCheckBox implements Icon {

	private static final int SIZE = 20;

	public TickBox(String text, boolean ticked) {
		super(text, ticked);
		setFont(Theme.text(15));
		setForeground(Theme.TEXT);
		setOpaque(false);
		setFocusPainted(false);
		setIcon(this);
		setIconTextGap(10);
		Theme.trackFocus(this);
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		Graphics2D g2 = Theme.smooth(g);
		g2.translate(x, y);
		g2.setColor(isSelected() ? Theme.BROWN : Color.WHITE);
		g2.fillRoundRect(1, 1, SIZE - 2, SIZE - 2, 6, 6);
		g2.setColor(Boolean.TRUE.equals(getClientProperty("ring")) ? Theme.FOCUS : isSelected() ? Theme.BROWN : Theme.EDGE);
		g2.setStroke(new BasicStroke(Boolean.TRUE.equals(getClientProperty("ring")) ? 2.5f : 1));
		g2.drawRoundRect(1, 1, SIZE - 2, SIZE - 2, 6, 6);
		if (isSelected()) {
			g2.setColor(Color.WHITE);
			g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.drawPolyline(new int[] { 5, 9, 15 }, new int[] { 10, 14, 6 }, 3);
		}
		g2.dispose();
	}

	@Override
	public int getIconWidth() {
		return SIZE;
	}

	@Override
	public int getIconHeight() {
		return SIZE;
	}
}
