package edu.campusone.ui.components;

import edu.campusone.ui.Ui;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Paints status-like string cells as soft coloured pills. */
public class BadgeRenderer implements TableCellRenderer {

    private final JPanel wrapper = new JPanel(new GridBagLayout());
    private final JLabel dash = new JLabel("—");
    private final GridBagConstraints gbc = new GridBagConstraints();

    public BadgeRenderer() {
        wrapper.setOpaque(true);
        dash.setForeground(new Color(0x94, 0xA3, 0xB8));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 10, 0, 4);
    }

    public static String pretty(String raw) {
        if (raw == null) {
            return "";
        }
        String key = raw.trim().toUpperCase().replace(' ', '_');
        switch (key) {
            case "ON_LEAVE":
                return "On Leave";
            case "NO_DATA":
                return "No data";
            case "AT_RISK":
                return "At Risk";
            case "ADMINS":
                return "Admins";
            case "TEACHERS":
                return "Faculty";
            default:
                String[] words = key.split("_");
                StringBuilder out = new StringBuilder();
                for (String word : words) {
                    if (word.isEmpty()) {
                        continue;
                    }
                    if (out.length() > 0) {
                        out.append(' ');
                    }
                    out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase());
                }
                return out.toString();
        }
    }

    public static String toneFor(String raw) {
        if (raw == null) {
            return "neutral";
        }
        switch (raw.trim().toUpperCase()) {
            case "ACTIVE":
            case "PAID":
            case "PRESENT":
            case "OPEN":
            case "GOOD":
            case "PASS":
                return "success";
            case "ENROLLED":
                return "primary";
            case "COMPLETED":
                return "teal";
            case "PENDING":
            case "PINNED":
            case "LATE":
            case "WARNING":
            case "ON_LEAVE":
            case "IMPORTANT":
            case "PARTIAL":
                return "warning";
            case "SUSPENDED":
            case "OVERDUE":
            case "ABSENT":
            case "CLOSED":
            case "URGENT":
            case "AT_RISK":
            case "FAIL":
            case "INACTIVE":
                return "danger";
            case "ADMINS":
                return "purple";
            case "STUDENTS":
                return "info";
            case "TEACHERS":
                return "teal";
            case "DROPPED":
            case "ARCHIVED":
            case "EXCUSED":
            case "NO_DATA":
            case "NORMAL":
            case "ALL":
                return "neutral";
            default:
                return "neutral";
        }
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        wrapper.removeAll();
        wrapper.setBackground(isSelected ? table.getSelectionBackground() : table.getBackground());
        if (value == null || value.toString().isBlank()) {
            wrapper.add(dash, gbc);
        } else {
            String raw = value.toString();
            JLabel pill = Ui.pill(pretty(raw), toneFor(raw));
            wrapper.add(pill, gbc);
        }
        return wrapper;
    }
}
