package edu.campusone.ui;

import com.formdev.flatlaf.FlatClientProperties;
import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.AppSession;
import edu.campusone.service.AuthService;
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.util.concurrent.ExecutionException;

/**
 * Split-screen sign-in window: a gradient brand panel on the left and the
 * authentication form on the right. Credentials are verified on a background
 * thread so the UI stays responsive while PBKDF2 hashing runs.
 */
public class LoginFrame extends JFrame {

    private static final String[] FEATURES = {
            "Role-based portals for administrators, faculty and students",
            "Live enrolment, gradebook and attendance management",
            "Fee invoices, receipts and printable transcripts",
    };

    private final JTextField emailField = Ui.field("you@campusone.edu");
    private final JPasswordField passwordField = Ui.passwordField("Enter your password");
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton signInButton = Ui.primaryButton("Sign in to your portal", FontAwesomeSolid.SIGN_IN_ALT);
    private final JLabel statusDot = new JLabel("Checking campus database…");
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        super("CampusOne — Sign in");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImage(Ui.appIconImage(64));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        setContentPane(root);
        root.add(new BrandPanel(), BorderLayout.WEST);
        root.add(buildFormPanel(), BorderLayout.CENTER);

        emailField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON,
                Ui.icon(FontAwesomeSolid.ENVELOPE, 15, Theme.FAINT));
        emailField.setPreferredSize(new Dimension(380, 44));
        passwordField.setPreferredSize(new Dimension(380, 44));

        getRootPane().setDefaultButton(signInButton);
        signInButton.addActionListener(e -> attemptLogin());
        java.awt.Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1140, usable.width), Math.min(700, usable.height));
        setMinimumSize(new Dimension(Math.min(1060, usable.width), Math.min(640, usable.height)));
        setLocationRelativeTo(null);
        checkDatabase();
    }

    // ------------------------------------------------------------------ brand panel

    private static final class BrandPanel extends JPanel {
        BrandPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(476, 720));
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(42, 44, 34, 40));

            JPanel top = Ui.vertical();
            JPanel logoRow = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            JPanel logo = new RoundedPanel(new GridBagLayout(), new Color(255, 255, 255, 36), 14,
                    new Color(255, 255, 255, 70));
            logo.setPreferredSize(new Dimension(46, 46));
            logo.add(new JLabel(Ui.icon(FontAwesomeSolid.GRADUATION_CAP, 21, Color.WHITE)));
            logoRow.add(logo);
            JPanel brandText = Ui.vertical();
            brandText.add(Ui.label("CampusOne", 20f, Font.BOLD, Color.WHITE));
            brandText.add(Ui.label("UNIVERSITY MANAGEMENT SUITE", 9.5f, Font.BOLD, new Color(0xC7, 0xD2, 0xFE)));
            logoRow.add(brandText);
            logoRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            logoRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
            top.add(logoRow);
            top.add(Box.createVerticalStrut(74));

            JLabel headline = new JLabel("<html>One campus.<br>One connected<br>experience.</html>");
            headline.setFont(Ui.font(Font.BOLD, 41f));
            headline.setForeground(Color.WHITE);
            headline.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(headline);
            top.add(Box.createVerticalStrut(18));

            JTextArea blurb = Ui.wrapText("Manage students, faculty, courses, attendance and finance from a single "
                    + "secure workspace built for the whole university.", 350, 15f, Font.PLAIN, new Color(0xD4, 0xDC, 0xFF));
            blurb.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(blurb);
            top.add(Box.createVerticalStrut(38));

            for (String feature : FEATURES) {
                JPanel row = Ui.transparentPanel(new BorderLayout(12, 0));
                JLabel check = new JLabel(Ui.icon(FontAwesomeSolid.CHECK_CIRCLE, 17, new Color(0xC7, 0xD2, 0xFE)));
                check.setVerticalAlignment(SwingConstants.TOP);
                check.setBorder(new EmptyBorder(2, 0, 0, 0));
                row.add(check, BorderLayout.WEST);
                JTextArea text = Ui.wrapText(feature, 345, 13.5f, Font.PLAIN, new Color(0xE0, 0xE7, 0xFF));
                row.add(text, BorderLayout.CENTER);
                row.setAlignmentX(Component.LEFT_ALIGNMENT);
                int rowH = Math.max(26, text.getPreferredSize().height + 2);
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, rowH));
                top.add(row);
                top.add(Box.createVerticalStrut(10));
            }
            add(top, BorderLayout.NORTH);

            JLabel version = Ui.label("CampusOne v1.0.0  ·  Java Swing + PostgreSQL", 12f, Font.PLAIN,
                    new Color(0xA5, 0xB4, 0xFC));
            add(version, BorderLayout.SOUTH);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, new Color(0x1E, 0x1B, 0x4B), w, h, new Color(0x4F, 0x46, 0xE5)));
            g2.fillRect(0, 0, w, h);

            // Soft glowing geometry for a premium, layered backdrop.
            g2.setColor(new Color(124, 58, 237, 95));
            g2.fillOval(w - 250, -160, 420, 420);
            g2.setColor(new Color(99, 102, 241, 70));
            g2.fillOval(-140, h - 250, 360, 360);
            g2.setColor(new Color(255, 255, 255, 16));
            g2.fillOval(w - 170, h - 230, 250, 250);

            g2.setColor(new Color(255, 255, 255, 34));
            int[][] dots = {{w - 70, 150}, {w - 48, 150}, {w - 70, 172}, {w - 48, 172}};
            for (int[] dot : dots) {
                g2.fillOval(dot[0], dot[1], 7, 7);
            }

            FontIcon cap = FontIcon.of(FontAwesomeSolid.GRADUATION_CAP, 230, new Color(255, 255, 255, 20));
            cap.paintIcon(this, g2, w - 300, h - 320);
            g2.dispose();
        }
    }

    // ------------------------------------------------------------------ form panel

    private JPanel buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(new EmptyBorder(30, 40, 30, 40));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(400, 600));

        JLabel chip = Ui.pill("SECURE PORTAL", "primary");
        chip.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(chip);
        form.add(Box.createVerticalStrut(16));

        JLabel heading = Ui.label("Welcome back", 30f, Font.BOLD, Theme.TEXT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(heading);
        form.add(Box.createVerticalStrut(6));

        JTextArea sub = Ui.wrapText("Sign in with your university email to open your personalised dashboard.",
                370, 14f, Font.PLAIN, Theme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(sub);
        form.add(Box.createVerticalStrut(28));

        form.add(fieldBlock("University email", emailField));
        form.add(Box.createVerticalStrut(16));
        form.add(fieldBlock("Password", passwordField));
        form.add(Box.createVerticalStrut(8));

        errorLabel.setFont(Ui.font(Font.PLAIN, 12.5f));
        errorLabel.setForeground(Theme.DANGER);
        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(errorLabel);
        form.add(Box.createVerticalStrut(12));

        signInButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        signInButton.setPreferredSize(new Dimension(380, 46));
        signInButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(signInButton);
        form.add(Box.createVerticalStrut(26));

        JPanel divider = Ui.transparentPanel(new BorderLayout(12, 0));
        divider.add(Ui.label("TRY A DEMO ACCOUNT", 10.5f, Font.BOLD, Theme.FAINT), BorderLayout.WEST);
        divider.add(hline(), BorderLayout.CENTER);
        divider.setAlignmentX(Component.LEFT_ALIGNMENT);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        form.add(divider);
        form.add(Box.createVerticalStrut(12));

        JPanel demoRow = Ui.transparentPanel(new java.awt.GridLayout(1, 3, 10, 0));
        demoRow.add(demoButton("Administrator", "Admin", FontAwesomeSolid.USER_SHIELD, "admin@campusone.edu", "Admin@123", "primary"));
        demoRow.add(demoButton("Faculty", "Teacher", FontAwesomeSolid.CHALKBOARD_TEACHER, "ayesha.khan@campusone.edu", "Teacher@123", "teal"));
        demoRow.add(demoButton("Student", "Student", FontAwesomeSolid.USER_GRADUATE, "hamza.ali@campusone.edu", "Student@123", "amber"));
        demoRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        demoRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        form.add(demoRow);
        form.add(Box.createVerticalStrut(10));

        JLabel hint = Ui.label("Passwords: Admin@123 · Teacher@123 · Student@123", 11.5f, Font.PLAIN, Theme.FAINT);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(hint);
        form.add(Box.createVerticalStrut(30));

        JPanel statusRow = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statusDot.setFont(Ui.font(Font.PLAIN, 12f));
        statusDot.setForeground(Theme.MUTED);
        statusDot.setIcon(Ui.icon(FontAwesomeSolid.CIRCLE, 8, Theme.FAINT));
        statusDot.setIconTextGap(7);
        statusRow.add(statusDot);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        form.add(statusRow);

        panel.add(form);
        return panel;
    }

    /** Thin horizontal rule that stays vertically centred when stretched by a BorderLayout. */
    private static JComponent hline() {
        JPanel line = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.BORDER);
                g.fillRect(0, getHeight() / 2, getWidth(), 1);
            }
        };
        line.setOpaque(false);
        line.setPreferredSize(new Dimension(10, 16));
        return line;
    }

    private static JPanel fieldBlock(String labelText, JComponent field) {
        JPanel block = new JPanel(new BorderLayout(0, 6));
        block.setOpaque(false);
        block.add(Ui.fieldLabel(labelText), BorderLayout.NORTH);
        block.add(field, BorderLayout.CENTER);
        block.setAlignmentX(Component.LEFT_ALIGNMENT);
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
        return block;
    }

    private JButton demoButton(String label, String role, FontAwesomeSolid icon, String email, String password,
                               String tone) {
        Color fg;
        Color bg;
        Color hover;
        switch (tone) {
            case "teal" -> {
                fg = new Color(0x0F, 0x76, 0x6E);
                bg = Theme.TEAL_SOFT;
                hover = new Color(0x99, 0xF6, 0xE4);
            }
            case "amber" -> {
                fg = Theme.WARNING_DARK;
                bg = Theme.AMBER_SOFT;
                hover = new Color(0xFD, 0xE6, 0x8A);
            }
            default -> {
                fg = Theme.PRIMARY_DARK;
                bg = Theme.PRIMARY_SOFT;
                hover = Theme.PRIMARY_SOFT_2;
            }
        }
        JButton button = new JButton("<html><center><b>" + label + "</b><br><span style='font-size:8px'>" + role
                + "</span></center></html>");
        button.setFont(Ui.font(Font.PLAIN, 11.5f));
        button.setForeground(fg);
        button.setIcon(Ui.icon(icon, 15, fg));
        button.setIconTextGap(7);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(8, 10, 8, 8));
        button.putClientProperty(FlatClientProperties.STYLE, "background: #" + hex(bg) + "; hoverBackground: #"
                + hex(hover) + "; pressedBackground: #" + hex(hover) + "; foreground: #" + hex(fg) + ";");
        button.addActionListener(e -> {
            emailField.setText(email);
            passwordField.setText(password);
            errorLabel.setText(" ");
            signInButton.requestFocusInWindow();
        });
        return button;
    }

    private static String hex(Color c) {
        return String.format("%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    // ------------------------------------------------------------------ actions

    private void checkDatabase() {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return Database.ping();
            }

            @Override
            protected void done() {
                boolean ok = false;
                try {
                    ok = get();
                } catch (Exception ignored) {
                    // treated as offline
                }
                if (ok) {
                    statusDot.setText("Connected to the campus database · PostgreSQL");
                    statusDot.setIcon(Ui.icon(FontAwesomeSolid.CIRCLE, 8, Theme.SUCCESS));
                    statusDot.setForeground(new Color(0x15, 0x80, 0x3D));
                } else {
                    statusDot.setText("Database offline — start PostgreSQL (start-db.bat) and reopen the app");
                    statusDot.setIcon(Ui.icon(FontAwesomeSolid.EXCLAMATION_CIRCLE, 11, Theme.DANGER));
                    statusDot.setForeground(Theme.DANGER);
                }
            }
        }.execute();
    }

    private void attemptLogin() {
        String email = emailField.getText() == null ? "" : emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty()) {
            showError("Please enter your university email address.");
            emailField.requestFocusInWindow();
            return;
        }
        if (password.isEmpty()) {
            showError("Please enter your password.");
            passwordField.requestFocusInWindow();
            return;
        }
        errorLabel.setText(" ");
        signInButton.setEnabled(false);
        signInButton.setText("Signing in…");
        signInButton.setIcon(Ui.icon(FontAwesomeSolid.SPINNER, 15, Color.WHITE));

        new SwingWorker<AppSession, Void>() {
            @Override
            protected AppSession doInBackground() {
                return authService.login(email, password);
            }

            @Override
            protected void done() {
                signInButton.setEnabled(true);
                signInButton.setText("Sign in to your portal");
                signInButton.setIcon(Ui.icon(FontAwesomeSolid.SIGN_IN_ALT, 15, Color.WHITE));
                try {
                    AppSession session = get();
                    openMain(session);
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    if (cause instanceof AppException) {
                        showError(cause.getMessage());
                    } else {
                        showError("Could not sign in right now. " + (cause.getMessage() == null ? "" : cause.getMessage()));
                    }
                    passwordField.selectAll();
                    passwordField.requestFocusInWindow();
                } catch (Exception ex) {
                    showError("Could not sign in right now. Please try again.");
                }
            }
        }.execute();
    }

    private void openMain(AppSession session) {
        MainFrame main = new MainFrame(session);
        main.setVisible(true);
        dispose();
    }

    private void showError(String message) {
        errorLabel.setText("<html>" + Ui.esc(message) + "</html>");
    }
}
