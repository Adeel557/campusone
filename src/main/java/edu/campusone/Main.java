package edu.campusone;

import com.formdev.flatlaf.FlatLightLaf;
import edu.campusone.db.SchemaManager;
import edu.campusone.ui.LoginFrame;
import edu.campusone.ui.Ui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Color;

/**
 * Application entry point.
 *
 * <ol>
 *   <li>Installs the FlatLaf look and feel and CampusOne theme defaults.</li>
 *   <li>Creates the database schema and seeds demo data on the very first run.</li>
 *   <li>Opens the login window on the Swing event dispatch thread.</li>
 * </ol>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            System.setProperty("sun.java2d.uiScale.enabled", "true");
        }
        SwingUtilities.invokeLater(() -> {
            Ui.installTheme();

            if (!ensureDatabase()) {
                System.exit(0);
            }
            try {
                Class<?> taskbar = Class.forName("java.awt.Taskbar");
                Object instance = taskbar.getMethod("getTaskbar").invoke(null);
                if ((Boolean) taskbar.getMethod("isSupported").invoke(instance)) {
                    Class<?> imageClass = Class.forName("java.awt.Image");
                    taskbar.getMethod("setIconImage", imageClass).invoke(instance, Ui.appIconImage(64));
                }
            } catch (Exception ignored) {
                // Taskbar integration is cosmetic only.
            }
            new LoginFrame().setVisible(true);
        });
    }

    private static boolean ensureDatabase() {
        while (true) {
            try {
                SchemaManager.initialize();
                return true;
            } catch (Exception ex) {
                String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
                Object[] options = {"Retry", "Exit"};
                int choice = JOptionPane.showOptionDialog(null,
                        "CampusOne could not prepare the database.\n\n" + message
                                + "\n\nTip: run start-db.bat in the project folder, or update db.properties.",
                        "Database connection problem", JOptionPane.DEFAULT_OPTION, JOptionPane.ERROR_MESSAGE,
                        null, options, options[0]);
                if (choice != 0) {
                    return false;
                }
            }
        }
    }
}
