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
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Student module: a visual weekly timetable built from the student's enrolled courses. */
public class TimetablePage extends JPanel implements Refreshable {

    private final AppSession session;
    private final EnrollmentService enrollmentService = new EnrollmentService();
    private final CourseService courseService = new CourseService();

    private final JLabel summaryLabel = Ui.label("", 12f, Font.PLAIN, Theme.MUTED);
    private final JPanel countHolder = Ui.transparentPanel(new BorderLayout());
    private final JPanel weekGrid = new JPanel(new GridLayout(1, 6, 8, 0));

    public TimetablePage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        RoundedPanel header = new RoundedPanel(new BorderLayout(12, 0), Color.WHITE, 16, Theme.BORDER);
        header.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Weekly class timetable", 15.5f, Font.BOLD, Theme.TEXT));
        titles.add(Box.createVerticalStrut(2));
        titles.add(summaryLabel);
        header.add(titles, BorderLayout.CENTER);
        header.add(countHolder, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        weekGrid.setOpaque(false);
        weekGrid.setBorder(new EmptyBorder(0, 0, 14, 0));
        JScrollPane scroll = Ui.pageScroll(weekGrid);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = session.getStudent();
        if (student == null) {
            return;
        }
        List<Course> active = new ArrayList<>();
        List<Course> unscheduled = new ArrayList<>();
        try {
            for (Enrollment e : enrollmentService.findByStudentId(student.getId())) {
                if (!"ENROLLED".equals(e.getStatus())) {
                    continue;
                }
                Course c = courseService.findById(e.getCourseId()).orElse(null);
                if (c == null) {
                    continue;
                }
                if (c.getScheduleDay() == null || c.getScheduleDay().isBlank()) {
                    unscheduled.add(c);
                } else {
                    active.add(c);
                }
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
        active.sort(Comparator.comparing((Course c) -> c.getStartTime() == null ? LocalTime.MAX : c.getStartTime()));

        int credits = 0;
        for (Course c : active) {
            credits += c.getCreditHours();
        }
        summaryLabel.setText(active.size() + (active.size() == 1 ? " scheduled class" : " scheduled classes")
                + "  ·  " + credits + " credit hours per week  ·  Today is "
                + LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH));
        countHolder.removeAll();
        countHolder.add(Ui.pill(active.isEmpty() ? "No classes" : active.size() + (active.size() == 1 ? " class" : " classes"),
                active.isEmpty() ? "neutral" : "primary"), BorderLayout.CENTER);
        countHolder.revalidate();
        countHolder.repaint();

        Map<String, List<Course>> byDay = new LinkedHashMap<>();
        for (String day : new String[]{"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"}) {
            byDay.put(day, new ArrayList<>());
        }
        for (Course c : active) {
            List<Course> bucket = byDay.get(c.getScheduleDay());
            if (bucket == null) {
                unscheduled.add(c);
            } else {
                bucket.add(c);
            }
        }
        // Every enrolled course may still be unscheduled; avoid duplicates.
        for (String day : byDay.keySet()) {
            byDay.get(day).sort(Comparator.comparing((Course c) -> c.getStartTime() == null ? LocalTime.MAX : c.getStartTime()));
        }

        String today = LocalDate.now().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
        weekGrid.removeAll();
        for (Map.Entry<String, List<Course>> entry : byDay.entrySet()) {
            weekGrid.add(buildDayColumn(entry.getKey(), entry.getValue(), entry.getKey().equalsIgnoreCase(today)));
        }
        if (!unscheduled.isEmpty()) {
            JPanel wrap = new JPanel(new BorderLayout(0, 12));
            wrap.setOpaque(false);
            wrap.add(weekGrid, BorderLayout.CENTER);
            wrap.add(unscheduledNote(unscheduled), BorderLayout.SOUTH);
            // Replace in parent: since weekGrid is the scroll viewport view, rebuild scroll content.
            swapScrollContent(wrap);
        } else {
            swapScrollContent(weekGrid);
        }
    }

    private JScrollPane scrollPane;

    /** Keeps the scroll pane's viewport pointed at the current grid / wrapper. */
    private void swapScrollContent(JComponent content) {
        if (scrollPane == null) {
            scrollPane = (JScrollPane) getComponent(1);
        }
        if (scrollPane.getViewport().getView() != content) {
            scrollPane.setViewportView(content);
        }
        content.revalidate();
        content.repaint();
    }

    private Component buildDayColumn(String day, List<Course> courses, boolean today) {
        RoundedPanel column = new RoundedPanel(new BorderLayout(0, 10), today ? Theme.PRIMARY_SOFT : Color.WHITE, 16,
                today ? Theme.PRIMARY : Theme.BORDER);
        column.setBorder(new EmptyBorder(12, 8, 12, 8));
        // Narrow enough that all six days fit side by side at the minimum window width.
        column.setPreferredSize(new Dimension(140, 440));

        JPanel head = Ui.transparentPanel(new BorderLayout());
        JLabel name = Ui.label(day, 13f, Font.BOLD, today ? Theme.PRIMARY_DARK : Theme.TEXT);
        head.add(name, BorderLayout.WEST);
        if (today) {
            JLabel badge = Ui.pill("TODAY", "primary");
            head.add(badge, BorderLayout.EAST);
        }
        column.add(head, BorderLayout.NORTH);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        if (courses.isEmpty()) {
            JLabel free = Ui.label("No classes", 12.5f, Font.PLAIN, today ? Theme.PRIMARY_DARK : Theme.FAINT);
            free.setAlignmentX(Component.LEFT_ALIGNMENT);
            free.setBorder(new EmptyBorder(8, 2, 0, 2));
            list.add(free);
            // A gentle "free day" marker fills the column so the grid stays balanced.
            JLabel sub = Ui.label(today ? "Enjoy your day off" : "Free day", 11.5f, Font.PLAIN, Theme.FAINT);
            sub.setAlignmentX(Component.LEFT_ALIGNMENT);
            sub.setBorder(new EmptyBorder(2, 2, 0, 2));
            list.add(sub);
        } else {
            for (int i = 0; i < courses.size(); i++) {
                list.add(courseBlock(courses.get(i)));
                if (i < courses.size() - 1) {
                    list.add(Box.createVerticalStrut(9));
                }
            }
        }
        list.add(Box.createVerticalGlue());
        column.add(list, BorderLayout.CENTER);
        return column;
    }

    private Component courseBlock(Course c) {
        RoundedPanel block = new RoundedPanel(new BorderLayout(0, 3), Color.WHITE, 12, Theme.BORDER);
        block.setBorder(new EmptyBorder(9, 8, 9, 8));
        block.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel head = Ui.transparentPanel(new BorderLayout());
        JLabel code = Ui.label(c.getCode(), 11.5f, Font.BOLD, Theme.PRIMARY_DARK);
        head.add(code, BorderLayout.WEST);
        JLabel credits = Ui.label(c.getCreditHours() + " cr", 10.5f, Font.BOLD, Theme.FAINT);
        head.add(credits, BorderLayout.EAST);
        block.add(head, BorderLayout.NORTH);

        JTextArea title = Ui.wrapText(c.getTitle(), 96, 11.5f, Font.BOLD, Theme.TEXT);
        block.add(title, BorderLayout.CENTER);

        JPanel meta = Ui.vertical();
        // No leading icon here: at the narrowest column width the icon pushes the time into truncation.
        JLabel time = Ui.label(compactTime(c), 10.6f, Font.BOLD, Theme.TEXT_SECONDARY);
        time.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel room = Ui.label((c.getRoom() == null ? "Room TBA" : c.getRoom())
                + " · " + (c.getTeacherName() == null ? "Staff" : c.getTeacherName()), 10.3f, Font.PLAIN, Theme.MUTED);
        room.setIcon(Ui.icon(FontAwesomeSolid.MAP_MARKER_ALT, 10, Theme.TEAL));
        room.setIconTextGap(4);
        room.setAlignmentX(Component.LEFT_ALIGNMENT);
        meta.add(time);
        meta.add(Box.createVerticalStrut(2));
        meta.add(room);
        block.add(meta, BorderLayout.SOUTH);

        // Stretch to the column width, but keep the height computed for the wrapped title.
        int blockHeight = block.getPreferredSize().height;
        block.setMaximumSize(new Dimension(Integer.MAX_VALUE, blockHeight));
        block.setPreferredSize(new Dimension(120, blockHeight));
        return block;
    }

    /** "11:00 – 12:30 PM" when both ends share AM/PM, otherwise the full range. */
    private static String compactTime(Course c) {
        if (c.getStartTime() == null || c.getEndTime() == null) {
            return "Time TBA";
        }
        String start = Ui.formatTime(c.getStartTime());
        String end = Ui.formatTime(c.getEndTime());
        boolean sameHalf = (c.getStartTime().getHour() >= 12) == (c.getEndTime().getHour() >= 12);
        if (sameHalf && start.length() > 3) {
            return start.substring(0, start.length() - 3).trim() + " – " + end;
        }
        return start + " – " + end;
    }

    private Component unscheduledNote(List<Course> unscheduled) {
        RoundedPanel note = new RoundedPanel(new BorderLayout(10, 0), Theme.WARNING_SOFT, 12, Theme.WARNING);
        note.setBorder(new EmptyBorder(12, 16, 12, 16));
        StringBuilder text = new StringBuilder("<b>Not yet scheduled:</b> ");
        for (int i = 0; i < unscheduled.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(Ui.esc(unscheduled.get(i).getCode()));
        }
        text.append(" — the timetable office has not published a day or time for ")
                .append(unscheduled.size() == 1 ? "this course" : "these courses").append(" yet.");
        JLabel label = Ui.html(text.toString(), 12.5f, Theme.WARNING_DARK);
        note.add(label, BorderLayout.CENTER);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        return note;
    }
}
