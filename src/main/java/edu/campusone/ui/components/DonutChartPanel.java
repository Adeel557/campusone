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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Hand-drawn donut chart card with centre KPI and a compact legend. */
public class DonutChartPanel extends RoundedPanel {

    public record Slice(String label, double value, Color color) {
    }

    public DonutChartPanel(String title, String subtitle, List<Slice> slices,
                           String centerValue, String centerCaption) {
        this(title, subtitle, slices, centerValue, centerCaption, true);
    }

    /**
     * @param currency true to format legend values as PKR amounts, false for plain counts
     *                 (grades, entries, students …)
     */
    public DonutChartPanel(String title, String subtitle, List<Slice> slices,
                           String centerValue, String centerCaption, boolean currency) {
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

        add(new DonutCanvas(slices == null ? new ArrayList<>() : new ArrayList<>(slices),
                centerValue == null ? "—" : centerValue, centerCaption == null ? "" : centerCaption, currency),
                BorderLayout.CENTER);
    }

    private static final class DonutCanvas extends JPanel {
        private final List<Slice> slices;
        private final String centerValue;
        private final String centerCaption;
        private final boolean currency;

        DonutCanvas(List<Slice> slices, String centerValue, String centerCaption, boolean currency) {
            this.slices = slices;
            this.centerValue = centerValue;
            this.centerCaption = centerCaption;
            this.currency = currency;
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
            if (w <= 20 || h <= 20) {
                g2.dispose();
                return;
            }

            double total = 0;
            for (Slice s : slices) {
                total += Math.max(0, s.value());
            }

            int diameter = Math.min(Math.max(120, h - 26), 172);
            int stroke = 18;
            int cx = 18 + diameter / 2;
            int cy = h / 2;
            int x = cx - diameter / 2;
            int y = cy - diameter / 2;

            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xF0, 0xF3, 0xF9));
            g2.drawArc(x, y, diameter, diameter, 0, 360);

            if (total > 0) {
                double start = 90.0;
                boolean single = slices.size() == 1;
                for (Slice slice : slices) {
                    if (slice.value() <= 0) {
                        continue;
                    }
                    double extent = 360.0 * slice.value() / total;
                    g2.setColor(slice.color());
                    if (single) {
                        g2.drawArc(x, y, diameter, diameter, 0, 360);
                    } else {
                        double gap = Math.min(4.0, extent / 4.0);
                        g2.drawArc(x, y, diameter, diameter, (int) Math.round(start - gap / 2),
                                (int) Math.round(-(extent - gap)));
                    }
                    start -= extent;
                }
            }

            g2.setFont(Ui.font(Font.BOLD, 23f));
            g2.setColor(Theme.TEXT);
            FontMetrics vfm = g2.getFontMetrics();
            g2.drawString(centerValue, cx - vfm.stringWidth(centerValue) / 2, cy + 2);
            g2.setFont(Ui.font(Font.PLAIN, 11f));
            g2.setColor(Theme.MUTED);
            FontMetrics cfm = g2.getFontMetrics();
            g2.drawString(centerCaption, cx - cfm.stringWidth(centerCaption) / 2, cy + 20);

            int legendX = 18 + diameter + 26;
            int legendW = w - legendX - 8;
            if (total <= 0) {
                g2.setFont(Ui.font(Font.PLAIN, 13f));
                g2.setColor(Theme.FAINT);
                g2.drawString(currency ? "No billing data yet" : "No data yet", legendX, cy + 4);
                g2.dispose();
                return;
            }

            int rowH = 46;
            int startY = cy - (slices.size() * rowH) / 2 + 16;
            int row = 0;
            for (Slice slice : slices) {
                int ry = startY + row * rowH;
                g2.setColor(slice.color());
                g2.fillRoundRect(legendX, ry - 10, 11, 11, 5, 5);

                g2.setFont(Ui.font(Font.PLAIN, 12.5f));
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.drawString(slice.label(), legendX + 19, ry);

                g2.setFont(Ui.font(Font.BOLD, 12.5f));
                g2.setColor(Theme.TEXT);
                String percent = String.format(Locale.ENGLISH, "%.0f%%", total == 0 ? 0 : slice.value() * 100.0 / total);
                g2.drawString(percent, legendX + 19, ry + 17);

                String amountText = formatCompact(slice.value(), currency);
                g2.setColor(Theme.TEXT_SECONDARY);
                g2.setFont(Ui.font(Font.BOLD, 12f));
                FontMetrics afm = g2.getFontMetrics();
                g2.drawString(amountText, legendX + legendW - afm.stringWidth(amountText), ry + 6);
                row++;
            }
            g2.dispose();
        }

        private static String formatCompact(double value, boolean currency) {
            return currency
                    ? String.format(Locale.ENGLISH, "PKR %,.0f", value)
                    : String.format(Locale.ENGLISH, "%,.0f", value);
        }
    }
}
