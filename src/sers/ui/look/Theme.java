package sers.ui.look;

import java.awt.AWTKeyStroke;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/** The colours, fonts and small drawing helpers shared by every screen. */
public final class Theme {

	public static final Color BROWN = new Color(0x5B2C00), BROWN_HOVER = new Color(0x7A3E05), DARK = new Color(0x3A1C00);
	public static final Color GOLD = new Color(0xFAC800), GOLD_HOVER = new Color(0xFBDC00);
	public static final Color GROUND = new Color(0xFBF7F3), LINE = new Color(0xE0D2C5), SOFT_LINE = new Color(0xEFE5DB);
	public static final Color EDGE = new Color(0xA08D7D), TEXT = new Color(0x2B1A0E), MUTED = new Color(0x6B5646);
	public static final Color CHOSEN = new Color(0xFFF1C2), HOVER = new Color(0xFDF8F1), SIDE_TEXT = new Color(0xE9CFB6);
	public static final Color INFO = new Color(0xD9E8F5), INFO_TEXT = new Color(0x12405F), BAD = new Color(0x8A2410);
	public static final Color FOCUS = new Color(0x1F6FB2);

	public static final int CONTROL = 42; // the height of buttons and fields
	static final int ARC = 12;

	private static final Set<String> INSTALLED = new HashSet<>(List.of(
			GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.ENGLISH)));
	private static final Font PLAIN = font(Font.PLAIN, "Segoe UI", Font.SANS_SERIF);
	private static final Font STRONG = INSTALLED.contains("Segoe UI Semibold") ? new Font("Segoe UI Semibold", Font.PLAIN, 15)
			: font(Font.BOLD, "Segoe UI", Font.SANS_SERIF);
	private static final Font SERIF = font(Font.PLAIN, "Book Antiqua", "Palatino Linotype", Font.SERIF);

	private Theme() {
	}

	private static Font font(int style, String... names) {
		for (String name : names) {
			if (INSTALLED.contains(name)) {
				return new Font(name, style, 15);
			}
		}
		return new Font(names[names.length - 1], style, 15);
	}

	public static Font text(float size) {
		return PLAIN.deriveFont(size);
	}

	public static Font strong(float size) {
		return STRONG.deriveFont(size);
	}

	/** The university's own lettering, for page titles. */
	public static Font title(float size) {
		return SERIF.deriveFont(Font.BOLD, size);
	}

	public static Font serif(float size) {
		return SERIF.deriveFont(size);
	}

	public static JLabel label(String text, Font font, Color color) {
		JLabel label = new JLabel();
		label.putClientProperty("html.disable", true); // somebody's name can never turn into HTML
		label.setText(text);
		label.setFont(font);
		label.setForeground(color);
		return label;
	}

	public static JLabel label(String text) {
		return label(text, text(15), TEXT);
	}

	public static JLabel heading(String text) {
		return label(text, strong(18), TEXT);
	}

	/** A copy of the pen that draws smooth lines and text. The caller has to dispose it. */
	public static Graphics2D smooth(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		if (Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints") instanceof Map<?, ?> windows) {
			g2.addRenderingHints(windows); // smooth text the way Windows is set up
		} else {
			g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		}
		g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		return g2;
	}

	public static RoundRectangle2D round(JComponent c, float inset) {
		return new RoundRectangle2D.Float(inset, inset, c.getWidth() - 2 * inset, c.getHeight() - 2 * inset, ARC, ARC);
	}

	/** The box of a text field or a drop-down list. */
	static void paintField(JComponent c, Graphics g, boolean wrong) {
		Graphics2D g2 = smooth(g);
		g2.setColor(c.isEnabled() ? Color.WHITE : GROUND);
		g2.fill(round(c, .5f));
		g2.setColor(wrong ? BAD : c.hasFocus() ? BROWN : EDGE);
		boolean thick = wrong || c.hasFocus();
		g2.setStroke(new BasicStroke(thick ? 2 : 1));
		g2.draw(round(c, thick ? 1 : .5f));
		g2.dispose();
	}

	/** Shows a ring around a control only when the keyboard was used to reach it. */
	public static void trackFocus(JComponent c) {
		c.addFocusListener(new FocusAdapter() {
			@Override
			public void focusGained(FocusEvent e) {
				c.putClientProperty("ring", e.getCause() == FocusEvent.Cause.TRAVERSAL_FORWARD
						|| e.getCause() == FocusEvent.Cause.TRAVERSAL_BACKWARD);
				c.repaint();
			}

			@Override
			public void focusLost(FocusEvent e) {
				c.putClientProperty("ring", false);
				c.repaint();
			}
		});
	}

	static void paintRing(JComponent c, Graphics2D g2) {
		if (Boolean.TRUE.equals(c.getClientProperty("ring"))) {
			g2.setColor(FOCUS);
			g2.setStroke(new BasicStroke(3));
			g2.draw(round(c, 1.5f));
		}
	}

	/** Lets Tab leave a table instead of moving from cell to cell. */
	static void tabLeaves(JComponent c) {
		c.setFocusTraversalKeys(java.awt.KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
				Set.of(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_TAB, 0)));
		c.setFocusTraversalKeys(java.awt.KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS,
				Set.of(AWTKeyStroke.getAWTKeyStroke(KeyEvent.VK_TAB, java.awt.event.InputEvent.SHIFT_DOWN_MASK)));
	}

	/** The text, shortened with "..." if it is too wide. */
	public static String clip(String text, FontMetrics fm, int width) {
		if (fm.stringWidth(text) <= width) {
			return text;
		}
		int end = text.length();
		while (end > 0 && fm.stringWidth(text.substring(0, end) + "...") > width) {
			end--;
		}
		return text.substring(0, end).stripTrailing() + "...";
	}

	/** The text in lines that fit the width. A word that is too long gets a line of its own, shortened. */
	public static List<String> wrap(String text, FontMetrics fm, int width) {
		List<String> lines = new ArrayList<>();
		String line = "";
		for (String word : text.trim().split("\\s+")) {
			String longer = line.isEmpty() ? word : line + " " + word;
			if (!line.isEmpty() && fm.stringWidth(longer) > width) {
				lines.add(line);
				longer = word;
			}
			line = longer;
		}
		lines.add(line);
		lines.replaceAll(l -> clip(l, fm, width));
		return lines;
	}

	/** Runs the action after every change of the text. */
	static void onChange(JTextComponent field, Runnable action) {
		field.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				action.run();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				action.run();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				action.run();
			}
		});
	}

	/** Shows typed text as text inside an HTML label, even if it contains &lt;b&gt;. */
	public static String html(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
	}
}
