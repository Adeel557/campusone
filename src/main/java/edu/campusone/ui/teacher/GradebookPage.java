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
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.dialogs.MarksDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Faculty module: enter and update marks for students in the teacher's own courses. */
public class GradebookPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final CourseService courseService = new CourseService();
    private final EnrollmentService service = new EnrollmentService();

    private final JComboBox<Option<Integer>> courseCombo = Ui.combo();
    private final JTextField search = Ui.searchField("Find a student in this course…");
    private final JButton marksButton = Ui.primaryButton("Record marks", FontAwesomeSolid.PEN);
    private final JButton clearButton = Ui.dangerButton("Clear marks", FontAwesomeSolid.ERASER);

    private final SimpleTableModel<Enrollment> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Roll No", 125, Enrollment::getRollNo),
            new SimpleTableModel.Column<>("Student", 170, Enrollment::getStudentName),
            new SimpleTableModel.Column<>("Degree Program", 185, Enrollment::getProgram),
            new SimpleTableModel.Column<>("Sem", 50, Enrollment::getSemester),
            new SimpleTableModel.Column<>("Marks", 75, e -> e.getMarks() == null ? "—" : String.format(Locale.ENGLISH, "%.1f", e.getMarks())),
            new SimpleTableModel.Column<>("Grade", 62, e -> e.getGrade() == null ? "—" : e.getGrade()),
            new SimpleTableModel.Column<>("Status", 95, Enrollment::getStatus)));
    private final JTable table = new JTable(model);
    private final JLabel countLabel = Ui.label("0 students", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
    private final JLabel statsLabel = Ui.label("", 12.5f, Font.PLAIN, Theme.MUTED);

    private boolean adjusting;
    private List<Enrollment> allRows = new ArrayList<>();

    public GradebookPage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        courseCombo.setPreferredSize(new Dimension(320, 38));
        search.setPreferredSize(new Dimension(240, 38));
        courseCombo.addActionListener(e -> {
            if (!adjusting) {
                loadEnrollments();
            }
        });
        Ui.onTextChange(search, this::applyFilter);
        marksButton.addActionListener(e -> openMarksDialog(selected()));
        clearButton.addActionListener(e -> clearSelected());

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        filters.add(Ui.label("Course", 12f, Font.BOLD, Theme.TEXT_SECONDARY));
        filters.add(courseCombo);
        filters.add(search);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(clearButton);
        actions.add(marksButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        Ui.centerColumns(table, 3, 4, 5);
        Ui.badgeColumn(table, 6);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) {
                    openMarksDialog(selected());
                }
            }
        });

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(statsLabel, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        updateActions();
    }

    @Override
    public void refreshData() {
        adjusting = true;
        try {
            Teacher teacher = session.getTeacher();
            List<Course> courses = teacher == null ? List.of() : courseService.findByTeacherId(teacher.getId());
            Integer previous = selectedCourseId();
            courseCombo.removeAllItems();
            for (Course c : courses) {
                courseCombo.addItem(Option.of(c.getId(), c.getCode() + " — " + c.getTitle()));
            }
            if (previous != null) {
                for (int i = 0; i < courseCombo.getItemCount(); i++) {
                    if (previous.equals(courseCombo.getItemAt(i).getValue())) {
                        courseCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
        } finally {
            adjusting = false;
        }
        loadEnrollments();
    }

    private Integer selectedCourseId() {
        return courseCombo.getSelectedItem() instanceof Option<?> option ? (Integer) option.getValue() : null;
    }

    private void loadEnrollments() {
        Integer courseId = selectedCourseId();
        if (courseId == null) {
            allRows = new ArrayList<>();
            applyFilter();
            return;
        }
        try {
            allRows = service.findByCourse(courseId);
        } catch (Exception ex) {
            allRows = new ArrayList<>();
            Notifications.error(this, ex);
        }
        applyFilter();
    }

    private void applyFilter() {
        String keyword = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ENGLISH);
        List<Enrollment> visible = new ArrayList<>();
        for (Enrollment e : allRows) {
            if (keyword.isEmpty()
                    || (e.getRollNo() != null && e.getRollNo().toLowerCase(Locale.ENGLISH).contains(keyword))
                    || (e.getStudentName() != null && e.getStudentName().toLowerCase(Locale.ENGLISH).contains(keyword))) {
                visible.add(e);
            }
        }
        model.setRows(visible);
        countLabel.setText(visible.size() + (visible.size() == 1 ? " student" : " students")
                + (visible.size() == allRows.size() ? "" : " of " + allRows.size()));
        int graded = 0;
        double total = 0;
        for (Enrollment e : allRows) {
            if (e.getMarks() != null) {
                graded++;
                total += e.getMarks();
            }
        }
        statsLabel.setText(allRows.isEmpty() ? "No students enrolled yet"
                : allRows.size() + " enrolled  ·  " + graded + " graded  ·  " + (allRows.size() - graded)
                + " awaiting marks" + (graded > 0 ? String.format(Locale.ENGLISH, "  ·  average %.1f", total / graded) : ""));
        updateActions();
    }

    private Enrollment selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.getRowAt(viewRow);
    }

    private void updateActions() {
        boolean hasSelection = selected() != null;
        marksButton.setEnabled(hasSelection);
        clearButton.setEnabled(hasSelection && selected().getMarks() != null);
    }

    private void openMarksDialog(Enrollment enrollment) {
        if (enrollment == null) {
            return;
        }
        try {
            MarksDialog dialog = new MarksDialog(SwingUtilities.getWindowAncestor(this), enrollment);
            if (dialog.showDialog()) {
                loadEnrollments();
                Notifications.success(this, "Marks saved successfully.\n" + enrollment.getStudentName() + " — "
                        + format(dialog.savedMarks()) + "% → grade " + dialog.savedGrade()
                        + ". The student's CGPA has been recalculated.");
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void clearSelected() {
        Enrollment enrollment = selected();
        if (enrollment == null || enrollment.getMarks() == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Clear the marks for " + enrollment.getStudentName() + " (" + enrollment.getRollNo() + ")?\n\n"
                        + "The grade will be removed and the student's CGPA recalculated. You can record new marks at any time.",
                "Clear marks");
        if (!confirmed) {
            return;
        }
        try {
            Enrollment change = new Enrollment();
            change.setId(enrollment.getId());
            change.setStatus(enrollment.getStatus());
            change.setMarks(null);
            service.save(change);
            loadEnrollments();
            Notifications.success(this, "Marks cleared for " + enrollment.getStudentName() + ". CGPA recalculated.");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private static String format(double value) {
        return value % 1 == 0 ? String.valueOf((long) value) : String.valueOf(value);
    }
}
