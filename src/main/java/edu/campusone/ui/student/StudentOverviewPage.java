package edu.campusone.ui.student;

import edu.campusone.model.AppSession;
import edu.campusone.model.AttendanceSummary;
import edu.campusone.model.Course;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Fee;
import edu.campusone.model.Student;
import edu.campusone.service.AttendanceService;
import edu.campusone.service.CourseService;
import edu.campusone.service.DashboardService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.service.FeeService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BarChartPanel;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.components.StatCard;
import edu.campusone.ui.components.WelcomeBanner;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Student landing dashboard: CGPA, credits, attendance, fees and today's classes. */
public class StudentOverviewPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final MainFrame main;
    private final DashboardService dashboardService = new DashboardService();
    private final EnrollmentService enrollmentService = new EnrollmentService();
    private final CourseService courseService = new CourseService();
    private final FeeService feeService = new FeeService();
    private final AttendanceService attendanceService = new AttendanceService();
    private final JPanel body = Ui.vertical();

    public StudentOverviewPage(AppSession session, MainFrame main) {
        this.session = session;
        this.main = main;
        setOpaque(false);
        setLayout(new BorderLayout());
        JScrollPane scroll = Ui.pageScroll(body);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        body.removeAll();
        Student student = session.getStudent();
        if (student == null) {
            body.add(Ui.label("Student profile not found.", 14f, Font.PLAIN, Theme.MUTED));
            body.revalidate();
            return;
        }
        int studentId = student.getId();
        DashboardService.StudentStats stats = dashboardService.studentStats(studentId);
        List<Enrollment> enrollments = enrollmentService.findByStudentId(studentId);
        List<Course> activeCourses = new ArrayList<>();
        List<Enrollment> graded = new ArrayList<>();
        for (Enrollment e : enrollments) {
            if ("ENROLLED".equals(e.getStatus())) {
                courseService.findById(e.getCourseId()).ifPresent(activeCourses::add);
            }
            if (e.getMarks() != null) {
                graded.add(e);
            }
        }
        activeCourses.sort(Comparator.comparing((Course c) -> c.getStartTime() == null ? LocalTime.MAX : c.getStartTime()));

        body.add(new WelcomeBanner("STUDENT WORKSPACE", Ui.greeting() + ", " + student.getFirstName(),
                (student.getDepartmentName() == null ? "" : student.getDepartmentName() + "  ·  ")
                        + student.getProgram() + "  ·  Semester " + student.getSemester()
                        + "  ·  Roll No " + student.getRollNo(),
                new Color(0x31, 0x2E, 0x81), new Color(0x6D, 0x28, 0xD9)));
        body.add(Ui.vgap(16));

        // ---------------- KPI row ----------------
        String attendanceCaption = stats.attendanceRate() >= 85 ? "Excellent standing"
                : stats.attendanceRate() >= 75 ? "Satisfactory" : "Below 75% requirement";
        StatCard cgpaCard = new StatCard("CGPA", String.format(Locale.ENGLISH, "%.2f", stats.cgpa()),
                "out of 4.00 · " + stats.gradedCourses() + " graded", FontAwesomeSolid.GRADUATION_CAP,
                Theme.PRIMARY, Theme.PRIMARY_SOFT);
        StatCard creditsCard = new StatCard("Current credits", String.valueOf(stats.currentCredits()),
                stats.activeCourses() + " active · " + stats.completedCredits() + " completed cr.",
                FontAwesomeSolid.BOOK_OPEN, Theme.TEAL, Theme.TEAL_SOFT);
        StatCard attendanceCard = new StatCard("Attendance", String.format(Locale.ENGLISH, "%.1f%%", stats.attendanceRate()),
                attendanceCaption, FontAwesomeSolid.CALENDAR_CHECK,
                stats.attendanceRate() >= 75 ? Theme.SUCCESS : Theme.DANGER,
                stats.attendanceRate() >= 75 ? Theme.SUCCESS_SOFT : Theme.DANGER_SOFT);
        boolean hasDues = stats.outstanding() != null && stats.outstanding().compareTo(BigDecimal.ZERO) > 0;
        StatCard duesCard = new StatCard("Outstanding dues", Ui.formatMoney(stats.outstanding()),
                hasDues ? "Pending fee invoices" : "All invoices are cleared", FontAwesomeSolid.MONEY_BILL_WAVE_ALT,
                hasDues ? Theme.WARNING : Theme.SUCCESS, hasDues ? Theme.WARNING_SOFT : Theme.SUCCESS_SOFT);
        body.add(row(new JComponent[]{cgpaCard, creditsCard, attendanceCard, duesCard}, 122, 14));
        body.add(Ui.vgap(16));

        // ---------------- attendance chart + today's classes ----------------
        List<AttendanceSummary> summaries = attendanceService.getStudentSummaries(studentId);
        java.util.Map<String, Double> attendanceData = new java.util.LinkedHashMap<>();
        for (AttendanceSummary summary : summaries) {
            if (summary.getTotalSessions() > 0) {
                attendanceData.put(summary.getCourseCode(), summary.getPercentage());
            }
        }
        BarChartPanel chart = new BarChartPanel("Attendance by course", "Present + late sessions as a share of all sessions",
                attendanceData, 100, "%", 0, Theme.PRIMARY);
        JComponent today = buildTodayCard(activeCourses);
        body.add(pair(chart, today, 292));
        body.add(Ui.vgap(16));

        // ---------------- recent results + quick actions ----------------
        JPanel bottom = new JPanel(new BorderLayout(14, 0));
        bottom.setOpaque(false);
        bottom.add(buildResultsCard(graded), BorderLayout.CENTER);
        bottom.add(buildQuickActions(), BorderLayout.EAST);
        bottom.setAlignmentX(LEFT_ALIGNMENT);
        bottom.setPreferredSize(new Dimension(800, 312));
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 312));
        body.add(bottom);
        body.add(Ui.vgap(8));

        body.revalidate();
        body.repaint();
    }

    private JComponent row(JComponent[] cards, int height, int gap) {
        JPanel panel = new JPanel(new GridLayout(1, cards.length, gap, 0));
        panel.setOpaque(false);
        for (JComponent card : cards) {
            panel.add(card);
        }
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setPreferredSize(new Dimension(800, height));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return panel;
    }

    private JComponent pair(JComponent left, JComponent right, int height) {
        JPanel panel = new JPanel(new GridLayout(1, 2, 14, 0));
        panel.setOpaque(false);
        panel.add(left);
        panel.add(right);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setPreferredSize(new Dimension(800, height));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return panel;
    }

    private JComponent buildTodayCard(List<Course> activeCourses) {
        String todayName = LocalDate.now().getDayOfWeek().name();
        String todayLabel = todayName.charAt(0) + todayName.substring(1).toLowerCase(Locale.ENGLISH);
        List<Course> todays = new ArrayList<>();
        for (Course c : activeCourses) {
            if (todayName.equalsIgnoreCase(c.getScheduleDay())) {
                todays.add(c);
            }
        }

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 14, 20));
        JPanel header = Ui.transparentPanel(new BorderLayout());
        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Today's classes", 15.5f, Font.BOLD, Theme.TEXT));
        titles.add(Box.createVerticalStrut(3));
        titles.add(Ui.label(todayLabel + ", " + Ui.formatDate(LocalDate.now()), 12f, Font.PLAIN, Theme.MUTED));
        header.add(titles, BorderLayout.WEST);
        JLabel countPill = Ui.pill(todays.isEmpty() ? "Free day" : todays.size() + (todays.size() == 1 ? " class" : " classes"),
                todays.isEmpty() ? "success" : "primary");
        header.add(countPill, BorderLayout.EAST);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        card.add(header, BorderLayout.NORTH);

        JPanel list = Ui.vertical();
        if (todays.isEmpty()) {
            JLabel message = new JLabel("<html><div style='width:360px'><b>No classes scheduled for " + todayLabel
                    + "</b><br><span style='color:#64748b'>Use the time to review notes or get ahead on assignments.</span></div></html>");
            message.setFont(Ui.font(Font.PLAIN, 12.5f));
            message.setForeground(Theme.TEXT);
            message.setAlignmentX(Component.LEFT_ALIGNMENT);
            message.setBorder(new EmptyBorder(4, 0, 10, 0));
            list.add(message);
            if (!activeCourses.isEmpty()) {
                JLabel caption = Ui.label("COMING UP THIS WEEK", 10f, Font.BOLD, Theme.FAINT);
                caption.setAlignmentX(Component.LEFT_ALIGNMENT);
                list.add(caption);
                list.add(Box.createVerticalStrut(6));
                for (Course c : activeCourses.subList(0, Math.min(2, activeCourses.size()))) {
                    list.add(compactCourseRow(c));
                    list.add(Box.createVerticalStrut(6));
                }
            }
        } else {
            for (Course c : todays) {
                list.add(compactCourseRow(c));
                list.add(Box.createVerticalStrut(6));
            }
        }
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel compactCourseRow(Course c) {
        JPanel row = new RoundedPanel(new BorderLayout(10, 0), Theme.SURFACE_ALT, 11, Theme.BORDER_SOFT);
        row.setBorder(new EmptyBorder(5, 10, 5, 10));
        JLabel code = Ui.pill(c.getCode(), "primary");
        row.add(code, BorderLayout.WEST);
        JPanel info = Ui.vertical();
        info.add(Ui.label(c.getTitle(), 12.5f, Font.BOLD, Theme.TEXT));
        info.add(Ui.label(c.getScheduleShort() + "  ·  " + (c.getRoom() == null ? "Room TBA" : c.getRoom()), 11f,
                Font.PLAIN, Theme.MUTED));
        row.add(info, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        row.setPreferredSize(new Dimension(360, 46));
        return row;
    }

    private JComponent buildResultsCard(List<Enrollment> graded) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 12, 18));
        JPanel header = Ui.transparentPanel(new BorderLayout());
        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Recent results", 15.5f, Font.BOLD, Theme.TEXT));
        titles.add(Box.createVerticalStrut(2));
        titles.add(Ui.label("Marks and letter grades released so far", 12f, Font.PLAIN, Theme.MUTED));
        header.add(titles, BorderLayout.WEST);
        JButton viewAll = Ui.softButton("Full transcript", FontAwesomeSolid.ARROW_RIGHT);
        viewAll.setFont(Ui.font(Font.BOLD, 12f));
        viewAll.setBorder(new EmptyBorder(7, 12, 7, 12));
        viewAll.addActionListener(e -> main.showPage("grades"));
        header.add(viewAll, BorderLayout.EAST);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        card.add(header, BorderLayout.NORTH);

        List<Enrollment> shown = new ArrayList<>(graded);
        shown.sort(Comparator.comparing((Enrollment e) -> e.getStatus().equals("ENROLLED") ? 0 : 1)
                .thenComparing(Enrollment::getCourseCode));
        if (shown.size() > 5) {
            shown = new ArrayList<>(shown.subList(0, 5));
        }
        SimpleTableModel<Enrollment> model = new SimpleTableModel<>(List.of(
                new SimpleTableModel.Column<>("Code", 85, Enrollment::getCourseCode),
                new SimpleTableModel.Column<>("Course Title", 230, Enrollment::getCourseTitle),
                new SimpleTableModel.Column<>("Marks", 70, e -> String.format(Locale.ENGLISH, "%.1f", e.getMarks())),
                new SimpleTableModel.Column<>("Grade", 60, Enrollment::getGrade),
                new SimpleTableModel.Column<>("Status", 100, Enrollment::getStatus)));
        model.setRows(shown);
        JTable table = new JTable(model);
        Ui.configureTable(table, model);
        table.setRowHeight(40);
        Ui.centerColumns(table, 0, 2, 3);
        Ui.badgeColumn(table, 4);
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        return card;
    }

    private JComponent buildQuickActions() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 18, 16, 18));
        card.setPreferredSize(new Dimension(268, 312));
        JPanel content = Ui.vertical();
        content.add(Ui.label("Quick actions", 15.5f, Font.BOLD, Theme.TEXT));
        content.add(Box.createVerticalStrut(2));
        content.add(Ui.label("Shortcuts for student life", 12f, Font.PLAIN, Theme.MUTED));
        content.add(Box.createVerticalStrut(14));
        content.add(quickButton("View grades & transcript", FontAwesomeSolid.GRADUATION_CAP, "grades"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Check attendance", FontAwesomeSolid.CALENDAR_CHECK, "attendance"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Pay fees online", FontAwesomeSolid.CREDIT_CARD, "finance"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Open weekly timetable", FontAwesomeSolid.CLOCK, "timetable"));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton quickButton(String text, FontAwesomeSolid icon, String pageKey) {
        JButton button = Ui.softButton(text, icon);
        button.setFont(Ui.font(Font.BOLD, 12.5f));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(new EmptyBorder(10, 13, 10, 13));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.addActionListener(e -> main.showPage(pageKey));
        return button;
    }
}
