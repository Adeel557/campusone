package edu.campusone.ui;

import edu.campusone.exception.AppException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Window;

/** Central place for success / error / confirmation messages (JOptionPane). */
public final class Notifications {

    private Notifications() {
    }

    private static Component owner(Component parent) {
        if (parent == null) {
            return null;
        }
        Window window = parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent);
        return window == null ? parent : window;
    }

    public static void success(Component parent, String message) {
        JOptionPane.showMessageDialog(owner(parent), message, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(owner(parent), message, "CampusOne", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        String text = (message == null || message.isBlank()) ? "Something went wrong. Please try again." : message;
        JOptionPane.showMessageDialog(owner(parent), text, "Something went wrong", JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component parent, Throwable error) {
        if (error instanceof AppException) {
            error(parent, error.getMessage());
        } else {
            String message = error.getMessage();
            error(parent, "Unexpected error: " + (message == null || message.isBlank()
                    ? error.getClass().getSimpleName() : message));
        }
    }

    public static boolean confirm(Component parent, String message, String title) {
        int result = JOptionPane.showConfirmDialog(owner(parent), message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return result == JOptionPane.YES_OPTION;
    }
}
