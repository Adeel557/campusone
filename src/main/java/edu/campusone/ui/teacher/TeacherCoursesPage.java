package edu.campusone.ui.teacher;

import edu.campusone.model.AppSession;
import edu.campusone.model.Course;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Teacher;
import edu.campusone.service.CourseService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BadgeRenderer;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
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

/** Faculty module: visual cards for every course the teacher is assigned to. */
public class TeacherCoursesPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final MainFrame main;
    private final CourseService courseService = new CourseService();
    private final EnrollmentService enrollmentService = new EnrollmentService();
    private final JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
    private final JScrollPane scroll;

    public TeacherCoursesPage(AppSession session, MainFrame main) {
        this.session = session;
        this.main = main;
        setOpaque(false);
        setLayout(new BorderLayout());
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(0, 0, 16, 0));
        scroll = Ui.pageScroll(grid);
        scroll.getViewport().setBackground(Theme.BG);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        grid.removeAll();
        Teacher teacher = session.getTeacher();
        List<Course> courses = teacher == null ? List.of() : courseService.findByTeacherId(teacher.getId());
        if (courses.isEmpty()) {
            RoundedPanel empty = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
            empty.setBorder(new EmptyBorder(50, 30, 50, 30));
            JLabel label = Ui.html("<html><div style='text-align:center'><b style='font-size:16px'>No courses assigned yet</b><br>"
                    + "<span style='color:#64748b'>Once an administrator assigns a course to you, it will appear here.</span></div></html>",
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
        for (Course course : courses) {
            grid.add(buildCard(course));
        }
        if (courses.size() % 2 == 1) {
            JPanel filler = new JPanel();
            filler.setOpaque(false);
            grid.add(filler);
        }
        grid.revalidate();
        grid.repaint();
    }

    private Component buildCard(Course course) {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 16, 20));
        card.setPreferredSize(new Dimension(460, 326));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel codeRow = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        codeRow.add(Ui.pill(course.getCode(), "primary"));
        codeRow.add(Ui.pill(BadgeRenderer.pretty(course.getStatus()), BadgeRenderer.toneFor(course.getStatus())));
        top.add(codeRow, BorderLayout.WEST);
        JLabel dept = Ui.label(course.getDepartmentCode() == null ? "" : course.getDepartmentCode() + " Department",
                12f, Font.BOLD, Theme.FAINT);
        top.add(dept, BorderLayout.EAST);

        JPanel heading = Ui.vertical();
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        JTextArea title = Ui.wrapText(course.getTitle(), 390, 17f, Font.BOLD, Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(top);
        heading.add(Box.createVerticalStrut(8));
        heading.add(title);
        heading.add(Box.createVerticalStrut(5));
        String description = course.getDescription() == null || course.getDescription().isBlank()
                ? "No description has been added for this course yet." : course.getDescription();
        JTextArea desc = Ui.wrapText(description, 390, 12.5f, Font.PLAIN, Theme.MUTED);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.add(desc);
        card.add(heading, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(2, 2, 8, 8));
        info.setOpaque(false);
        info.add(infoItem(FontAwesomeSolid.CALENDAR_ALT, "Schedule", scheduleHtml(course)));
        info.add(infoItem(FontAwesomeSolid.MAP_MARKER_ALT, "Room", course.getRoom() == null ? "TBA" : course.getRoom()));
        info.add(infoItem(FontAwesomeSolid.BOOK_OPEN, "Credits", course.getCreditHours() + " credit hours"));
        info.add(infoItem(FontAwesomeSolid.USERS, "Class size", course.getEnrolledCount() + " / " + course.getCapacity() + " seats filled"));
        card.add(info, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JLabel seatsLeft = Ui.label(Math.max(0, course.getCapacity() - course.getEnrolledCount()) + " seats available",
                12f, Font.BOLD, Theme.TEXT_SECONDARY);
        bottom.add(seatsLeft, BorderLayout.WEST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton gradebook = Ui.secondaryButton("Gradebook", FontAwesomeSolid.PEN);
        gradebook.setFont(Ui.font(Font.BOLD, 12f));
        gradebook.setBorder(new EmptyBorder(7, 11, 7, 11));
        gradebook.addActionListener(e -> main.showPage("gradebook"));
        JButton roster = Ui.softButton("View roster", FontAwesomeSolid.USERS);
        roster.setFont(Ui.font(Font.BOLD, 12f));
        roster.setBorder(new EmptyBorder(7, 11, 7, 11));
        roster.addActionListener(e -> showRoster(course));
        actions.add(gradebook);
        actions.add(roster);
        bottom.add(actions, BorderLayout.EAST);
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
        val.setBorder(new EmptyBorder(0, 0, 0, 0));
        item.add(val, BorderLayout.CENTER);
        return item;
    }

    /** Opens a read-only roster table for the chosen course. */
    public void showRoster(Course course) {
        try {
            List<Enrollment> roster = enrollmentService.findByCourse(course.getId());
            SimpleTableModel<Enrollment> model = new SimpleTableModel<>(List.of(
                    new SimpleTableModel.Column<>("Roll No", 120, Enrollment::getRollNo),
                    new SimpleTableModel.Column<>("Student", 165, Enrollment::getStudentName),
                    new SimpleTableModel.Column<>("Degree Program", 180, Enrollment::getProgram),
                    new SimpleTableModel.Column<>("Sem", 50, Enrollment::getSemester),
                    new SimpleTableModel.Column<>("Marks", 70, e -> e.getMarks() == null ? "—" : String.format(Locale.ENGLISH, "%.1f", e.getMarks())),
                    new SimpleTableModel.Column<>("Grade", 55, e -> e.getGrade() == null ? "—" : e.getGrade()),
                    new SimpleTableModel.Column<>("Status", 95, Enrollment::getStatus)));
            JTable table = new JTable(model);
            Ui.configureTable(table, model);
            Ui.centerColumns(table, 3, 4, 5);
            Ui.badgeColumn(table, 6);
            table.setRowHeight(42);
            table.setPreferredScrollableViewportSize(new Dimension(800, Math.min(380, Math.max(110, roster.size() * 42 + 44))));
            JScrollPane tableScroll = Ui.tableScroll(table);
            tableScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));

            JPanel panel = new JPanel(new BorderLayout(0, 10));
            panel.setBackground(Color.WHITE);
            panel.setPreferredSize(new Dimension(840, tableScroll.getPreferredSize().height + 70));
            panel.add(Ui.html("<b>" + Ui.esc(course.getCode() + " — " + course.getTitle()) + "</b> &nbsp;·&nbsp; "
                    + roster.size() + (roster.size() == 1 ? " student" : " students")
                    + " &nbsp;·&nbsp; " + Ui.esc(course.getScheduleLabel()), 13f, Theme.TEXT_SECONDARY),
                    BorderLayout.NORTH);
            panel.add(tableScroll, BorderLayout.CENTER);
            JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this), panel,
                    "Class roster — " + course.getCode(), JOptionPane.PLAIN_MESSAGE);
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
