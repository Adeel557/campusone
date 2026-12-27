package edu.campusone.ui.components;

import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

/** KPI tile with a tinted icon square, label, large value and small caption. */
public class StatCard extends RoundedPanel {

    private final JLabel valueLabel;
    private final JLabel captionLabel;

    public StatCard(String title, String value, String caption, FontAwesomeSolid icon, Color accent, Color soft) {
        super(new BorderLayout(12, 0), Color.WHITE, 16, new Color(0xE8, 0xED, 0xF5));
        setBorder(new EmptyBorder(16, 16, 16, 14));
        setPreferredSize(new Dimension(240, 122));

        JPanel tile = new RoundedPanel(new GridBagLayout(), soft, 14, null);
        tile.setPreferredSize(new Dimension(50, 50));
        tile.setMinimumSize(new Dimension(50, 50));
        tile.setMaximumSize(new Dimension(50, 50));
        tile.add(new JLabel(Ui.icon(icon, 20, accent)));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

        JLabel titleLabel = Ui.label(title.toUpperCase(), 10f, Font.BOLD, Theme.MUTED);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        valueLabel = Ui.label(" ", 25f, Font.BOLD, Theme.TEXT);
        valueLabel.setAlignmentX(LEFT_ALIGNMENT);
        captionLabel = Ui.label(" ", 11.5f, Font.PLAIN, Theme.MUTED);
        captionLabel.setAlignmentX(LEFT_ALIGNMENT);

        text.add(titleLabel);
        text.add(Box.createVerticalStrut(4));
        text.add(valueLabel);
        text.add(Box.createVerticalStrut(2));
        text.add(captionLabel);

        add(tile, BorderLayout.WEST);
        add(text, BorderLayout.CENTER);

        setValue(value);
        setCaption(caption);
    }

    /** Keeps long values such as "PKR 1,576,500" inside the available width. */
    public void setValue(String value) {
        String shown = value == null || value.isBlank() ? "—" : value;
        valueLabel.setText(shown);
        valueLabel.setToolTipText(shown);
        int length = shown.length();
        float size = length <= 5 ? 25f : length <= 8 ? 22f : length <= 11 ? 19.5f : length <= 14 ? 17.5f : 15.5f;
        valueLabel.setFont(Ui.font(Font.BOLD, size));
    }

    /** Captions are kept on one line; very long captions shrink slightly and expose a tooltip. */
    public void setCaption(String caption) {
        String shown = caption == null ? "" : caption;
        captionLabel.setText(shown);
        captionLabel.setToolTipText(shown.isEmpty() ? null : shown);
        int length = shown.length();
        captionLabel.setFont(Ui.font(Font.PLAIN, length <= 24 ? 11.5f : length <= 29 ? 10.5f : 9.8f));
    }
}
