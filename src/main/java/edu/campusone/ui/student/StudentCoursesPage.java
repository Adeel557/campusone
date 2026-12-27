package edu.campusone.ui.student;

import edu.campusone.model.AppSession;
import edu.campusone.model.Course;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Student;
import edu.campusone.service.CourseService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BadgeRenderer;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.dialogs.CourseCatalogDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.SwingUtilities;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;

/** Student module: cards for every course in which the student is enrolled. */
public class StudentCoursesPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final MainFrame main;
    private final EnrollmentService enrollmentService = new EnrollmentService();
    private final CourseService courseService = new CourseService();
    private final JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
    private final JLabel summaryLabel = Ui.label("Loading courses…", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
    private final JButton catalogButton = Ui.primaryButton("Browse catalog & enroll", FontAwesomeSolid.PLUS);
    private final JScrollPane scroll;

    public StudentCoursesPage(AppSession session, MainFrame main) {
        this.session = session;
        this.main = main;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(12, 18, 12, 16));
        JPanel titles = Ui.vertical();
        titles.add(summaryLabel);
        titles.add(Ui.label("View schedules, instructors and grades — or register for open courses.",
                12f, Font.PLAIN, Theme.MUTED));
        toolbar.add(titles, BorderLayout.WEST);
        catalogButton.addActionListener(e -> openCatalog());
        toolbar.add(catalogButton, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(0, 0, 16, 0));
        scroll = Ui.pageScroll(grid);
        scroll.getViewport().setBackground(Theme.BG);
        add(scroll, BorderLayout.CENTER);
    }

    private void openCatalog() {
        Student student = session.getStudent();
        if (student == null) {
            return;
        }
        CourseCatalogDialog dialog = new CourseCatalogDialog(SwingUtilities.getWindowAncestor(this), student);
        if (dialog.showDialog()) {
            refreshData();
        }
    }

    @Override
    public void refreshData() {
        grid.removeAll();
        Student student = session.getStudent();
        List<Enrollment> enrollments = student == null ? List.of() : enrollmentService.findByStudentId(student.getId());
        int activeCount = 0;
        int activeCredits = 0;
        for (Enrollment e : enrollments) {
            if ("ENROLLED".equals(e.getStatus())) {
                activeCount++;
                activeCredits += e.getCreditHours();
            }
        }
        summaryLabel.setText(enrollments.size() + " registered course" + (enrollments.size() == 1 ? "" : "s")
                + "  ·  " + activeCount + " active (" + activeCredits + " credit hours)");
        if (enrollments.isEmpty()) {
            RoundedPanel empty = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
            empty.setBorder(new EmptyBorder(50, 30, 50, 30));
            JLabel label = Ui.html("<html><div style='text-align:center'><b style='font-size:16px'>No course registrations yet</b><br>"
                    + "<span style='color:#64748b'>Once you are enrolled in courses, they will appear here with their schedules.</span></div></html>",
                    14f, Theme.TEXT);
            label.setHorizontalAlignment(SwingConstants.CENTER);
            empty.add(label, BorderLayout.CENTER);
            grid.setLayout(new BorderLayout());
            grid.add(empty, BorderLayout.CENTER);
            grid.revalidate();
            grid.repaint();
            return;
        }
        grid.setLayout(new GridLayout(0, 2, 16, 16));
        for (Enrollment e : enrollments) {
            Course course = courseService.findById(e.getCourseId()).orElse(null);
            grid.add(buildCard(e, course));
        }
        if (enrollments.size() % 2 == 1) {
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            grid.add(filler);
        }
        grid.revalidate();
        grid.repaint();
    }

    private Component buildCard(Enrollment enrollment, Course course) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 16, 20));
        card.setPreferredSize(new Dimension(460, 326));

        JPanel heading = Ui.vertical();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel pills = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pills.add(Ui.pill(enrollment.getCourseCode(), "primary"));
        pills.add(Ui.pill(BadgeRenderer.pretty(enrollment.getStatus()), BadgeRenderer.toneFor(enrollment.getStatus())));
        top.add(pills, BorderLayout.WEST);
        JLabel credits = Ui.label(enrollment.getCreditHours() + " credit hours", 12f, Font.BOLD, Theme.FAINT);
        top.add(credits, BorderLayout.EAST);
        heading.add(top);
        heading.add(Box.createVerticalStrut(8));

        String titleText = course == null ? enrollment.getCourseTitle() : course.getTitle();
        JTextArea title = Ui.wrapText(titleText, 390, 17f, Font.BOLD, Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        String description = course == null || course.getDescription() == null || course.getDescription().isBlank()
                ? "No description has been added for this course yet." : course.getDescription();
        JTextArea desc = Ui.wrapText(description, 390, 12.5f, Font.PLAIN, Theme.MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(desc);
        card.add(heading, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(2, 2, 8, 8));
        info.setOpaque(false);
        info.add(infoItem(FontAwesomeSolid.CALENDAR_ALT, "Schedule",
                course == null ? "TBA" : scheduleHtml(course)));
        info.add(infoItem(FontAwesomeSolid.MAP_MARKER_ALT, "Room", course == null || course.getRoom() == null ? "TBA" : course.getRoom()));
        info.add(infoItem(FontAwesomeSolid.CHALKBOARD_TEACHER, "Instructor",
                course == null || course.getTeacherName() == null ? "Unassigned" : course.getTeacherName()));
        String result = enrollment.getMarks() == null ? "Not graded yet"
                : String.format(Locale.ENGLISH, "%.1f%%  ·  Grade %s", enrollment.getMarks(), enrollment.getGrade());
        info.add(infoItem(FontAwesomeSolid.AWARD, "Result", result));
        card.add(info, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel enrolledOn = Ui.label("Enrolled " + Ui.formatDate(enrollment.getEnrolledAt()), 11.5f, Font.PLAIN, Theme.FAINT);
        bottom.add(enrolledOn, BorderLayout.WEST);
        JButton attendance = Ui.softButton("Attendance", FontAwesomeSolid.CALENDAR_CHECK);
        attendance.setFont(Ui.font(Font.BOLD, 12f));
        attendance.setBorder(new EmptyBorder(6, 11, 6, 11));
        attendance.addActionListener(e -> main.showPage("attendance"));
        bottom.add(attendance, BorderLayout.EAST);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    private static String scheduleHtml(Course c) {
        if (c.getScheduleDay() == null || c.getStartTime() == null || c.getEndTime() == null) {
            return "TBA";
        }
        return "<html>" + Ui.esc(c.getScheduleDay()) + "<br>" + Ui.formatTime(c.getStartTime()) + " – "
                + Ui.formatTime(c.getEndTime()) + "</html>";
    }

    private static JPanel infoItem(FontAwesomeSolid icon, String caption, String value) {
        JPanel item = Ui.transparentPanel(new BorderLayout(0, 2));
        JLabel cap = Ui.label(caption.toUpperCase(Locale.ENGLISH), 9.5f, Font.BOLD, Theme.FAINT);
        cap.setIcon(Ui.icon(icon, 11, Theme.PRIMARY));
        cap.setIconTextGap(6);
        item.add(cap, BorderLayout.NORTH);
        JLabel val = Ui.label(value, 12.5f, Font.BOLD, Theme.TEXT);
        item.add(val, BorderLayout.CENTER);
        return item;
    }
}
