package edu.campusone.ui.components;

import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Rounded gradient hero banner used at the top of each dashboard. */
public class WelcomeBanner extends JPanel {

    private final Color colorStart;
    private final Color colorEnd;

    public WelcomeBanner(String badge, String title, String subtitle, Color colorStart, Color colorEnd) {
        this.colorStart = colorStart;
        this.colorEnd = colorEnd;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(new javax.swing.border.EmptyBorder(21, 28, 21, 28));
        setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel badgeLabel = Ui.pill(badge, "glass");
        badgeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(badgeLabel);
        add(Box.createVerticalStrut(9));

        JLabel titleLabel = Ui.label(title, 25f, Font.BOLD, Color.WHITE);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(titleLabel);
        add(Box.createVerticalStrut(4));

        JLabel subtitleLabel = Ui.label(subtitle, 13.5f, Font.PLAIN, new Color(0xE4, 0xE9, 0xFF));
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(subtitleLabel);

        setPreferredSize(new Dimension(800, 148));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 148));
        setMinimumSize(new Dimension(300, 148));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, colorStart, w, h, colorEnd));
        g2.fillRoundRect(0, 0, w, h, 22, 22);

        // Soft decorative geometry on the right side.
        g2.setColor(new Color(255, 255, 255, 18));
        int circle = Math.max(170, (int) (h * 1.75));
        g2.fillOval(w - circle + 40, -circle / 2 + 14, circle, circle);
        g2.setColor(new Color(255, 255, 255, 14));
        g2.fillOval(w - 150, h - 96, 160, 160);
        g2.setColor(new Color(255, 255, 255, 22));
        g2.fillOval(w - 280, 22, 26, 26);
        g2.fillOval(w - 318, 92, 12, 12);

        FontIcon cap = FontIcon.of(FontAwesomeSolid.GRADUATION_CAP, 118, new Color(255, 255, 255, 32));
        cap.paintIcon(this, g2, Math.max(24, w - 190), Math.max(10, (h - cap.getIconHeight()) / 2));
        g2.dispose();
        super.paintComponent(g);
    }
}
