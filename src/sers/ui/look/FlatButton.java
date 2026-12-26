package sers.ui.look;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;

import javax.swing.JButton;
import javax.swing.Timer;

/** The buttons of the new screens. While something slow runs they can show a turning circle. */
public final class FlatButton extends JButton {

	/** MAIN is the one important button, GOLD is for new students, LINK looks like underlined text. */
	public enum Kind {
		MAIN, GOLD, PLAIN, DANGER, LINK
	}

	private static final int CIRCLE = 16;

	private final Kind kind;
	private final Timer turning = new Timer(40, e -> repaint());
	private String usualText;

	public FlatButton(String text, Kind kind, Runnable action) {
		super(text);
		this.kind = kind;
		setFont(kind == Kind.LINK ? Theme.strong(14) : Theme.strong(15));
		setForeground(switch (kind) {
		case MAIN -> Color.WHITE;
		case GOLD -> Theme.DARK;
		case DANGER -> Theme.BAD;
		default -> Theme.BROWN;
		});
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setRolloverEnabled(true);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		Theme.trackFocus(this);
		addActionListener(e -> action.run());
	}

	/** Shows this text and a turning circle, and cannot be pressed until ready() is called. */
	public void busy(String text) {
		if (usualText == null) {
			usualText = getText();
		}
		setText(text);
		setEnabled(false);
		turning.start();
	}

	public void ready() {
		turning.stop();
		if (usualText != null) {
			setText(usualText);
			usualText = null;
		}
		setEnabled(true);
	}

	private boolean isBusy() {
		return usualText != null;
	}

	@Override
	public Dimension getPreferredSize() {
		if (isPreferredSizeSet()) {
			return super.getPreferredSize();
		}
		int text = getFontMetrics(getFont()).stringWidth(getText());
		return kind == Kind.LINK ? new Dimension(text + 4, 28) : new Dimension(text + 36, Theme.CONTROL);
	}

	@Override
	public Dimension getMinimumSize() {
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = Theme.smooth(g);
		boolean hover = isEnabled() && getModel().isRollover();
		boolean off = !isEnabled() && !isBusy();
		if (kind != Kind.LINK) {
			g2.setColor(off ? Theme.SOFT_LINE : switch (kind) {
			case MAIN -> hover ? Theme.BROWN_HOVER : Theme.BROWN;
			case GOLD -> hover ? Theme.GOLD_HOVER : Theme.GOLD;
			default -> hover ? Theme.HOVER : Color.WHITE;
			});
			g2.fill(Theme.round(this, .5f));
			if (!off && (kind == Kind.PLAIN || kind == Kind.DANGER)) {
				g2.setColor(kind == Kind.PLAIN ? Theme.EDGE : Theme.BAD);
				g2.draw(Theme.round(this, .5f));
			}
		}
		paintText(g2, hover);
		Theme.paintRing(this, g2);
		g2.dispose();
	}

	private void paintText(Graphics2D g2, boolean hover) {
		FontMetrics fm = g2.getFontMetrics(getFont());
		int circle = isBusy() ? CIRCLE + 10 : 0;
		String text = Theme.clip(getText(), fm, getWidth() - circle - (kind == Kind.LINK ? 0 : 12));
		int width = fm.stringWidth(text);
		int x = kind == Kind.LINK ? 2 : (getWidth() - width - circle) / 2;
		int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
		g2.setFont(getFont());
		g2.setColor(!isEnabled() && !isBusy() ? Theme.MUTED : kind == Kind.LINK && hover ? Theme.BROWN_HOVER : getForeground());
		if (isBusy()) {
			g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			double angle = -(System.currentTimeMillis() % 900) / 900.0 * 360;
			g2.draw(new Arc2D.Double(x, (getHeight() - CIRCLE) / 2.0, CIRCLE, CIRCLE, angle, 270, Arc2D.OPEN));
		}
		g2.drawString(text, x + circle, y);
		if (kind == Kind.LINK) {
			g2.setStroke(new BasicStroke(1));
			g2.drawLine(x, y + 2, x + width, y + 2);
		}
	}
}
