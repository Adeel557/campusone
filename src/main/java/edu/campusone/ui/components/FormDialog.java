package edu.campusone.ui.components;

import edu.campusone.exception.AppException;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Base class for modal form dialogs. Subclasses add fields to a two-column
 * GridBag layout and implement {@link #onSave()}. Validation errors thrown by
 * the service layer are shown inline instead of closing the dialog.
 */
public abstract class FormDialog extends JDialog {

    protected final JPanel form = new JPanel(new GridBagLayout());
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton saveButton;
    private final int preferredWidth;
    private boolean saved;

    protected FormDialog(Window owner, String title, String subtitle, FontAwesomeSolid icon,
                         Color accent, Color soft, int width, String saveLabel) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        this.preferredWidth = width;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setIconImage(Ui.appIconImage(48));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        setContentPane(root);

        // ---------- header ----------
        JPanel header = new JPanel(new BorderLayout(14, 0));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(16, 24, 10, 24));
        if (icon != null) {
            RoundedPanel tile = new RoundedPanel(new GridBagLayout(), soft, 12, null);
            tile.setPreferredSize(new Dimension(46, 46));
            tile.add(new JLabel(Ui.icon(icon, 19, accent)));
            header.add(tile, BorderLayout.WEST);
        }
        JPanel titles = new JPanel();
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        JLabel titleLabel = Ui.label(title, 20f, Font.BOLD, Theme.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(titleLabel);
        if (subtitle != null && !subtitle.isBlank()) {
            titles.add(javax.swing.Box.createVerticalStrut(4));
            int wrap = Math.max(360, width - 150);
            JLabel subtitleLabel = Ui.html("<html><body style='width:" + wrap + "px'>" + Ui.esc(subtitle) + "</body></html>",
                    12.5f, Theme.MUTED);
            subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            titles.add(subtitleLabel);
        }
        header.add(titles, BorderLayout.CENTER);
        root.add(header, BorderLayout.NORTH);

        // ---------- form body ----------
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(4, 24, 4, 24));
        javax.swing.JScrollPane formScroll = new javax.swing.JScrollPane(form);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false);
        formScroll.getViewport().setOpaque(false);
        formScroll.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(formScroll, BorderLayout.CENTER);
        errorLabel.setFont(Ui.font(Font.PLAIN, 12.5f));
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setBorder(new EmptyBorder(2, 24, 0, 24));
        body.add(errorLabel, BorderLayout.SOUTH);
        root.add(body, BorderLayout.CENTER);

        // ---------- footer ----------
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(10, 24, 16, 24));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton cancel = Ui.secondaryButton("Cancel", null);
        cancel.addActionListener(e -> dispose());
        saveButton = Ui.primaryButton(saveLabel, FontAwesomeSolid.CHECK);
        saveButton.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(saveButton);
        footer.add(buttons, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(saveButton);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);

        setResizable(false);
    }

    /**
     * Sizes the dialog after subclasses have finished adding their fields.
     * Calling pack() in the base constructor would measure an empty form.
     */
    public void prepareSize() {
        pack();
        int targetW = preferredWidth > 0 ? Math.max(preferredWidth, getWidth()) : getWidth();
        java.awt.Rectangle usable = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int maxH = Math.max(360, usable.height - 48);
        int targetH = getHeight();
        if (targetH > maxH) {
            targetH = maxH;
        }
        setSize(targetW, targetH);
        setLocationRelativeTo(getOwner());
    }

    /** Adds one field to the two-column grid. Column is 0 or 1. */
    protected void addField(String labelText, JComponent field, int column, int row) {
        addField(labelText, field, column, row, 1);
    }

    /** Adds a field that spans one or both columns. */
    protected void addField(String labelText, JComponent field, int column, int row, int widthColumns) {
        JPanel wrapper = new JPanel(new BorderLayout(0, 5));
        wrapper.setOpaque(false);
        JLabel label = Ui.fieldLabel(labelText);
        wrapper.add(label, BorderLayout.NORTH);
        wrapper.add(field, BorderLayout.CENTER);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = column;
        gbc.gridy = row;
        gbc.gridwidth = widthColumns;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        if (widthColumns == 2) {
            gbc.insets = new Insets(0, 0, 9, 0);
        } else if (column == 0) {
            gbc.insets = new Insets(0, 0, 9, 8);
        } else {
            gbc.insets = new Insets(0, 8, 9, 0);
        }
        form.add(wrapper, gbc);
    }

    /** Adds a full-width custom component (notes, previews, read-only summaries). */
    protected void addWideComponent(JComponent component, int row) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(component, BorderLayout.CENTER);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 0, 9, 0);
        form.add(wrapper, gbc);
    }

    /** Must be implemented by each form. Return true to close and report success. */
    protected abstract boolean onSave();

    private void submit() {
        clearError();
        try {
            if (onSave()) {
                saved = true;
                dispose();
            }
        } catch (AppException ex) {
            showError(ex.getMessage());
        } catch (NumberFormatException ex) {
            showError("Please check the numeric fields. " + ex.getMessage());
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Something went wrong: " + (ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()));
        }
    }

    protected void showError(String message) {
        String text = message == null || message.isBlank() ? "Please check the form and try again." : message;
        int wrapW = Math.max(320, preferredWidth - 70);
        errorLabel.setText("<html><body style='width:" + wrapW + "px'>" + Ui.esc(text) + "</body></html>");
        errorLabel.setToolTipText(text);
        prepareSize();
        repaint();
    }

    protected void clearError() {
        errorLabel.setText(" ");
        errorLabel.setToolTipText(null);
    }

    public boolean showDialog() {
        prepareSize();
        setVisible(true);
        return saved;
    }

    // ------------------------------------------------------------------ parsing helpers

    protected static String text(JTextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    protected static LocalDate parseDate(String value, String label, boolean required) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            if (required) {
                throw new AppException(label + " is required (format YYYY-MM-DD).");
            }
            return null;
        }
        try {
            return LocalDate.parse(trimmed, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException ex) {
            throw new AppException(label + " must be a valid date in YYYY-MM-DD format, e.g. 2004-03-14.");
        }
    }

    private static final List<DateTimeFormatter> TIME_FORMATS = List.of(
            DateTimeFormatter.ofPattern("H:mm"),
            DateTimeFormatter.ofPattern("H:mm:ss"),
            DateTimeFormatter.ofPattern("h:mm a"),
            DateTimeFormatter.ofPattern("h:mma"));

    protected static LocalTime parseTime(String value, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        for (DateTimeFormatter formatter : TIME_FORMATS) {
            try {
                return LocalTime.parse(trimmed.toUpperCase(), formatter);
            } catch (DateTimeParseException ignored) {
                // try next format
            }
        }
        throw new AppException(label + " must be a valid time, e.g. 09:00 or 2:30 PM.");
    }

    protected static int parseInt(String value, String label) {
        try {
            return Integer.parseInt(value == null ? "" : value.trim());
        } catch (NumberFormatException ex) {
            throw new AppException(label + " must be a whole number.");
        }
    }

    protected static BigDecimal parseMoney(String value, String label) {
        try {
            BigDecimal parsed = new BigDecimal((value == null ? "" : value.trim()).replace(",", ""));
            return parsed.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new AppException(label + " must be a valid amount, e.g. 85000 or 12500.50.");
        }
    }

    protected static void selectOption(javax.swing.JComboBox<?> combo, Object targetValue) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            Object item = combo.getItemAt(i);
            Object value = item instanceof Option<?> option ? option.getValue() : item;
            if (java.util.Objects.equals(value, targetValue)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        if (combo.getItemCount() > 0) {
            combo.setSelectedIndex(0);
        }
    }

    protected static <T> T selectedValue(javax.swing.JComboBox<?> combo) {
        Object item = combo.getSelectedItem();
        if (item instanceof Option<?> option) {
            @SuppressWarnings("unchecked")
            T value = (T) option.getValue();
            return value;
        }
        @SuppressWarnings("unchecked")
        T value = (T) item;
        return value;
    }

    protected static JPanel note(String text) {
        JPanel panel = new RoundedPanel(new BorderLayout(), Theme.PRIMARY_SOFT, 10, null);
        panel.setBorder(new EmptyBorder(10, 12, 10, 12));
        JLabel label = Ui.html("<html><body>" + text + "</body></html>", 12f, Theme.PRIMARY_DEEP);
        panel.add(label, BorderLayout.CENTER);
        return panel;
    }

    protected JButton getSaveButton() {
        return saveButton;
    }

    protected String joined(java.awt.Window owner) {
        return owner == null ? "" : owner.getName();
    }

    protected static JComponent spacer(int height) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(1, height));
        panel.setBorder(BorderFactory.createEmptyBorder());
        return panel;
    }
}
