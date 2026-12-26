package sers.ui.look;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.Locale;
import java.util.Scanner;

import javax.swing.Icon;

/**
 * Small line drawings for the menu, in the colour of the text next to them. Each one is drawn on a 24 by 24 grid:
 * M moves the pen, L draws a line, C a curve, O a circle (middle and radius), and Z closes the shape.
 */
public enum LineIcon implements Icon {

	HOME("M 3 11 L 12 3 L 21 11 M 6 9 L 6 20 L 18 20 L 18 9"),
	PEOPLE("O 9 8 4 M 2 21 C 2 17 5 14 9 14 C 13 14 16 17 16 21 M 17 5 C 20 6 20 11 17 12 M 19 14 C 21 15 22 18 22 21"),
	CHECKLIST("M 4 6 L 13 6 M 4 12 L 13 12 M 4 18 L 10 18 M 16 15 L 18 17 L 22 12"),
	CAP("M 2 9 L 12 4 L 22 9 L 12 14 Z M 6 11 L 6 16 C 9 19 15 19 18 16 L 18 11"),
	MINUS("O 12 12 9 M 8 12 L 16 12"),
	BOOK("M 12 6 C 11 5 9 4 7 4 L 3 4 L 3 18 L 7 18 C 9 18 11 19 12 20 C 13 19 15 18 17 18 L 21 18 L 21 4 L 17 4 C 15 4 13 5 12 6 L 12 20"),
	BOARD("M 3 4 L 21 4 L 21 15 L 3 15 Z M 12 15 L 12 20 M 8 20 L 16 20 M 7 8 L 15 8 M 7 11 L 12 11"),
	PAPER("M 5 3 L 19 3 L 19 21 L 5 21 Z M 9 8 L 15 8 M 9 12 L 15 12 M 9 16 L 12 16"),
	MONEY("M 3 6 L 21 6 L 21 18 L 3 18 Z O 12 12 3"),
	CLOCK("O 12 12 9 M 12 7 L 12 12 L 16 14"),
	SLIDERS("M 4 7 L 14 7 M 18 7 L 20 7 M 4 17 L 6 17 M 10 17 L 20 17 O 16 7 2 O 8 17 2"),
	RIBBON("M 5 3 L 19 3 L 19 15 L 5 15 Z M 9 7 L 15 7 M 9 11 L 13 11 M 9 15 L 9 21 L 12 19 L 15 21 L 15 15"),
	PERSON("O 12 8 4 M 4 21 C 4 16 8 14 12 14 C 16 14 20 16 20 21"),
	QUESTION("O 12 12 9 M 9 10 C 9 6 15 6 15 10 C 15 12 12 12 12 14 M 12 17 L 12 17.2"),
	LEAVE("M 10 4 L 4 4 L 4 20 L 10 20 M 9 12 L 21 12 M 17 8 L 21 12 L 17 16");

	private static final int SIZE = 20;

	private final Path2D shape = new Path2D.Double();

	LineIcon(String drawing) {
		try (Scanner in = new Scanner(drawing).useLocale(Locale.ENGLISH)) {
			while (in.hasNext()) {
				switch (in.next()) {
				case "M" -> shape.moveTo(in.nextDouble(), in.nextDouble());
				case "L" -> shape.lineTo(in.nextDouble(), in.nextDouble());
				case "C" -> shape.curveTo(in.nextDouble(), in.nextDouble(), in.nextDouble(), in.nextDouble(), in.nextDouble(),
						in.nextDouble());
				case "O" -> {
					double x = in.nextDouble(), y = in.nextDouble(), r = in.nextDouble();
					shape.append(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r), false);
				}
				default -> shape.closePath();
				}
			}
		}
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y) {
		Graphics2D g2 = Theme.smooth(g);
		g2.translate(x, y);
		g2.scale(SIZE / 24.0, SIZE / 24.0);
		g2.setColor(c.getForeground());
		g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g2.draw(shape);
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
