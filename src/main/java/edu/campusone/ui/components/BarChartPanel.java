package edu.campusone.ui.components;

import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Hand-drawn horizontal bar chart card (no external charting library needed). */
public class BarChartPanel extends RoundedPanel {

    public BarChartPanel(String title, String subtitle, Map<String, ? extends Number> data,
                         double maxValue, String suffix, int decimals, Color barColor) {
        super(new BorderLayout(), Color.WHITE, 16, new Color(0xE8, 0xED, 0xF5));
        setBorder(new EmptyBorder(18, 20, 14, 20));
        setPreferredSize(new Dimension(420, 292));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titleLabel = Ui.label(title, 15.5f, Font.BOLD, Theme.TEXT);
        JLabel subtitleLabel = Ui.label(subtitle, 12f, Font.PLAIN, Theme.MUTED);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        header.add(titleLabel);
        header.add(javax.swing.Box.createVerticalStrut(3));
        header.add(subtitleLabel);
        header.add(javax.swing.Box.createVerticalStrut(8));
        add(header, BorderLayout.NORTH);

        add(new ChartCanvas(data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data),
                maxValue, suffix == null ? "" : suffix, decimals, barColor == null ? Theme.PRIMARY : barColor),
                BorderLayout.CENTER);
    }

    private static final class ChartCanvas extends JPanel {
        private final Map<String, ? extends Number> data;
        private final double maxValue;
        private final String suffix;
        private final int decimals;
        private final Color barColor;

        ChartCanvas(Map<String, ? extends Number> data, double maxValue, String suffix, int decimals, Color barColor) {
            this.data = data;
            this.maxValue = maxValue;
            this.suffix = suffix;
            this.decimals = decimals;
            this.barColor = barColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (w <= 10 || h <= 10) {
                g2.dispose();
                return;
            }
            if (data.isEmpty()) {
                g2.setColor(Theme.FAINT);
                g2.setFont(Ui.font(Font.PLAIN, 13f));
                String message = "No data to display yet";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(message, (w - fm.stringWidth(message)) / 2, h / 2);
                g2.dispose();
                return;
            }

            int rows = data.size();
            double rowHeight = Math.min(46.0, (h - 6.0) / rows);
            int labelWidth = 80;
            int valueWidth = 52;
            int gap = 10;
            int trackX = labelWidth + gap;
            int trackWidth = Math.max(40, w - trackX - valueWidth - gap - 2);
            int barHeight = 10;

            double computedMax = maxValue;
            if (computedMax <= 0) {
                computedMax = 1;
                for (Number n : data.values()) {
                    if (n != null) {
                        computedMax = Math.max(computedMax, n.doubleValue());
                    }
                }
                if (computedMax <= 1) {
                    computedMax = 1;
                }
            }

            Font labelFont = Ui.font(Font.BOLD, 12f);
            Font valueFont = Ui.font(Font.BOLD, 12.5f);
            int index = 0;
            for (Map.Entry<String, ? extends Number> entry : data.entrySet()) {
                double value = entry.getValue() == null ? 0 : entry.getValue().doubleValue();
                double ratio = Math.max(0, Math.min(1, value / computedMax));
                double centerY = 4 + rowHeight * index + rowHeight / 2.0;
                int y = (int) Math.round(centerY);

                g2.setFont(labelFont);
                g2.setColor(Theme.TEXT_SECONDARY);
                FontMetrics lfm = g2.getFontMetrics();
                String label = entry.getKey() == null ? "—" : entry.getKey();
                g2.drawString(label, labelWidth - lfm.stringWidth(label),
                        (int) Math.round(centerY + lfm.getAscent() / 2.0 - 2));

                int trackY = y - barHeight / 2;
                g2.setColor(new Color(0xEF, 0xF3, 0xF9));
                g2.fillRoundRect(trackX, trackY, trackWidth, barHeight, barHeight, barHeight);

                int fillWidth = (int) Math.round(trackWidth * ratio);
                if (value > 0) {
                    fillWidth = Math.max(barHeight, fillWidth);
                }
                if (fillWidth > 0) {
                    g2.setPaint(new GradientPaint(trackX, 0, barColor,
                            trackX + fillWidth, 0, mix(barColor, Color.WHITE, 0.22f)));
                    g2.fillRoundRect(trackX, trackY, fillWidth, barHeight, barHeight, barHeight);
                }

                g2.setFont(valueFont);
                g2.setColor(Theme.TEXT);
                FontMetrics vfm = g2.getFontMetrics();
                String valueText = String.format(Locale.ENGLISH, "%." + Math.max(0, decimals) + "f", value) + suffix;
                g2.drawString(valueText, w - vfm.stringWidth(valueText) - 2,
                        (int) Math.round(centerY + vfm.getAscent() / 2.0 - 2));
                index++;
            }
            g2.dispose();
        }

        private static Color mix(Color a, Color b, float ratio) {
            int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * ratio);
            int gr = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * ratio);
            int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * ratio);
            return new Color(Math.min(255, r), Math.min(255, gr), Math.min(255, bl));
        }
    }
}
