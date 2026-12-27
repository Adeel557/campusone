package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Course;
import edu.campusone.model.Enrollment;
import edu.campusone.service.CourseService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.service.StudentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.dialogs.EnrollmentDialog;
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
import java.util.List;
import java.util.Locale;

/** Admin module: registrations, marks, grades and drops. */
public class EnrollmentsPage extends JPanel implements Refreshable {

    private final CourseService courseService = new CourseService();
    private final EnrollmentService service = new EnrollmentService();
    private final StudentService studentService = new StudentService();

    private final SimpleTableModel<Enrollment> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Roll No", 118, Enrollment::getRollNo),
            new SimpleTableModel.Column<>("Student", 150, Enrollment::getStudentName),
            new SimpleTableModel.Column<>("Code", 80, Enrollment::getCourseCode),
            new SimpleTableModel.Column<>("Course Title", 200, Enrollment::getCourseTitle),
            new SimpleTableModel.Column<>("Credits", 58, Enrollment::getCreditHours),
            new SimpleTableModel.Column<>("Marks", 65, e -> e.getMarks() == null ? "—" : String.format(Locale.ENGLISH, "%.1f", e.getMarks())),
            new SimpleTableModel.Column<>("Grade", 55, e -> e.getGrade() == null ? "—" : e.getGrade()),
            new SimpleTableModel.Column<>("Status", 98, Enrollment::getStatus)));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search student…");
    private final JComboBox<Option<Integer>> courseFilter = Ui.combo();
    private final JComboBox<String> statusFilter = Ui.combo();
    private final JButton addButton = Ui.primaryButton("New enrollment", FontAwesomeSolid.PLUS);
    private final JButton editButton = Ui.secondaryButton("Edit / marks", FontAwesomeSolid.PEN);
    private final JButton dropButton = Ui.dangerButton("Drop course", FontAwesomeSolid.USER_MINUS);
    private final JLabel countLabel = Ui.label("0 enrollments", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
    private boolean adjustingFilters;

    public EnrollmentsPage(AppSession session, MainFrame main) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        statusFilter.addItem("All statuses");
        EnrollmentService.statuses().forEach(statusFilter::addItem);

        courseFilter.setPreferredSize(new Dimension(158, 38));
        statusFilter.setPreferredSize(new Dimension(118, 38));
        search.setPreferredSize(new Dimension(188, 38));

        Ui.onTextChange(search, this::reload);
        courseFilter.addActionListener(e -> reload());
        statusFilter.addActionListener(e -> reload());
        addButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected()));
        dropButton.addActionListener(e -> dropSelected());

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new BorderLayout(8, 0));
        JPanel combos = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        combos.add(courseFilter);
        combos.add(statusFilter);
        filters.add(search, BorderLayout.CENTER);
        filters.add(combos, BorderLayout.EAST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(dropButton);
        actions.add(editButton);
        actions.add(addButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 2, 4, 5, 6);
        Ui.badgeColumn(table, 7);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) {
                    openDialog(selected());
                }
            }
        });

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(Ui.muted("Grades: A ≥ 90 · A- ≥ 85 · B+ ≥ 80 · B ≥ 75 · B- ≥ 70 · C+ ≥ 65 · C ≥ 60 · C- ≥ 55 · D ≥ 50 · F below 50"),
                BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        updateActions();
    }

    @Override
    public void refreshData() {
        reload();
    }

    private void reloadCourseFilter() {
        Integer previous = null;
        if (courseFilter.getSelectedItem() instanceof Option<?> option) {
            previous = (Integer) option.getValue();
        }
        courseFilter.removeAllItems();
        courseFilter.addItem(Option.of(null, "All courses"));
        for (Course c : courseService.findAll()) {
            courseFilter.addItem(Option.of(c.getId(), c.getCode() + " — " + c.getTitle()));
        }
        if (previous != null) {
            for (int i = 0; i < courseFilter.getItemCount(); i++) {
                Option<Integer> item = courseFilter.getItemAt(i);
                if (previous.equals(item.getValue())) {
                    courseFilter.setSelectedIndex(i);
                    return;
                }
            }
            courseFilter.setSelectedIndex(0);
        }
    }

    private void reload() {
        if (adjustingFilters) {
            return;
        }
        adjustingFilters = true;
        try {
            reloadCourseFilter();
            Integer courseId = null;
            if (courseFilter.getSelectedItem() instanceof Option<?> option) {
                courseId = (Integer) option.getValue();
            }
            String status = (String) statusFilter.getSelectedItem();
            if ("All statuses".equals(status)) {
                status = null;
            }
            List<Enrollment> rows = service.search(search.getText(), courseId, status);
            model.setRows(rows);
            countLabel.setText(rows.size() + (rows.size() == 1 ? " enrollment" : " enrollments"));
            updateActions();
        } finally {
            adjustingFilters = false;
        }
    }

    private Enrollment selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < model.getRowCount() ? model.getRowAt(modelRow) : null;
    }

    private void updateActions() {
        Enrollment e = selected();
        editButton.setEnabled(e != null);
        dropButton.setEnabled(e != null && !"DROPPED".equals(e.getStatus()));
    }

    private void openDialog(Enrollment enrollment) {
        try {
            EnrollmentDialog dialog = new EnrollmentDialog(SwingUtilities.getWindowAncestor(this), enrollment,
                    studentService.findAll(), courseService.findAll());
            if (dialog.showDialog()) {
                Enrollment saved = dialog.saved();
                reload();
                if (enrollment == null) {
                    Notifications.success(this, "Student enrolled successfully."
                            + (saved == null ? "" : "\n" + saved.getRollNo() + " — " + saved.getStudentName()
                            + " enrolled in " + saved.getCourseCode() + " " + saved.getCourseTitle() + "."));
                } else {
                    Notifications.success(this, "Enrollment updated successfully."
                            + (saved != null && saved.getGrade() != null && saved.getMarks() != null
                            ? "\nMarks " + saved.getMarks() + " → Grade " + saved.getGrade()
                            + ". The student's CGPA has been recalculated." : ""));
                }
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void dropSelected() {
        Enrollment e = selected();
        if (e == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Drop " + e.getCourseCode() + " for " + e.getStudentName() + " (" + e.getRollNo() + ")?\n\n"
                        + "Attendance recorded for this course will be removed and the student's CGPA recalculated. "
                        + "The student can be enrolled again later if seats are available.",
                "Drop course");
        if (!confirmed) {
            return;
        }
        try {
            service.drop(e.getId());
            Notifications.success(this, "Course dropped. " + e.getStudentName() + " is no longer enrolled in "
                    + e.getCourseCode() + ".");
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
