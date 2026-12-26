package sers.ui.parts;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;

public class RoundedButton extends JButton {

	private static final long serialVersionUID = 1L;
	private int cornerRadius = 15; 
	
    public RoundedButton(String label) {
        super(label);
        init();
    }
    private void init() {
        setContentAreaFilled(false); // Disable default button background
        setFocusPainted(false); // Disable focus painting
        setBorderPainted(false); // Disable border painting
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), cornerRadius, cornerRadius);
        super.paintComponent(g);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(142, 32); // Set preferred size as needed
    }
}