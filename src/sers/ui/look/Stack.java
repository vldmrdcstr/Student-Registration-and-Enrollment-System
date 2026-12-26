package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.util.HashSet;
import java.util.Set;

import javax.swing.JPanel;

/**
 * Places components one after another, down or across, with the same gap between them. Components added with GROW
 * share the space that is left, which is what makes the screens fit any window size.
 */
public final class Stack implements LayoutManager2 {

	public static final String GROW = "grow";

	private final boolean down;
	private final int gap;
	private final Set<Component> growing = new HashSet<>();

	/** Only gets what the growing components do not need. */
	private static final class Space extends JPanel {
		Space() {
			super(null);
			setOpaque(false);
			setPreferredSize(new Dimension(0, 0));
		}
	}

	private Stack(boolean down, int gap) {
		this.down = down;
		this.gap = gap;
	}

	/** For a class that places its own parts this way. */
	static Stack layout(boolean down, int gap) {
		return new Stack(down, gap);
	}

	/** A see-through panel with these components below each other. */
	public static JPanel down(int gap, Component... parts) {
		return panel(new Stack(true, gap), parts);
	}

	/** A see-through panel with these components next to each other. */
	public static JPanel across(int gap, Component... parts) {
		return panel(new Stack(false, gap), parts);
	}

	private static JPanel panel(Stack stack, Component... parts) {
		JPanel panel = new JPanel(stack);
		panel.setOpaque(false);
		for (Component part : parts) {
			panel.add(part);
		}
		return panel;
	}

	/** Keeps a component at its own height, at the top of the space it gets. */
	public static JPanel top(Component content) {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setOpaque(false);
		panel.add(content, BorderLayout.NORTH);
		return panel;
	}

	/** An empty component that pushes the others apart. */
	public static Component space(JPanel panel) {
		Space space = new Space();
		panel.add(space, GROW);
		return space;
	}

	@Override
	public void layoutContainer(Container parent) {
		Insets in = parent.getInsets();
		int width = parent.getWidth() - in.left - in.right, height = parent.getHeight() - in.top - in.bottom;
		int used = 0, shown = 0, growers = 0, spaces = 0;
		for (Component c : parent.getComponents()) {
			if (c.isVisible()) {
				shown++;
				if (c instanceof Space) {
					spaces++;
				} else if (growing.contains(c)) {
					growers++;
				} else {
					used += length(c.getPreferredSize());
				}
			}
		}
		int left = Math.max(0, (down ? height : width) - used - gap * Math.max(0, shown - 1));
		int forSpaces = left;
		for (int i = 0, others = growers; i < parent.getComponentCount(); i++) {
			Component c = parent.getComponent(i);
			if (c.isVisible() && growing.contains(c) && !(c instanceof Space)) {
				forSpaces -= grow(c, forSpaces / others--);
			}
		}
		left -= forSpaces;
		int at = down ? in.top : in.left;
		for (Component c : parent.getComponents()) {
			if (!c.isVisible()) {
				continue;
			}
			int length = length(c.getPreferredSize());
			if (c instanceof Space) {
				length = forSpaces / spaces--;
				forSpaces -= length;
			} else if (growing.contains(c)) {
				length = grow(c, left / growers--);
				left -= length;
			}
			if (down) {
				c.setBounds(in.left, at, width, length);
			} else {
				c.setBounds(at, in.top, length, height);
			}
			at += length + gap;
		}
	}

	private int grow(Component c, int share) {
		return c.isMaximumSizeSet() ? Math.min(share, length(c.getMaximumSize())) : share;
	}

	private int length(Dimension size) {
		return down ? size.height : size.width;
	}

	private Dimension size(Container parent, boolean smallest) {
		int along = 0, across = 0, shown = 0;
		for (Component c : parent.getComponents()) {
			if (c.isVisible()) {
				Dimension size = smallest && growing.contains(c) ? c.getMinimumSize() : c.getPreferredSize();
				along += length(size);
				across = Math.max(across, down ? size.width : size.height);
				shown++;
			}
		}
		along += gap * Math.max(0, shown - 1);
		Insets in = parent.getInsets();
		return new Dimension((down ? across : along) + in.left + in.right, (down ? along : across) + in.top + in.bottom);
	}

	@Override
	public Dimension preferredLayoutSize(Container parent) {
		return size(parent, false);
	}

	@Override
	public Dimension minimumLayoutSize(Container parent) {
		return size(parent, true);
	}

	@Override
	public Dimension maximumLayoutSize(Container parent) {
		return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
	}

	@Override
	public void addLayoutComponent(Component c, Object constraint) {
		if (GROW.equals(constraint)) {
			growing.add(c);
		}
	}

	@Override
	public void addLayoutComponent(String name, Component c) {
		addLayoutComponent(c, name);
	}

	@Override
	public void removeLayoutComponent(Component c) {
		growing.remove(c);
	}

	@Override
	public float getLayoutAlignmentX(Container parent) {
		return 0;
	}

	@Override
	public float getLayoutAlignmentY(Container parent) {
		return 0;
	}

	@Override
	public void invalidateLayout(Container parent) {
		// nothing is remembered between layouts
	}
}
