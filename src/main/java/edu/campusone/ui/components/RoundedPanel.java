package edu.campusone.ui.components;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

/** A lightweight anti-aliased card with configurable corner radius and border. */
public class RoundedPanel extends JPanel {

    private Color fill;
    private Color borderColor;
    private int radius;

    public RoundedPanel(LayoutManager layout, Color fill, int radius, Color borderColor) {
        super(layout);
        this.fill = fill;
        this.radius = radius;
        this.borderColor = borderColor;
        setOpaque(false);
    }

    public RoundedPanel(LayoutManager layout) {
        this(layout, Color.WHITE, 16, new Color(0xE8, 0xED, 0xF5));
    }

    public RoundedPanel(LayoutManager layout, Color fill) {
        this(layout, fill, 16, null);
    }

    public Color getFill() {
        return fill;
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    public Color getBorderColor() {
        return borderColor;
    }

    public void setBorderColor(Color borderColor) {
        this.borderColor = borderColor;
        repaint();
    }

    public int getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = radius;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (fill != null) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
        }
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, w - 2, h - 2, radius, radius);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
