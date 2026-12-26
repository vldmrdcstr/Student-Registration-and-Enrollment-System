package sers.ui.look;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;

/** A drop-down list in the style of the new screens. */
public final class Choice<T> extends JComboBox<T> implements Input {

	private boolean wrong;
	private boolean marked; // drawn in the highlight colour, for a value that is not saved yet

	/** The function turns an item into the text to show. */
	public Choice(List<T> items, Function<T, String> text) {
		items.forEach(this::addItem);
		setFont(Theme.text(15));
		setForeground(Theme.TEXT);
		setOpaque(false);
		setMaximumRowCount(14);
		setRenderer(new DefaultListCellRenderer() {
			@Override
			@SuppressWarnings("unchecked")
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean chosen, boolean focus) {
				JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, chosen, false);
				label.setText(value == null ? " " : text.apply((T) value));
				label.setBorder(BorderFactory.createEmptyBorder(index < 0 ? 0 : 8, 12, index < 0 ? 0 : 8, 8));
				label.setOpaque(index >= 0);
				label.setBackground(chosen ? Theme.CHOSEN : java.awt.Color.WHITE);
				label.setForeground(Theme.TEXT);
				return label;
			}
		});
	}

	@Override
	public void setWrong(boolean wrong) {
		this.wrong = wrong;
		repaint();
	}

	@Override
	public void onChange(Runnable action) {
		addActionListener(e -> action.run());
	}

	public void setMarked(boolean marked) {
		this.marked = marked;
		repaint();
	}

	@SuppressWarnings("unchecked")
	public T chosen() {
		return (T) getSelectedItem();
	}

	@Override
	public void updateUI() {
		setUI(new Look());
	}

	@Override
	public Dimension getPreferredSize() {
		Dimension size = super.getPreferredSize();
		return isPreferredSizeSet() ? size : new Dimension(size.width, Theme.CONTROL);
	}

	private final class Look extends BasicComboBoxUI {

		@Override
		protected void installDefaults() {
			super.installDefaults();
			squareButton = false; // the arrow keeps its own width, so long items fit
		}

		@Override
		protected JButton createArrowButton() {
			JButton arrow = new JButton() {
				@Override
				protected void paintComponent(Graphics g) {
					Graphics2D g2 = Theme.smooth(g);
					g2.setColor(Theme.BROWN);
					g2.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
					int x = getWidth() / 2 - 2, y = getHeight() / 2;
					g2.drawPolyline(new int[] { x - 4, x, x + 4 }, new int[] { y - 2, y + 2, y - 2 }, 3);
					g2.dispose();
				}
			};
			arrow.setBorder(BorderFactory.createEmptyBorder());
			arrow.setContentAreaFilled(false);
			arrow.setFocusable(false);
			arrow.setPreferredSize(new Dimension(34, Theme.CONTROL));
			return arrow;
		}

		@Override
		protected ComboPopup createPopup() {
			BasicComboPopup popup = new BasicComboPopup(comboBox) {
				@Override
				protected JScrollPane createScroller() {
					return Scroll.of(list);
				}
			};
			popup.setBorder(BorderFactory.createLineBorder(Theme.EDGE));
			return popup;
		}

		@Override
		public void paint(Graphics g, JComponent c) {
			Theme.paintField(c, g, wrong);
			if (marked) {
				Graphics2D g2 = Theme.smooth(g);
				g2.setColor(Theme.CHOSEN);
				g2.fill(Theme.round(c, 1.5f));
				g2.setColor(Theme.BROWN);
				g2.draw(Theme.round(c, .5f));
				g2.dispose();
			}
			super.paint(g, c);
		}

		@Override
		public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
			// paintField already drew it
		}

		@Override
		public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
			Component value = comboBox.getRenderer().getListCellRendererComponent(listBox, comboBox.getSelectedItem(), -1, false, false);
			value.setFont(comboBox.getFont());
			value.setForeground(comboBox.isEnabled() ? Theme.TEXT : Theme.MUTED);
			currentValuePane.paintComponent(g, value, comboBox, bounds.x, bounds.y, bounds.width, bounds.height, false);
		}
	}
}
