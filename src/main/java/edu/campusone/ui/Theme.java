package edu.campusone.ui;

import java.awt.Color;
import java.awt.Font;

/** Central colour palette and typography for the whole application. */
public final class Theme {

    public static final Color BG = new Color(0xF4, 0xF6, 0xFB);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SURFACE_ALT = new Color(0xF8, 0xFA, 0xFC);
    public static final Color SIDEBAR = new Color(0x0B, 0x12, 0x20);
    public static final Color SIDEBAR_HOVER = new Color(0x16, 0x21, 0x36);
    public static final Color SIDEBAR_TEXT = new Color(0xCB, 0xD5, 0xE1);
    public static final Color SIDEBAR_MUTED = new Color(0x7C, 0x8A, 0xA3);

    public static final Color PRIMARY = new Color(0x4F, 0x46, 0xE5);
    public static final Color PRIMARY_DARK = new Color(0x43, 0x38, 0xCA);
    public static final Color PRIMARY_DEEP = new Color(0x37, 0x30, 0xA3);
    public static final Color PRIMARY_SOFT = new Color(0xEE, 0xF2, 0xFF);
    public static final Color PRIMARY_SOFT_2 = new Color(0xE0, 0xE7, 0xFF);

    public static final Color TEXT = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXT_SECONDARY = new Color(0x47, 0x55, 0x69);
    public static final Color MUTED = new Color(0x64, 0x74, 0x8B);
    public static final Color FAINT = new Color(0x94, 0xA3, 0xB8);
    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color BORDER_SOFT = new Color(0xEE, 0xF2, 0xF7);
    public static final Color BORDER_STRONG = new Color(0xCB, 0xD5, 0xE1);

    public static final Color SUCCESS = new Color(0x16, 0xA3, 0x4A);
    public static final Color SUCCESS_DARK = new Color(0x15, 0x80, 0x3D);
    public static final Color SUCCESS_SOFT = new Color(0xDC, 0xFC, 0xE7);
    public static final Color WARNING = new Color(0xD9, 0x77, 0x06);
    public static final Color WARNING_DARK = new Color(0xB4, 0x53, 0x09);
    public static final Color WARNING_SOFT = new Color(0xFE, 0xF3, 0xC7);
    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);
    public static final Color DANGER_DARK = new Color(0xB9, 0x1C, 0x1C);
    public static final Color DANGER_SOFT = new Color(0xFE, 0xE2, 0xE2);
    public static final Color INFO = new Color(0x25, 0x63, 0xEB);
    public static final Color INFO_SOFT = new Color(0xDB, 0xEA, 0xFE);
    public static final Color PURPLE = new Color(0x7C, 0x3A, 0xED);
    public static final Color PURPLE_SOFT = new Color(0xED, 0xE9, 0xFE);
    public static final Color TEAL = new Color(0x0D, 0x94, 0x88);
    public static final Color TEAL_SOFT = new Color(0xCC, 0xFB, 0xF1);
    public static final Color AMBER = new Color(0xF5, 0x9E, 0x0B);
    public static final Color AMBER_SOFT = new Color(0xFE, 0xF3, 0xC7);
    public static final Color ROSE = new Color(0xE1, 0x1D, 0x48);
    public static final Color ROSE_SOFT = new Color(0xFF, 0xE4, 0xE6);
    public static final Color SKY = new Color(0x02, 0x84, 0xC7);
    public static final Color SKY_SOFT = new Color(0xE0, 0xF2, 0xFE);

    public static final String FONT_FAMILY = pickFont();
    public static final int RADIUS = 16;

    private Theme() {
    }

    private static String pickFont() {
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Display", "Helvetica Neue", "SansSerif"};
        String[] available = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String candidate : preferred) {
            for (String family : available) {
                if (family.equalsIgnoreCase(candidate)) {
                    return family;
                }
            }
        }
        return Font.SANS_SERIF;
    }

    public static Color alpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, alpha)));
    }
}
