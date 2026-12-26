package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;

import javax.swing.JComponent;
import javax.swing.JPanel;

import sers.ui.look.Popup;

/** Prints something on one page, the same way whatever the size of the window is. */
public final class Paper {

	public static final int WIDTH = 720; // of everything that is made for printing

	private Paper() {
	}

	/** Asks which printer to use. The sheet must not be on the screen: make a new one for printing. */
	public static void print(Component parent, String name, JComponent sheet) {
		PrinterJob job = PrinterJob.getPrinterJob();
		job.setJobName(name);
		job.setPrintable(page(sheet));
		try {
			if (job.printDialog()) {
				job.print();
			}
		} catch (PrinterException e) {
			e.printStackTrace();
			Popup.tell(parent, "It could not be printed", "Please check that the printer is on, then try again.");
		}
	}

	/** Forgets every size that was worked out before. */
	private static void invalidate(Container container) {
		for (Component part : container.getComponents()) {
			part.invalidate();
			if (part instanceof Container inner) {
				invalidate(inner);
			}
		}
		container.invalidate();
	}

	/** One page with the sheet on it, made smaller if it does not fit. */
	public static Printable page(JComponent sheet) {
		JPanel page = new JPanel(new BorderLayout());
		page.setBackground(Color.WHITE);
		page.add(sheet, BorderLayout.NORTH);
		page.setDoubleBuffered(false);
		page.addNotify(); // Swing only draws what belongs to a window, or acts like it
		for (int i = 0; i < 3; i++) { // text that wraps needs to know its width before its height
			invalidate(page);
			page.setSize(WIDTH, Math.max(1, page.getPreferredSize().height));
			page.validate();
		}
		return (graphics, format, index) -> {
			if (index > 0) {
				return Printable.NO_SUCH_PAGE;
			}
			Dimension size = page.getSize();
			Graphics2D g = (Graphics2D) graphics.create();
			g.translate(format.getImageableX(), format.getImageableY());
			double scale = Math.min(format.getImageableWidth() / size.width, format.getImageableHeight() / size.height);
			g.scale(scale, scale);
			page.printAll(g);
			g.dispose();
			return Printable.PAGE_EXISTS;
		};
	}
}
