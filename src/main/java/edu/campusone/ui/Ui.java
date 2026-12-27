package edu.campusone.ui;

import com.formdev.flatlaf.FlatClientProperties;
import edu.campusone.ui.components.SimpleTableModel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;

/** Shared factory methods and formatting helpers used by every Swing screen. */
public final class Ui {

    public enum ButtonKind {PRIMARY, SECONDARY, DANGER, SOFT, SUCCESS}

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy · h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private Ui() {
    }

    // ------------------------------------------------------------------ fonts & labels

    public static Font font(int style, float size) {
        return new Font(Theme.FONT_FAMILY, style, Math.round(size));
    }

    public static JLabel label(String text, float size, int style, Color color) {
        JLabel label = new JLabel(text == null ? "" : text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    public static JLabel title(String text) {
        return label(text, 16f, Font.BOLD, Theme.TEXT);
    }

    public static JLabel muted(String text) {
        return label(text, 12.5f, Font.PLAIN, Theme.MUTED);
    }

    /** A label that can contain simple HTML (bold, line breaks) with the app font. */
    public static JLabel html(String html, float size, Color color) {
        JLabel label = new JLabel(html);
        label.setFont(font(Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    public static Icon icon(FontAwesomeSolid icon, int size, Color color) {
        return FontIcon.of(icon, size, color);
    }

    // ------------------------------------------------------------------ buttons

    /**
     * FlatLaf style strings for FlatButtonUI. Only keys backed by FlatButtonUI fields are
     * allowed here (border width / focus width are global UIManager defaults, configured in
     * {@link #applyGlobalDefaults()}); unknown keys would make FlatLaf reject the whole style.
     */
    private static String buttonStyle(ButtonKind kind) {
        return switch (kind) {
            case PRIMARY -> "background: #4F46E5; foreground: #FFFFFF; hoverBackground: #4338CA; "
                    + "pressedBackground: #3730A3; disabledBackground: #C7D2FE; disabledText: #FFFFFF;";
            case SUCCESS -> "background: #16A34A; foreground: #FFFFFF; hoverBackground: #15803D; "
                    + "pressedBackground: #166534; disabledBackground: #BBF7D0; disabledText: #FFFFFF;";
            case DANGER -> "background: #FEF2F2; foreground: #DC2626; hoverBackground: #FEE2E2; "
                    + "pressedBackground: #FECACA; disabledBackground: #FFF7F7; disabledText: #FCA5A5;";
            case SOFT -> "background: #EEF2FF; foreground: #4338CA; hoverBackground: #E0E7FF; "
                    + "pressedBackground: #C7D2FE; disabledBackground: #F5F7FF; disabledText: #A5B4FC;";
            default -> "background: #F1F5F9; foreground: #334155; hoverBackground: #E2E8F0; "
                    + "pressedBackground: #CBD5E1; disabledBackground: #F8FAFC; disabledText: #A3B0C2;";
        };
    }

    public static JButton button(String text, FontAwesomeSolid icon, ButtonKind kind) {
        JButton button = new JButton(text == null ? "" : text);
        button.setFont(font(Font.BOLD, 13.5f));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setIconTextGap(8);
        button.setBorder(new EmptyBorder(9, 15, 9, 15));
        if (icon != null) {
            Color iconColor = switch (kind) {
                case PRIMARY, SUCCESS -> Color.WHITE;
                case DANGER -> Theme.DANGER;
                case SOFT -> Theme.PRIMARY_DARK;
                default -> Theme.TEXT_SECONDARY;
            };
            button.setIcon(icon(icon, 15, iconColor));
        }
        button.putClientProperty(FlatClientProperties.STYLE, buttonStyle(kind));
        if (kind == ButtonKind.PRIMARY) {
            button.putClientProperty("JButton.buttonType", "roundRect");
        }
        return button;
    }

    public static JButton primaryButton(String text, FontAwesomeSolid icon) {
        return button(text, icon, ButtonKind.PRIMARY);
    }

    public static JButton secondaryButton(String text, FontAwesomeSolid icon) {
        return button(text, icon, ButtonKind.SECONDARY);
    }

    public static JButton dangerButton(String text, FontAwesomeSolid icon) {
        return button(text, icon, ButtonKind.DANGER);
    }

    public static JButton softButton(String text, FontAwesomeSolid icon) {
        return button(text, icon, ButtonKind.SOFT);
    }

    public static void setButtonBusy(JButton button, boolean busy, String busyText, String normalText,
                                     FontAwesomeSolid icon) {
        button.setEnabled(!busy);
        button.setText(busy ? busyText : normalText);
        if (icon != null) {
            button.setIcon(icon(icon, 15, Color.WHITE));
        }
    }

    // ------------------------------------------------------------------ inputs

    public static JTextField field(String placeholder) {
        JTextField field = new JTextField();
        styleField(field, placeholder);
        return field;
    }

    public static JTextField searchField(String placeholder) {
        JTextField field = field(placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, icon(FontAwesomeSolid.SEARCH, 14, Theme.FAINT));
        return field;
    }

    private static void styleField(JTextField field, String placeholder) {
        field.setFont(font(Font.PLAIN, 14f));
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        field.setPreferredSize(new Dimension(220, 38));
        field.setMinimumSize(new Dimension(120, 38));
    }

    public static JPasswordField passwordField(String placeholder) {
        JPasswordField field = new JPasswordField();
        styleField(field, placeholder);
        field.putClientProperty("JPasswordField.showRevealButton", true);
        return field;
    }

    public static JTextArea textArea(int rows, String placeholder) {
        JTextArea area = new JTextArea(rows, 20);
        area.setFont(font(Font.PLAIN, 13.5f));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setForeground(Theme.TEXT);
        area.setBackground(Color.WHITE);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
        area.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        return area;
    }

    public static JScrollPane textAreaScroll(JTextArea area) {
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createLineBorder(new Color(0xD8, 0xE0, 0xEA), 1, true));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    /**
     * Word-wrapped, read-only text block with a fixed column width and a height
     * pre-computed for that width. Use this instead of HTML labels whenever a
     * paragraph must wrap reliably: Swing's HTML renderer ignores CSS widths, so
     * a long {@code JLabel} would either overflow its card or clip its text.
     */
    public static JTextArea wrapText(String text, int widthPx, float size, int style, Color color) {
        JTextArea area = new JTextArea(text == null ? "" : text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(font(style, size));
        area.setForeground(color);
        area.setBorder(null);
        area.setMargin(new Insets(0, 0, 0, 0));
        area.setSize(new Dimension(widthPx, Short.MAX_VALUE));
        int height = area.getPreferredSize().height;
        area.setPreferredSize(new Dimension(widthPx, height));
        area.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return area;
    }

    public static <T> JComboBox<T> combo() {
        JComboBox<T> combo = new JComboBox<>();
        combo.setFont(font(Font.PLAIN, 14f));
        combo.setPreferredSize(new Dimension(180, 38));
        combo.setMaximumRowCount(15);
        combo.putClientProperty("JComponent.roundRect", true);
        return combo;
    }

    public static JSpinner spinner(javax.swing.SpinnerModel model) {
        JSpinner spinner = new JSpinner(model);
        spinner.setFont(font(Font.PLAIN, 14f));
        spinner.setPreferredSize(new Dimension(120, 38));
        return spinner;
    }

    public static JLabel fieldLabel(String text) {
        return label(text, 12f, Font.BOLD, Theme.TEXT_SECONDARY);
    }

    public static void onTextChange(javax.swing.text.JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
    }

    // ------------------------------------------------------------------ pills

    public static JLabel pill(String text, String tone) {
        Color[] colors = toneColors(tone);
        return new PillLabel(text, colors[0], colors[1]);
    }

    private static Color[] toneColors(String tone) {
        if (tone == null) {
            tone = "neutral";
        }
        return switch (tone) {
            case "success" -> new Color[]{Theme.SUCCESS_DARK, Theme.SUCCESS_SOFT};
            case "warning" -> new Color[]{Theme.WARNING_DARK, Theme.WARNING_SOFT};
            case "danger" -> new Color[]{Theme.DANGER_DARK, Theme.DANGER_SOFT};
            case "info" -> new Color[]{new Color(0x1D, 0x4E, 0xD8), Theme.INFO_SOFT};
            case "primary" -> new Color[]{Theme.PRIMARY_DARK, Theme.PRIMARY_SOFT_2};
            case "purple" -> new Color[]{new Color(0x6D, 0x28, 0xD9), Theme.PURPLE_SOFT};
            case "teal" -> new Color[]{new Color(0x0F, 0x76, 0x6E), Theme.TEAL_SOFT};
            case "amber" -> new Color[]{new Color(0xB4, 0x53, 0x09), Theme.AMBER_SOFT};
            case "glass" -> new Color[]{Color.WHITE, new Color(255, 255, 255, 48)};
            default -> new Color[]{new Color(0x47, 0x55, 0x69), new Color(0xF1, 0xF5, 0xF9)};
        };
    }

    public static class PillLabel extends JLabel {
        private final Color background;

        PillLabel(String text, Color foreground, Color background) {
            super(text == null ? "" : text);
            this.background = background;
            setForeground(foreground);
            setFont(font(Font.BOLD, 11.5f));
            setBorder(new EmptyBorder(4, 10, 4, 10));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 999, 999);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ------------------------------------------------------------------ tables

    public static void styleTable(JTable table) {
        table.setRowHeight(46);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(Color.WHITE);
        table.setForeground(Theme.TEXT);
        table.setSelectionBackground(new Color(0xF1, 0xF5, 0xFF));
        table.setSelectionForeground(Theme.TEXT);
        table.setFont(font(Font.PLAIN, 13f));
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowMargin(0);
        table.setFocusable(false);
        table.putClientProperty("terminateEditOnFocusLost", true);

        PaddedRenderer left = new PaddedRenderer(SwingConstants.LEFT, 10, 8);
        PaddedRenderer right = new PaddedRenderer(SwingConstants.RIGHT, 16, 10);
        PaddedRenderer center = new PaddedRenderer(SwingConstants.CENTER, 8, 8);
        table.setDefaultRenderer(Object.class, left);
        table.setDefaultRenderer(String.class, left);
        table.setDefaultRenderer(Number.class, right);
        table.setDefaultRenderer(Integer.class, right);
        table.setDefaultRenderer(Double.class, right);
        table.setDefaultRenderer(BigDecimal.class, right);
        table.setDefaultRenderer(Float.class, right);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 42));
        header.setDefaultRenderer(new HeaderRenderer());
        table.setShowHorizontalLines(false);
    }

    public static <T> void configureTable(JTable table, SimpleTableModel<T> model) {
        table.setModel(model);
        styleTable(table);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        for (int i = 0; i < model.getColumnCount(); i++) {
            TableColumn column = table.getColumnModel().getColumn(i);
            column.setPreferredWidth(model.getColumnDefinition(i).preferredWidth());
        }
    }

    public static void centerColumns(JTable table, int... columns) {
        DefaultTableCellRenderer center = new PaddedRenderer(SwingConstants.CENTER, 6, 6);
        for (int column : columns) {
            if (column >= 0 && column < table.getColumnCount()) {
                table.getColumnModel().getColumn(column).setCellRenderer(center);
            }
        }
    }

    public static void badgeColumn(JTable table, int... columns) {
        for (int column : columns) {
            if (column >= 0 && column < table.getColumnCount()) {
                table.getColumnModel().getColumn(column).setCellRenderer(new edu.campusone.ui.components.BadgeRenderer());
            }
        }
    }

    public static JScrollPane tableScroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
    }

    /** Wraps a tall page inside a transparent, vertically scrollable viewport. */
    public static JScrollPane pageScroll(JComponent pageContent) {
        JScrollPane scroll = new JScrollPane(pageContent);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        return scroll;
    }

    private static final class PaddedRenderer extends DefaultTableCellRenderer {
        private final Border padding;

        PaddedRenderer(int alignment, int leftRight, int vertical) {
            setHorizontalAlignment(alignment);
            padding = new EmptyBorder(vertical, leftRight, vertical, leftRight);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value == null ? "—" : value, isSelected, false, row, column);
            setBorder(padding);
            setFont(font(Font.PLAIN, 13f));
            if (value == null) {
                setForeground(Theme.FAINT);
            } else if (!isSelected) {
                setForeground(Theme.TEXT);
            }
            return this;
        }
    }

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        private final Border border = BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 10, 0, 10));

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setOpaque(true);
            setBackground(Theme.SURFACE_ALT);
            setForeground(Theme.MUTED);
            setFont(font(Font.BOLD, 11.5f));
            setBorder(border);
            setHorizontalAlignment(SwingConstants.LEFT);
            return this;
        }
    }

    // ------------------------------------------------------------------ formatting helpers

    public static String formatMoney(BigDecimal value) {
        if (value == null) {
            return "PKR 0";
        }
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        boolean fractional = value.stripTrailingZeros().scale() > 0;
        nf.setMinimumFractionDigits(fractional ? 2 : 0);
        nf.setMaximumFractionDigits(fractional ? 2 : 0);
        return "PKR " + nf.format(value);
    }

    public static String formatNumber(double value) {
        return String.format(Locale.ENGLISH, "%,.0f", value);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "—" : date.format(DATE_FMT);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "—" : dateTime.format(DATE_TIME_FMT);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "" : time.format(TIME_FMT);
    }

    public static String relativeTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        LocalDateTime now = LocalDateTime.now();
        Duration duration = Duration.between(dateTime, now);
        long minutes = duration.toMinutes();
        if (minutes < 1) {
            return "Just now";
        }
        if (minutes < 60) {
            return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        }
        long hours = duration.toHours();
        if (hours < 24) {
            return hours + (hours == 1 ? " hour ago" : " hours ago");
        }
        LocalDate day = dateTime.toLocalDate();
        LocalDate today = LocalDate.now();
        if (day.equals(today.minusDays(1))) {
            return "Yesterday";
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(day, today);
        if (days < 7) {
            return days + " days ago";
        }
        return day.format(DATE_FMT);
    }

    public static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        if (hour < 17) {
            return "Good afternoon";
        }
        return "Good evening";
    }

    public static LocalDate toLocalDate(Date date) {
        if (date == null) {
            return LocalDate.now();
        }
        if (date instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static Date toDate(LocalDate localDate) {
        return Date.from(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    public static String initials(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return "?";
        }
        String[] raw = fullName.trim().split("\\s+");
        int start = 0;
        if (raw.length > 1) {
            String first = raw[0].toLowerCase(Locale.ENGLISH).replace(".", "");
            if (first.equals("dr") || first.equals("prof") || first.equals("mr")
                    || first.equals("mrs") || first.equals("ms") || first.equals("engr")) {
                start = 1;
            }
        }
        int count = raw.length - start;
        if (count == 1) {
            return raw[start].substring(0, 1).toUpperCase();
        }
        return (raw[start].substring(0, 1) + raw[raw.length - 1].substring(0, 1)).toUpperCase();
    }

    public static Color avatarColor(String seed) {
        Color[] palette = {Theme.PRIMARY, Theme.TEAL, new Color(0xD9, 0x77, 0x06), new Color(0xE1, 0x1D, 0x48),
                new Color(0x02, 0x84, 0xC7), Theme.PURPLE};
        int index = seed == null ? 0 : Math.floorMod(seed.hashCode(), palette.length);
        return palette[index];
    }

    public static String esc(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static JPanel transparentPanel(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    public static Component hgap(int width) {
        return Box.createHorizontalStrut(width);
    }

    public static Component vgap(int height) {
        return Box.createVerticalStrut(height);
    }

    public static JPanel vertical() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    // ------------------------------------------------------------------ app icon

    public static BufferedImage appIconImage(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, Theme.PRIMARY_DARK, size, size, Theme.PURPLE));
        g2.fillRoundRect(0, 0, size, size, Math.round(size * 0.28f), Math.round(size * 0.28f));
        FontIcon cap = FontIcon.of(FontAwesomeSolid.GRADUATION_CAP, Math.round(size * 0.52f), Color.WHITE);
        int x = (size - cap.getIconWidth()) / 2;
        int y = (size - cap.getIconHeight()) / 2;
        cap.paintIcon(null, g2, x, y);
        g2.dispose();
        return image;
    }

    // ------------------------------------------------------------------ flat editor helper for tables

    public static DefaultCellEditor comboEditor(String... values) {
        JComboBox<String> combo = new JComboBox<>(values);
        combo.setFont(font(Font.PLAIN, 13f));
        return new DefaultCellEditor(combo);
    }

    /** Installs FlatLaf Light plus the CampusOne theme defaults. Call once before creating any window. */
    public static void installTheme() {
        com.formdev.flatlaf.FlatLightLaf.setup();
        UIManager.put("defaultFont", font(Font.PLAIN, 14f));
        applyGlobalDefaults();
        UIManager.put("Component.accentColor", Theme.PRIMARY);
        UIManager.put("Component.focusColor", Theme.PRIMARY_SOFT_2);
    }

    public static void applyGlobalDefaults() {
        UIManager.put("Component.arc", 11);
        UIManager.put("Button.arc", 11);
        UIManager.put("Button.borderWidth", 0);
        UIManager.put("Button.focusWidth", 0);
        UIManager.put("Button.innerFocusWidth", 0);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("ProgressBar.arc", 999);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("Component.borderColor", new Color(0xD8, 0xE0, 0xEA));
        UIManager.put("Component.focusedBorderColor", Theme.PRIMARY);
        UIManager.put("Component.focusColor", Theme.PRIMARY_SOFT_2);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 1);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Panel.background", Color.WHITE);
        UIManager.put("Table.focusCellHighlightBorder", BorderFactory.createEmptyBorder());
        UIManager.put("ToolTip.background", Theme.SIDEBAR);
        UIManager.put("ToolTip.foreground", Color.WHITE);
        UIManager.put("defaultFont", new Font(Theme.FONT_FAMILY, Font.PLAIN, 14));
    }

    public static BigDecimal money(String text) {
        try {
            return new BigDecimal(text.trim()).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception ex) {
            return null;
        }
    }
}
