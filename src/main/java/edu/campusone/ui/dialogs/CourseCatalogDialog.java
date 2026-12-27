package edu.campusone.ui.dialogs;

import edu.campusone.model.Course;
import edu.campusone.model.Department;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Student;
import edu.campusone.service.CourseService;
import edu.campusone.service.DepartmentService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Self-service course registration catalog for students. Displays open catalog
 * courses with live seat availability and lets the student enroll or drop.
 */
public class CourseCatalogDialog extends JDialog {

    private final Student student;
    private final CourseService courseService = new CourseService();
    private final DepartmentService departmentService = new DepartmentService();
    private final EnrollmentService enrollmentService = new EnrollmentService();

    private final JTextField search = Ui.searchField("Search code, title or instructor…");
    private final JComboBox<Option<Integer>> deptFilter = Ui.combo();
    private final JButton enrollButton = Ui.primaryButton("Enroll in course", FontAwesomeSolid.PLUS);
    private final JButton dropButton = Ui.dangerButton("Drop course", FontAwesomeSolid.USER_MINUS);
    private final JLabel statusInfo = Ui.label("", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);

    private Map<Integer, Enrollment> activeByCourse = new HashMap<>();
    private boolean changed;

    private final SimpleTableModel<Course> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Code", 82, Course::getCode),
            new SimpleTableModel.Column<>("Course Title", 220, Course::getTitle),
            new SimpleTableModel.Column<>("Dept", 60, c -> c.getDepartmentCode() == null ? "—" : c.getDepartmentCode()),
            new SimpleTableModel.Column<>("Cr", 44, Course::getCreditHours),
            new SimpleTableModel.Column<>("Instructor", 145, c -> c.getTeacherName() == null ? "Unassigned" : c.getTeacherName()),
            new SimpleTableModel.Column<>("Schedule", 170, Course::getScheduleShort),
            new SimpleTableModel.Column<>("Seats", 74, c -> c.getEnrolledCount() + " / " + c.getCapacity()),
            new SimpleTableModel.Column<>("Status", 96, this::courseState)));
    private final JTable table = new JTable(model);

    public CourseCatalogDialog(Window owner, Student student) {
        super(owner, "Course Catalog & Registration", ModalityType.APPLICATION_MODAL);
        this.student = student;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setIconImage(Ui.appIconImage(48));

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));
        setContentPane(root);

        // ---------- header ----------
        RoundedPanel header = new RoundedPanel(new BorderLayout(14, 0), Color.WHITE, 14, Theme.BORDER);
        header.setBorder(new EmptyBorder(16, 18, 16, 18));
        RoundedPanel tile = new RoundedPanel(new GridBagLayout(), Theme.PRIMARY_SOFT, 12, null);
        tile.setPreferredSize(new Dimension(46, 46));
        tile.add(new JLabel(Ui.icon(FontAwesomeSolid.BOOK_OPEN, 19, Theme.PRIMARY)));
        header.add(tile, BorderLayout.WEST);

        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Course Catalog & Registration", 19f, Font.BOLD, Theme.TEXT));
        titles.add(Ui.label("Browse open university courses, check live seat availability and manage your semester registrations.",
                12.5f, Font.PLAIN, Theme.MUTED));
        header.add(titles, BorderLayout.CENTER);

        // ---------- toolbar ----------
        deptFilter.addItem(Option.of(null, "All departments"));
        for (Department d : departmentService.findAll()) {
            deptFilter.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }
        deptFilter.setPreferredSize(new Dimension(170, 38));
        search.setPreferredSize(new Dimension(240, 38));
        Ui.onTextChange(search, this::reload);
        deptFilter.addActionListener(e -> reload());
        enrollButton.addActionListener(e -> enrollSelected());
        dropButton.addActionListener(e -> dropSelected());

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 14, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(12, 14, 12, 14));
        JPanel filters = Ui.transparentPanel(new BorderLayout(8, 0));
        filters.add(search, BorderLayout.CENTER);
        filters.add(deptFilter, BorderLayout.EAST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(dropButton);
        actions.add(enrollButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        JPanel north = Ui.vertical();
        header.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        north.add(header);
        north.add(Ui.vgap(12));
        north.add(toolbar);
        root.add(north, BorderLayout.NORTH);

        // ---------- table ----------
        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 2, 3, 6);
        Ui.badgeColumn(table, 7);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 14, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);

        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(statusInfo, BorderLayout.WEST);
        JButton close = Ui.secondaryButton("Done", FontAwesomeSolid.CHECK);
        close.addActionListener(e -> dispose());
        footer.add(close, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        root.add(card, BorderLayout.CENTER);

        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);

        setSize(980, 620);
        setMinimumSize(new Dimension(880, 520));
        setLocationRelativeTo(owner);
        reload();
    }

    public boolean showDialog() {
        setVisible(true);
        return changed;
    }

    private String courseState(Course c) {
        if (activeByCourse.containsKey(c.getId())) {
            return activeByCourse.get(c.getId()).getStatus();
        }
        if (!"OPEN".equals(c.getStatus())) {
            return c.getStatus();
        }
        return c.getEnrolledCount() >= c.getCapacity() ? "CLOSED" : "OPEN";
    }

    private void reload() {
        activeByCourse = new HashMap<>();
        for (Enrollment e : enrollmentService.findByStudentId(student.getId())) {
            if (!"DROPPED".equals(e.getStatus())) {
                activeByCourse.put(e.getCourseId(), e);
            }
        }
        Integer deptId = deptFilter.getSelectedItem() instanceof Option<?> option ? (Integer) option.getValue() : null;
        List<Course> rows = courseService.search(search.getText(), deptId);
        model.setRows(rows);
        statusInfo.setText(rows.size() + " courses in catalog  ·  " + activeByCourse.size() + " currently registered");
        updateActions();
    }

    private Course selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < model.getRowCount() ? model.getRowAt(modelRow) : null;
    }

    private void updateActions() {
        Course c = selected();
        if (c == null) {
            enrollButton.setEnabled(false);
            dropButton.setEnabled(false);
            return;
        }
        Enrollment active = activeByCourse.get(c.getId());
        boolean canEnroll = active == null && "OPEN".equals(c.getStatus()) && c.getEnrolledCount() < c.getCapacity();
        boolean canDrop = active != null && "ENROLLED".equals(active.getStatus()) && active.getMarks() == null;
        enrollButton.setEnabled(canEnroll);
        dropButton.setEnabled(canDrop);
    }

    private void enrollSelected() {
        Course c = selected();
        if (c == null) {
            return;
        }
        try {
            enrollmentService.enroll(student.getId(), c.getId());
            changed = true;
            reload();
            Notifications.success(this, "Enrolled successfully!\nYou are now registered in " + c.getCode() + " — "
                    + c.getTitle() + ".");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void dropSelected() {
        Course c = selected();
        if (c == null) {
            return;
        }
        Enrollment e = activeByCourse.get(c.getId());
        if (e == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Drop " + c.getCode() + " — " + c.getTitle() + "?\n\n"
                        + "Attendance for this course will be removed. You can re-enroll later if seats remain open.",
                "Drop course");
        if (!confirmed) {
            return;
        }
        try {
            enrollmentService.drop(e.getId());
            changed = true;
            reload();
            Notifications.success(this, "Course dropped successfully.");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
