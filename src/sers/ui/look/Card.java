package sers.ui.look;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;

import javax.swing.JPanel;

/** A white box with round corners and a thin line around it. */
public class Card extends JPanel {

	public Card(LayoutManager layout) {
		super(layout);
		setOpaque(false);
	}

	/** A card with the parts below each other. */
	public static Card down(int gap, java.awt.Component... parts) {
		JPanel stack = Stack.down(gap, parts);
		Card card = new Card(new java.awt.BorderLayout());
		card.add(stack);
		card.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 20, 20, 20));
		return card;
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = Theme.smooth(g);
		g2.setColor(Color.WHITE);
		g2.fill(Theme.round(this, .5f));
		g2.dispose();
	}

	/** Cuts the corners of lists that fill the card, then draws the line on top. */
	@Override
	protected void paintChildren(Graphics g) {
		super.paintChildren(g);
		Graphics2D g2 = Theme.smooth(g);
		Area corners = new Area(new Rectangle2D.Float(0, 0, getWidth(), getHeight()));
		corners.subtract(new Area(Theme.round(this, 0)));
		g2.setColor(Theme.GROUND);
		g2.fill(corners);
		g2.setColor(Theme.LINE);
		g2.draw(Theme.round(this, .5f));
		g2.dispose();
	}
}
