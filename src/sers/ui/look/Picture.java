package sers.ui.look;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import javax.imageio.ImageIO;
import javax.swing.JComponent;

/** An image that fits any size without being stretched. */
public final class Picture extends JComponent {

	/** INSIDE shows the whole image. COVER fills the space and cuts off what is left over. */
	public enum Fit {
		INSIDE, COVER
	}

	private final BufferedImage image;
	private final Fit fit;

	public Picture(String file, int width, int height, Fit fit) {
		this.image = load(file);
		this.fit = fit;
		setPreferredSize(new Dimension(width, height));
	}

	private static BufferedImage load(String file) {
		URL url = Picture.class.getResource(file);
		try {
			return url == null ? null : ImageIO.read(url);
		} catch (IOException e) {
			System.err.println("Cannot read the image " + file);
			return null;
		}
	}

	/** For the window's own icon. Null if the image is missing. */
	public static Image icon() {
		return load("/images/logo.png");
	}

	@Override
	protected void paintComponent(Graphics g) {
		if (image == null) {
			return;
		}
		double across = getWidth() / (double) image.getWidth(), down = getHeight() / (double) image.getHeight();
		double scale = fit == Fit.INSIDE ? Math.min(across, down) : Math.max(across, down);
		int width = (int) Math.ceil(image.getWidth() * scale), height = (int) Math.ceil(image.getHeight() * scale);
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		// Halving a big image first keeps a small logo smooth. Windows may enlarge everything, for example to 150%.
		double zoom = Math.max(1, g2.getTransform().getScaleX());
		BufferedImage shown = image;
		while (shown.getWidth() > 2 * width * zoom && shown.getHeight() > 2 * height * zoom) {
			BufferedImage half = new BufferedImage(shown.getWidth() / 2, shown.getHeight() / 2, BufferedImage.TYPE_INT_ARGB);
			Graphics2D small = half.createGraphics();
			small.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			small.drawImage(shown, 0, 0, half.getWidth(), half.getHeight(), null);
			small.dispose();
			shown = half;
		}
		g2.drawImage(shown, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
		g2.dispose();
	}
}
