package edu.campusone.ui.dialogs;

import edu.campusone.model.AppSession;
import edu.campusone.model.Person;
import edu.campusone.model.Role;
import edu.campusone.model.Student;
import edu.campusone.model.Teacher;
import edu.campusone.service.AuthService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BadgeRenderer;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Profile summary and password-change dialog shared by Admin, Teacher and Student portals.
 * Uses {@link Person} polymorphism to render the active profile header.
 */
public class ProfileDialog extends FormDialog {

    private final AuthService authService = new AuthService();
    private final AppSession session;

    private final JPasswordField currentPassword = Ui.passwordField("Enter current password");
    private final JPasswordField newPassword = Ui.passwordField("At least 8 characters");
    private final JPasswordField confirmPassword = Ui.passwordField("Re-enter new password");

    public ProfileDialog(Window owner, AppSession session) {
        super(owner, "My profile & security",
                "Review your university account details or update your portal password.",
                FontAwesomeSolid.USER_CIRCLE, Theme.PRIMARY, Theme.PRIMARY_SOFT, 590, "Update password");
        this.session = session;

        addWideComponent(buildIdentityCard(), 0);
        addWideComponent(buildDetailsGrid(), 1);
        addWideComponent(sectionHeading("Change password"), 2);
        addField("Current password", currentPassword, 0, 3, 2);
        addField("New password", newPassword, 0, 4);
        addField("Confirm new password", confirmPassword, 1, 4);
        addWideComponent(note("Passwords are stored using salted <b>PBKDF2-HMAC-SHA256</b> hashing. "
                + "Use at least 8 characters mixing letters and numbers."), 5);
    }

    private JPanel buildIdentityCard() {
        Person person = session.getPerson();
        RoundedPanel card = new RoundedPanel(new BorderLayout(14, 0), Theme.SURFACE_ALT, 14, Theme.BORDER);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.add(new MainFrame.Avatar(session.getDisplayName(), 52), BorderLayout.WEST);

        JPanel info = Ui.vertical();
        info.add(Ui.label(session.getDisplayName(), 17f, Font.BOLD, Theme.TEXT));
        info.add(Box.createVerticalStrut(2));
        String code = person != null ? person.getProfileCode() : session.getRole().getLabel();
        info.add(Ui.label(code + "  ·  " + session.getUser().getEmail(), 12.5f, Font.PLAIN, Theme.MUTED));
        card.add(info, BorderLayout.CENTER);

        String roleTone = switch (session.getRole()) {
            case ADMIN -> "primary";
            case TEACHER -> "teal";
            case STUDENT -> "amber";
        };
        JPanel pillWrap = Ui.transparentPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
        pillWrap.add(Ui.pill(session.getRole().getLabel(), roleTone));
        card.add(pillWrap, BorderLayout.EAST);
        return card;
    }

    private JPanel buildDetailsGrid() {
        RoundedPanel box = new RoundedPanel(new GridLayout(0, 2, 14, 10), java.awt.Color.WHITE, 12, Theme.BORDER);
        box.setBorder(new EmptyBorder(14, 16, 14, 16));

        if (session.getRole() == Role.STUDENT && session.getStudent() != null) {
            Student s = session.getStudent();
            box.add(detailItem("Department", orDash(s.getDepartmentName())));
            box.add(detailItem("Degree program", orDash(s.getProgram())));
            box.add(detailItem("Semester / Batch", "Semester " + s.getSemester() + " · " + orDash(s.getBatch())));
            box.add(detailItem("CGPA", String.format(Locale.ENGLISH, "%.2f / 4.00", s.getCgpa())));
            box.add(detailItem("Phone", orDash(s.getPhone())));
            box.add(detailItem("Status", BadgeRenderer.pretty(s.getStatus())));
        } else if (session.getRole() == Role.TEACHER && session.getTeacher() != null) {
            Teacher t = session.getTeacher();
            box.add(detailItem("Department", orDash(t.getDepartmentName())));
            box.add(detailItem("Designation", orDash(t.getDesignation())));
            box.add(detailItem("Qualification", orDash(t.getQualification())));
            box.add(detailItem("Office / cabin", orDash(t.getOffice())));
            box.add(detailItem("Phone", orDash(t.getPhone())));
            box.add(detailItem("Status", BadgeRenderer.pretty(t.getStatus())));
        } else {
            box.add(detailItem("Access level", "Full System Administrator"));
            box.add(detailItem("Portal status", "Active"));
        }
        LocalDateTime lastLogin = authService.lastLoginAt(session.getUserId());
        box.add(detailItem("Last signed in", lastLogin == null ? "This session" : Ui.formatDateTime(lastLogin)));
        box.add(detailItem("Account ID", session.getPerson() == null ? "USR-" + session.getUserId()
                : session.getPerson().getProfileCode()));
        return box;
    }

    private static JPanel detailItem(String label, String value) {
        JPanel p = Ui.vertical();
        p.add(Ui.label(label.toUpperCase(Locale.ENGLISH), 9.5f, Font.BOLD, Theme.FAINT));
        p.add(Box.createVerticalStrut(2));
        p.add(Ui.label(value, 12.5f, Font.BOLD, Theme.TEXT));
        return p;
    }

    private static JLabel sectionHeading(String text) {
        JLabel label = Ui.label(text, 14f, Font.BOLD, Theme.TEXT);
        label.setBorder(new EmptyBorder(4, 0, 0, 0));
        return label;
    }

    private static String orDash(String text) {
        return text == null || text.isBlank() ? "—" : text;
    }

    @Override
    protected boolean onSave() {
        String current = new String(currentPassword.getPassword());
        String next = new String(newPassword.getPassword());
        String confirm = new String(confirmPassword.getPassword());
        authService.changePassword(session.getUserId(), current, next, confirm);
        return true;
    }
}
