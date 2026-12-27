package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Student;
import edu.campusone.service.DashboardService;
import edu.campusone.service.FeeService;
import edu.campusone.service.StudentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BarChartPanel;
import edu.campusone.ui.components.DonutChartPanel;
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
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Admin landing dashboard: KPIs, charts, recent admissions and quick actions. */
public class AdminOverviewPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final MainFrame main;
    private final DashboardService dashboardService = new DashboardService();
    private final FeeService feeService = new FeeService();
    private final StudentService studentService = new StudentService();

    private final JPanel body = Ui.vertical();

    public AdminOverviewPage(AppSession session, MainFrame main) {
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

        DashboardService.AdminStats stats = dashboardService.adminStats();
        body.add(new WelcomeBanner("ADMINISTRATOR WORKSPACE",
                Ui.greeting() + ", " + session.getDisplayName(),
                "Here is what is happening across CampusOne today. Every figure below is live from PostgreSQL.",
                new Color(0x31, 0x2E, 0x81), Theme.PURPLE));
        body.add(Ui.vgap(16));

        // ---------------- KPI row ----------------
        StatCard studentCard = new StatCard("Total students", String.valueOf(stats.totalStudents()),
                stats.activeStudents() + " active learners", FontAwesomeSolid.USER_GRADUATE, Theme.PRIMARY, Theme.PRIMARY_SOFT);
        StatCard facultyCard = new StatCard("Faculty members", String.valueOf(stats.totalTeachers()),
                "Across " + dashboardService.studentsByDepartment().size() + " departments", FontAwesomeSolid.CHALKBOARD_TEACHER,
                Theme.TEAL, Theme.TEAL_SOFT);
        StatCard courseCard = new StatCard("Courses offered", String.valueOf(stats.totalCourses()),
                stats.openCourses() + " open this semester", FontAwesomeSolid.BOOK_OPEN, Theme.WARNING, Theme.WARNING_SOFT);
        StatCard enrollmentCard = new StatCard("Active enrollments", String.valueOf(stats.activeEnrollments()),
                "This semester", FontAwesomeSolid.CLIPBOARD_LIST, Theme.PURPLE, Theme.PURPLE_SOFT);
        body.add(row(new StatCard[]{studentCard, facultyCard, courseCard, enrollmentCard}, 122, 14));
        body.add(Ui.vgap(16));

        // ---------------- charts row ----------------
        Map<String, Integer> deptData = dashboardService.studentsByDepartment();
        BarChartPanel barChart = new BarChartPanel("Students by department", "Head-count per academic department",
                deptData, 0, "", 0, Theme.PRIMARY);

        FeeService.FeeSummary fees = feeService.summary();
        double billed = fees.totalBilled().doubleValue();
        double collected = fees.totalCollected().doubleValue();
        double outstanding = Math.max(0, fees.totalOutstanding().doubleValue());
        double percent = billed <= 0 ? 0 : Math.min(100, collected * 100.0 / billed);
        List<DonutChartPanel.Slice> slices = new ArrayList<>();
        slices.add(new DonutChartPanel.Slice("Collected", collected, Theme.SUCCESS));
        slices.add(new DonutChartPanel.Slice("Outstanding", outstanding, Theme.WARNING));
        DonutChartPanel donut = new DonutChartPanel("Fee collection", "Collected vs outstanding across all invoices",
                slices, String.format(Locale.ENGLISH, "%.0f%%", percent), "collected");
        body.add(pair(barChart, donut, 292));
        body.add(Ui.vgap(16));

        // ---------------- recent admissions + quick actions ----------------
        JPanel bottom = new JPanel(new BorderLayout(14, 0));
        bottom.setOpaque(false);
        bottom.add(buildRecentCard(), BorderLayout.CENTER);
        bottom.add(buildQuickActions(), BorderLayout.EAST);
        bottom.setAlignmentX(LEFT_ALIGNMENT);
        bottom.setPreferredSize(new Dimension(800, 330));
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        body.add(bottom);
        body.add(Ui.vgap(8));

        body.revalidate();
        body.repaint();
    }

    private JPanel row(JComponent[] cards, int height, int gap) {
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

    private JComponent buildRecentCard() {
        List<Student> recent = studentService.recent(6);
        SimpleTableModel<Student> model = new SimpleTableModel<>(List.of(
                new SimpleTableModel.Column<>("Roll No", 118, Student::getRollNo),
                new SimpleTableModel.Column<>("Student", 140, Student::getFullName),
                new SimpleTableModel.Column<>("Degree Program", 170, Student::getProgram),
                new SimpleTableModel.Column<>("Sem", 48, Student::getSemester),
                new SimpleTableModel.Column<>("CGPA", 58, s -> String.format(Locale.ENGLISH, "%.2f", s.getCgpa())),
                new SimpleTableModel.Column<>("Status", 92, Student::getStatus)));
        JTable table = new JTable(model);
        Ui.configureTable(table, model);
        table.setRowHeight(40);
        Ui.centerColumns(table, 3, 4);
        Ui.badgeColumn(table, 5);

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 12, 18));
        JPanel header = Ui.transparentPanel(new BorderLayout());
        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Recent admissions", 15.5f, Font.BOLD, Theme.TEXT));
        titles.add(Box.createVerticalStrut(2));
        titles.add(Ui.label("The newest students added to the registry", 12f, Font.PLAIN, Theme.MUTED));
        header.add(titles, BorderLayout.WEST);
        JButton viewAll = Ui.softButton("View all students", FontAwesomeSolid.ARROW_RIGHT);
        viewAll.setFont(Ui.font(Font.BOLD, 12f));
        viewAll.setBorder(new EmptyBorder(7, 12, 7, 12));
        viewAll.addActionListener(e -> main.showPage("students"));
        header.add(viewAll, BorderLayout.EAST);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        card.add(header, BorderLayout.NORTH);
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        return card;
    }

    private JComponent buildQuickActions() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 18, 16, 18));
        card.setPreferredSize(new Dimension(268, 330));
        JPanel content = Ui.vertical();
        content.add(Ui.label("Quick actions", 15.5f, Font.BOLD, Theme.TEXT));
        content.add(Box.createVerticalStrut(2));
        content.add(Ui.label("Jump straight into common tasks", 12f, Font.PLAIN, Theme.MUTED));
        content.add(Box.createVerticalStrut(14));
        content.add(quickButton("Enroll or admit a student", FontAwesomeSolid.USER_PLUS, "students"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Manage faculty roster", FontAwesomeSolid.CHALKBOARD_TEACHER, "faculty"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Review fees & invoices", FontAwesomeSolid.MONEY_BILL_WAVE_ALT, "finance"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Publish an announcement", FontAwesomeSolid.BULLHORN, "announcements"));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton quickButton(String text, FontAwesomeSolid icon, String pageKey) {
        JButton button = Ui.softButton(text, icon);
        button.setFont(Ui.font(Font.BOLD, 12.5f));
        button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        button.setBorder(new EmptyBorder(10, 13, 10, 13));
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.addActionListener(e -> main.showPage(pageKey));
        return button;
    }
}
