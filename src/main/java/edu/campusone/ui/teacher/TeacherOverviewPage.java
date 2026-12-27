package edu.campusone.ui.teacher;

import edu.campusone.model.AppSession;
import edu.campusone.model.Course;
import edu.campusone.model.Teacher;
import edu.campusone.service.CourseService;
import edu.campusone.service.DashboardService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BarChartPanel;
import edu.campusone.ui.components.DonutChartPanel;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.StatCard;
import edu.campusone.ui.components.WelcomeBanner;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Faculty landing dashboard. */
public class TeacherOverviewPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final MainFrame main;
    private final DashboardService dashboardService = new DashboardService();
    private final CourseService courseService = new CourseService();
    private final JPanel body = Ui.vertical();

    public TeacherOverviewPage(AppSession session, MainFrame main) {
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
        Teacher teacher = session.getTeacher();
        if (teacher == null) {
            body.add(Ui.label("Faculty profile not found.", 14f, Font.PLAIN, Theme.MUTED));
            body.revalidate();
            return;
        }
        DashboardService.TeacherStats stats = dashboardService.teacherStats(teacher.getId());
        List<Course> courses = courseService.findByTeacherId(teacher.getId());
        int students = stats.myStudents();

        body.add(new WelcomeBanner("FACULTY WORKSPACE", Ui.greeting() + ", " + session.getDisplayName(),
                "You teach " + stats.myCourses() + (stats.myCourses() == 1 ? " course" : " courses") + " to "
                        + students + (students == 1 ? " student" : " students") + " this semester. "
                        + (stats.pendingGrades() > 0 ? stats.pendingGrades() + " marks are still pending." : "All marks are up to date."),
                new Color(0x11, 0x5E, 0x59), new Color(0x0D, 0x94, 0x88)));
        body.add(Ui.vgap(16));

        StatCard coursesCard = new StatCard("My courses", String.valueOf(stats.myCourses()), "Assigned this semester",
                FontAwesomeSolid.BOOK_OPEN, Theme.PRIMARY, Theme.PRIMARY_SOFT);
        StatCard studentsCard = new StatCard("My students", String.valueOf(stats.myStudents()), "Across your courses",
                FontAwesomeSolid.USERS, Theme.TEAL, Theme.TEAL_SOFT);
        StatCard attendanceCard = new StatCard("Attendance rate", String.format(Locale.ENGLISH, "%.1f%%", stats.attendanceRate()),
                "Present or late", FontAwesomeSolid.CALENDAR_CHECK, Theme.SUCCESS, Theme.SUCCESS_SOFT);
        StatCard gradingCard = new StatCard("Graded entries", String.valueOf(stats.gradedEntries()),
                stats.pendingGrades() + " still pending", FontAwesomeSolid.PEN, Theme.PURPLE, Theme.PURPLE_SOFT);
        body.add(row(new JComponent[]{coursesCard, studentsCard, attendanceCard, gradingCard}, 122, 14));
        body.add(Ui.vgap(16));

        Map<String, Integer> gradeDist = dashboardService.gradeDistributionForTeacher(teacher.getId());
        BarChartPanel bar = new BarChartPanel("Grade distribution", "Letter grades awarded across your courses",
                gradeDist, 0, "", 0, Theme.TEAL);
        int total = stats.gradedEntries() + stats.pendingGrades();
        double percent = total == 0 ? 0 : stats.gradedEntries() * 100.0 / total;
        List<DonutChartPanel.Slice> slices = new ArrayList<>();
        slices.add(new DonutChartPanel.Slice("Graded", stats.gradedEntries(), Theme.SUCCESS));
        slices.add(new DonutChartPanel.Slice("Pending", stats.pendingGrades(), Theme.WARNING));
        DonutChartPanel donut = new DonutChartPanel("Grading progress", "Marks recorded vs still pending",
                slices, String.format(Locale.ENGLISH, "%.0f%%", percent), "graded", false);
        body.add(pair(bar, donut, 292));
        body.add(Ui.vgap(16));

        JPanel bottom = new JPanel(new BorderLayout(14, 0));
        bottom.setOpaque(false);
        bottom.add(buildCoursesCard(courses), BorderLayout.CENTER);
        bottom.add(buildQuickActions(), BorderLayout.EAST);
        bottom.setAlignmentX(LEFT_ALIGNMENT);
        bottom.setPreferredSize(new Dimension(800, 318));
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 318));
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

    private JComponent buildCoursesCard(List<Course> courses) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 12, 18));
        JPanel header = Ui.transparentPanel(new BorderLayout());
        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Your courses this semester", 15.5f, Font.BOLD, Theme.TEXT));
        titles.add(Box.createVerticalStrut(2));
        titles.add(Ui.label("Schedule, room and class size at a glance", 12f, Font.PLAIN, Theme.MUTED));
        header.add(titles, BorderLayout.WEST);
        JButton viewAll = Ui.softButton("Manage courses", FontAwesomeSolid.ARROW_RIGHT);
        viewAll.setFont(Ui.font(Font.BOLD, 12f));
        viewAll.setBorder(new EmptyBorder(7, 12, 7, 12));
        viewAll.addActionListener(e -> main.showPage("courses"));
        header.add(viewAll, BorderLayout.EAST);
        header.setBorder(new EmptyBorder(0, 0, 8, 0));
        card.add(header, BorderLayout.NORTH);

        JPanel list = Ui.vertical();
        if (courses.isEmpty()) {
            JLabel empty = Ui.label("No courses are assigned to you yet.", 13.5f, Font.PLAIN, Theme.MUTED);
            empty.setBorder(new EmptyBorder(30, 6, 0, 0));
            list.add(empty);
        }
        int shown = 0;
        for (Course c : courses) {
            if (shown++ >= 4) {
                break;
            }
            JPanel row = Ui.transparentPanel(new BorderLayout(12, 0));
            row.setBorder(new EmptyBorder(9, 2, 9, 2));
            JLabel codePill = Ui.pill(c.getCode(), "primary");
            JPanel pillWrap = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            pillWrap.add(codePill);
            row.add(pillWrap, BorderLayout.WEST);

            JPanel info = Ui.vertical();
            JLabel title = Ui.label(c.getTitle(), 13.5f, Font.BOLD, Theme.TEXT);
            JLabel meta = Ui.label(c.getScheduleShort() + "  ·  " + (c.getRoom() == null ? "Room TBA" : c.getRoom())
                    + "  ·  " + c.getCreditHours() + " credit hours", 12f, Font.PLAIN, Theme.MUTED);
            info.add(title);
            info.add(Box.createVerticalStrut(1));
            info.add(meta);
            row.add(info, BorderLayout.CENTER);

            JLabel seats = Ui.label(c.getEnrolledCount() + " / " + c.getCapacity() + " enrolled", 12f, Font.BOLD,
                    Theme.TEXT_SECONDARY);
            seats.setHorizontalAlignment(SwingConstants.RIGHT);
            row.add(seats, BorderLayout.EAST);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
            list.add(row);
            if (shown < courses.size() && shown < 4) {
                JPanel line = new JPanel();
                line.setBackground(Theme.BORDER_SOFT);
                line.setPreferredSize(new Dimension(10, 1));
                line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                line.setAlignmentX(LEFT_ALIGNMENT);
                list.add(line);
            }
        }
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildQuickActions() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 18, 16, 18));
        card.setPreferredSize(new Dimension(268, 318));
        JPanel content = Ui.vertical();
        content.add(Ui.label("Quick actions", 15.5f, Font.BOLD, Theme.TEXT));
        content.add(Box.createVerticalStrut(2));
        content.add(Ui.label("Everything you need for class", 12f, Font.PLAIN, Theme.MUTED));
        content.add(Box.createVerticalStrut(14));
        content.add(quickButton("Open the gradebook", FontAwesomeSolid.PEN, "gradebook"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Take attendance", FontAwesomeSolid.CALENDAR_CHECK, "attendance"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Browse my courses", FontAwesomeSolid.BOOK_OPEN, "courses"));
        content.add(Box.createVerticalStrut(9));
        content.add(quickButton("Read announcements", FontAwesomeSolid.BULLHORN, "announcements"));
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
