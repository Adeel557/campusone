package edu.campusone.ui;

import edu.campusone.model.AppSession;
import edu.campusone.model.Role;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.admin.AdminAnnouncementsPage;
import edu.campusone.ui.admin.AdminOverviewPage;
import edu.campusone.ui.admin.CoursesPage;
import edu.campusone.ui.admin.DepartmentsPage;
import edu.campusone.ui.admin.EnrollmentsPage;
import edu.campusone.ui.admin.FacultyPage;
import edu.campusone.ui.admin.FinancePage;
import edu.campusone.ui.admin.StudentsPage;
import edu.campusone.ui.dialogs.ProfileDialog;
import edu.campusone.ui.student.GradesPage;
import edu.campusone.ui.student.StudentAnnouncementsPage;
import edu.campusone.ui.student.StudentAttendancePage;
import edu.campusone.ui.student.StudentCoursesPage;
import edu.campusone.ui.student.StudentFinancePage;
import edu.campusone.ui.student.StudentOverviewPage;
import edu.campusone.ui.student.TimetablePage;
import edu.campusone.ui.teacher.GradebookPage;
import edu.campusone.ui.teacher.TeacherAnnouncementsPage;
import edu.campusone.ui.teacher.TeacherAttendancePage;
import edu.campusone.ui.teacher.TeacherCoursesPage;
import edu.campusone.ui.teacher.TeacherOverviewPage;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.swing.FontIcon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Application shell shown after login: a dark sidebar with role-specific
 * navigation, a white top bar and a lazily-built CardLayout content area.
 */
public class MainFrame extends JFrame {

    private record Nav(String key, String title, String subtitle, FontAwesomeSolid icon, Supplier<JComponent> factory) {
    }

    private final AppSession session;
    private final Map<String, Nav> navs = new LinkedHashMap<>();
    private final Map<String, JComponent> pages = new LinkedHashMap<>();
    private final Map<String, SidebarItem> sidebarItems = new LinkedHashMap<>();
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final JLabel pageTitle = Ui.label("", 21f, Font.BOLD, Theme.TEXT);
    private final JLabel pageSubtitle = Ui.label("", 12.5f, Font.PLAIN, Theme.MUTED);
    private String currentKey;

    public MainFrame(AppSession session) {
        super("CampusOne — University Management Suite");
        this.session = session;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setIconImage(Ui.appIconImage(64));
        java.awt.Rectangle usable = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(1180, usable.width), Math.min(680, usable.height)));
        setSize(Math.min(1440, usable.width), Math.min(900, usable.height));

        registerNavs();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        setContentPane(root);
        root.add(buildSidebar(), BorderLayout.WEST);
        // CENTER (not EAST): the main area must take the remaining width and stretch with the
        // window. With EAST a wide page would keep its preferred width and slide left underneath
        // the sidebar.
        root.add(buildMain(), BorderLayout.CENTER);
        setLocationRelativeTo(null);

        String firstKey = navs.keySet().iterator().next();
        showPage(firstKey);
    }

    public AppSession session() {
        return session;
    }

    // ------------------------------------------------------------------ navigation registry

    private void registerNavs() {
        Role role = session.getRole();
        if (role == Role.ADMIN) {
            addNav("overview", "Dashboard", "A live snapshot of your campus", FontAwesomeSolid.TACHOMETER_ALT,
                    () -> new AdminOverviewPage(session, this));
            addNav("departments", "Departments", "Academic units, buildings and HODs", FontAwesomeSolid.BUILDING,
                    () -> new DepartmentsPage(session, this));
            addNav("students", "Students", "Admissions, profiles and academic standing", FontAwesomeSolid.USER_GRADUATE,
                    () -> new StudentsPage(session, this));
            addNav("faculty", "Faculty", "Teaching staff and department rosters", FontAwesomeSolid.CHALKBOARD_TEACHER,
                    () -> new FacultyPage(session, this));
            addNav("courses", "Courses", "Catalog, schedules and seat capacity", FontAwesomeSolid.BOOK_OPEN,
                    () -> new CoursesPage(session, this));
            addNav("enrollments", "Enrollments", "Registrations, drops and results", FontAwesomeSolid.CLIPBOARD_LIST,
                    () -> new EnrollmentsPage(session, this));
            addNav("announcements", "Announcements", "Publish notices to the right audience", FontAwesomeSolid.BULLHORN,
                    () -> new AdminAnnouncementsPage(session, this));
            addNav("finance", "Finance", "Fee invoices, collections and dues", FontAwesomeSolid.MONEY_BILL_WAVE_ALT,
                    () -> new FinancePage(session, this));
        } else if (role == Role.TEACHER) {
            addNav("overview", "Dashboard", "Your teaching day at a glance", FontAwesomeSolid.TACHOMETER_ALT,
                    () -> new TeacherOverviewPage(session, this));
            addNav("courses", "My Courses", "Classes you are teaching this term", FontAwesomeSolid.BOOK_OPEN,
                    () -> new TeacherCoursesPage(session, this));
            addNav("gradebook", "Gradebook", "Record marks and award letter grades", FontAwesomeSolid.PEN,
                    () -> new GradebookPage(session, this));
            addNav("attendance", "Attendance", "Mark and review daily attendance", FontAwesomeSolid.CALENDAR_CHECK,
                    () -> new TeacherAttendancePage(session, this));
            addNav("announcements", "Announcements", "Notices from the administration", FontAwesomeSolid.BULLHORN,
                    () -> new TeacherAnnouncementsPage(session, this));
        } else {
            addNav("overview", "Dashboard", "Your academic life at a glance", FontAwesomeSolid.TACHOMETER_ALT,
                    () -> new StudentOverviewPage(session, this));
            addNav("courses", "My Courses", "Courses you are enrolled in", FontAwesomeSolid.BOOK_OPEN,
                    () -> new StudentCoursesPage(session, this));
            addNav("grades", "Grades & Transcript", "Results, CGPA and official transcript", FontAwesomeSolid.GRADUATION_CAP,
                    () -> new GradesPage(session, this));
            addNav("attendance", "Attendance", "Session-by-session attendance record", FontAwesomeSolid.CALENDAR_CHECK,
                    () -> new StudentAttendancePage(session, this));
            addNav("timetable", "Timetable", "Your weekly class schedule", FontAwesomeSolid.CLOCK,
                    () -> new TimetablePage(session, this));
            addNav("announcements", "Announcements", "Campus news and notices", FontAwesomeSolid.BULLHORN,
                    () -> new StudentAnnouncementsPage(session, this));
            addNav("finance", "Finance", "Invoices, payments and dues", FontAwesomeSolid.MONEY_BILL_WAVE_ALT,
                    () -> new StudentFinancePage(session, this));
        }
    }

    private void addNav(String key, String title, String subtitle, FontAwesomeSolid icon, Supplier<JComponent> factory) {
        navs.put(key, new Nav(key, title, subtitle, icon, factory));
    }

    // ------------------------------------------------------------------ sidebar

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(256, 900));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new javax.swing.BoxLayout(top, javax.swing.BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(26, 20, 10, 20));

        // brand
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 11, 0));
        brand.setOpaque(false);
        JPanel logo = new RoundedPanel(new GridBagLayout(), Theme.PRIMARY, 13, null);
        logo.setPreferredSize(new Dimension(42, 42));
        logo.add(new JLabel(Ui.icon(FontAwesomeSolid.GRADUATION_CAP, 19, Color.WHITE)));
        brand.add(logo);
        JPanel brandText = Ui.vertical();
        brandText.add(Ui.label("CampusOne", 19f, Font.BOLD, Color.WHITE));
        brandText.add(Ui.label("University Suite", 11f, Font.PLAIN, Theme.SIDEBAR_MUTED));
        brand.add(brandText);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        top.add(brand);
        top.add(Box.createVerticalStrut(30));

        JLabel section = Ui.label("WORKSPACE", 10f, Font.BOLD, Theme.SIDEBAR_MUTED);
        section.setBorder(new EmptyBorder(0, 12, 10, 0));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(section);

        for (Nav nav : navs.values()) {
            SidebarItem item = new SidebarItem(nav.icon(), nav.title());
            item.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    showPage(nav.key());
                }
            });
            sidebarItems.put(nav.key(), item);
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            top.add(item);
            top.add(Box.createVerticalStrut(5));
        }

        JScrollPaneHolder holder = new JScrollPaneHolder(top);
        sidebar.add(holder, BorderLayout.NORTH);
        sidebar.add(buildSidebarFooter(), BorderLayout.SOUTH);
        return sidebar;
    }

    /** A transparent, non-scrolling holder so the nav list stays lightweight. */
    private static final class JScrollPaneHolder extends JPanel {
        JScrollPaneHolder(JComponent child) {
            super(new BorderLayout());
            setOpaque(false);
            add(child, BorderLayout.CENTER);
        }
    }

    private JPanel buildSidebarFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new javax.swing.BoxLayout(footer, javax.swing.BoxLayout.Y_AXIS));
        footer.setBorder(new EmptyBorder(12, 20, 22, 20));

        SidebarItem logout = new SidebarItem(FontAwesomeSolid.SIGN_OUT_ALT, "Sign out");
        logout.setDanger(true);
        logout.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                signOut();
            }
        });
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        footer.add(logout);
        footer.add(Box.createVerticalStrut(14));

        JPanel userCard = new RoundedPanel(new BorderLayout(10, 0), new Color(0x13, 0x1C, 0x30), 14,
                new Color(0x1E, 0x29, 0x3B));
        userCard.setBorder(new EmptyBorder(11, 11, 11, 11));
        userCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        userCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));

        Avatar avatar = new Avatar(session.getDisplayName(), 36);
        userCard.add(avatar, BorderLayout.WEST);
        JPanel names = Ui.vertical();
        names.setBorder(new EmptyBorder(0, 2, 0, 0));
        JLabel name = Ui.label(session.getDisplayName(), 13f, Font.BOLD, Color.WHITE);
        JLabel role = Ui.label(session.getRole().getLabel() + " portal", 11f, Font.PLAIN, Theme.SIDEBAR_MUTED);
        names.add(name);
        names.add(Box.createVerticalStrut(2));
        names.add(role);
        userCard.add(names, BorderLayout.CENTER);
        userCard.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        userCard.setToolTipText("View profile & change password");
        userCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openProfile();
            }
        });

        footer.add(userCard);
        return footer;
    }

    public void openProfile() {
        ProfileDialog dialog = new ProfileDialog(this, session);
        if (dialog.showDialog()) {
            Notifications.success(this, "Your password has been updated successfully.\nUse your new password the next time you sign in.");
        }
    }

    private void signOut() {
        if (!Notifications.confirm(this, "Sign out of CampusOne?", "Sign out")) {
            return;
        }
        new LoginFrame().setVisible(true);
        dispose();
    }

    // ------------------------------------------------------------------ top bar + content

    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BG);

        JPanel topbar = new JPanel(new BorderLayout());
        topbar.setBackground(Color.WHITE);
        topbar.setPreferredSize(new Dimension(1000, 76));
        topbar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(12, 26, 12, 26)));

        JPanel titles = Ui.vertical();
        pageTitle.setBorder(new EmptyBorder(0, 0, 2, 0));
        titles.add(pageTitle);
        titles.add(pageSubtitle);
        topbar.add(titles, BorderLayout.WEST);

        JPanel right = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy", Locale.ENGLISH));
        JLabel dateChip = Ui.label(today, 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
        dateChip.setIcon(Ui.icon(FontAwesomeSolid.CALENDAR_ALT, 14, Theme.PRIMARY));
        dateChip.setIconTextGap(8);
        dateChip.setBorder(new EmptyBorder(8, 13, 8, 13));
        dateChip.setOpaque(true);
        dateChip.setBackground(Theme.SURFACE_ALT);
        right.add(dateChip);

        JPanel who = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        who.add(new Avatar(session.getDisplayName(), 38));
        JPanel whoText = Ui.vertical();
        whoText.add(Ui.label(session.getDisplayName(), 13f, Font.BOLD, Theme.TEXT));
        whoText.add(Ui.label(roleLine(), 11.5f, Font.PLAIN, Theme.MUTED));
        who.add(whoText);
        who.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        who.setToolTipText("View profile & change password");
        who.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openProfile();
            }
        });
        right.add(who);
        topbar.add(right, BorderLayout.EAST);

        content.setBackground(Theme.BG);
        content.setBorder(new EmptyBorder(22, 26, 22, 26));

        main.add(topbar, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);
        return main;
    }

    private String roleLine() {
        return switch (session.getRole()) {
            case ADMIN -> "System Administrator";
            case TEACHER -> session.getTeacher() == null ? "Faculty" : session.getTeacher().getDesignation();
            case STUDENT -> session.getStudent() == null ? "Student" : session.getStudent().getRollNo();
        };
    }

    /** Switches to a page by key, building it on first use and refreshing it every time. */
    public void showPage(String key) {
        Nav nav = navs.get(key);
        if (nav == null) {
            return;
        }
        currentKey = key;
        JComponent page = pages.get(key);
        if (page == null) {
            page = nav.factory().get();
            pages.put(key, page);
            content.add(page, key);
        }
        cardLayout.show(content, key);
        pageTitle.setText(nav.title());
        pageSubtitle.setText(nav.subtitle());
        for (Map.Entry<String, SidebarItem> entry : sidebarItems.entrySet()) {
            entry.getValue().setSelected(entry.getKey().equals(key));
        }
        if (page instanceof Refreshable refreshable) {
            try {
                refreshable.refreshData();
            } catch (Exception ex) {
                Notifications.error(this, "Could not load this page.\n" + friendly(ex));
            }
        }
        // Focus restoration can make a freshly opened page jump to a button halfway down;
        // always start a newly selected page scrolled to the top.
        resetPageScroll(page);
        final JComponent shownPage = page;
        javax.swing.SwingUtilities.invokeLater(() -> resetPageScroll(shownPage));
    }

    /** Scrolls every top-level page scroll pane back to the top. */
    private static void resetPageScroll(JComponent page) {
        for (Component child : page.getComponents()) {
            if (child instanceof javax.swing.JScrollPane scroll) {
                scroll.getVerticalScrollBar().setValue(0);
            }
        }
    }

    public void reloadCurrentPage() {
        if (currentKey != null) {
            showPage(currentKey);
        }
    }

    private static String friendly(Exception ex) {
        return ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
    }

    // ------------------------------------------------------------------ small painted widgets

    /** Circular gradient initials avatar. */
    public static final class Avatar extends JPanel {
        private final String initials;

        public Avatar(String name, int size) {
            initials = Ui.initials(name);
            setOpaque(false);
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color base = Ui.avatarColor(initials);
            g2.setPaint(new java.awt.GradientPaint(0, 0, base.brighter(), getWidth(), getHeight(), base.darker()));
            g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
            g2.setColor(Color.WHITE);
            float fontSize = Math.max(11f, getWidth() * 0.36f);
            g2.setFont(Ui.font(Font.BOLD, fontSize));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(initials)) / 2;
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initials, x, y);
            g2.dispose();
        }
    }

    /** Custom-painted sidebar navigation row with hover and selected states. */
    public static final class SidebarItem extends JPanel {
        private final FontAwesomeSolid icon;
        private final String text;
        private boolean selected;
        private boolean hover;
        private boolean danger;

        public SidebarItem(FontAwesomeSolid icon, String text) {
            this.icon = icon;
            this.text = text;
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(11, 13, 11, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(216, 42));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        public void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        public void setDanger(boolean danger) {
            this.danger = danger;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (selected) {
                g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x5B, 0x54, 0xEC), w, 0, new Color(0x4F, 0x46, 0xE5)));
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else if (hover) {
                g2.setColor(danger ? new Color(0x3A, 0x1D, 0x27) : Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            }
            Color fg = selected ? Color.WHITE : danger ? new Color(0xFC, 0xA5, 0xA5) : Theme.SIDEBAR_TEXT;
            FontIcon fontIcon = FontIcon.of(icon, 15, fg);
            fontIcon.paintIcon(this, g2, 14, (h - fontIcon.getIconHeight()) / 2);
            g2.setColor(fg);
            g2.setFont(Ui.font(selected ? Font.BOLD : Font.PLAIN, 14f));
            java.awt.FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 44, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
