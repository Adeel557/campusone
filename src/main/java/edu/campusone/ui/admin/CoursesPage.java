package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Course;
import edu.campusone.model.Department;
import edu.campusone.model.Enrollment;
import edu.campusone.service.CourseService;
import edu.campusone.service.DepartmentService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.service.TeacherService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.dialogs.CourseDialog;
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

/** Admin module: course catalog with schedule, instructor and capacity details. */
public class CoursesPage extends JPanel implements Refreshable {

    private final MainFrame main;
    private final CourseService service = new CourseService();
    private final DepartmentService departmentService = new DepartmentService();
    private final TeacherService teacherService = new TeacherService();
    private final EnrollmentService enrollmentService = new EnrollmentService();

    private final SimpleTableModel<Course> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Code", 80, Course::getCode),
            new SimpleTableModel.Column<>("Course Title", 205, Course::getTitle),
            new SimpleTableModel.Column<>("Dept", 65, c -> c.getDepartmentCode() == null ? "—" : c.getDepartmentCode()),
            new SimpleTableModel.Column<>("Instructor", 150, c -> c.getTeacherName() == null ? "Unassigned" : c.getTeacherName()),
            new SimpleTableModel.Column<>("Weekly Schedule", 195, Course::getScheduleLabel),
            new SimpleTableModel.Column<>("Room", 68, c -> c.getRoom() == null ? "—" : c.getRoom()),
            new SimpleTableModel.Column<>("Seats", 75, c -> c.getEnrolledCount() + " / " + c.getCapacity()),
            new SimpleTableModel.Column<>("Status", 80, Course::getStatus)));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search code, title, instructor…");
    private final JComboBox<Option<Integer>> departmentFilter = Ui.combo();
    private final JButton addButton = Ui.primaryButton("Add course", FontAwesomeSolid.PLUS);
    private final JButton editButton = Ui.secondaryButton("Edit", FontAwesomeSolid.PEN);
    private final JButton rosterButton = Ui.softButton("View roster", FontAwesomeSolid.USERS);
    private final JButton deleteButton = Ui.dangerButton("Delete", FontAwesomeSolid.TRASH_ALT);
    private final JLabel countLabel = Ui.label("0 courses", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);

    public CoursesPage(AppSession session, MainFrame main) {
        this.main = main;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        departmentFilter.addItem(Option.of(null, "All departments"));
        for (Department d : departmentService.findAll()) {
            departmentFilter.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }
        departmentFilter.setPreferredSize(new Dimension(178, 38));
        search.setPreferredSize(new Dimension(240, 38));

        Ui.onTextChange(search, this::reload);
        departmentFilter.addActionListener(e -> reload());
        addButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected()));
        deleteButton.addActionListener(e -> deleteSelected());
        rosterButton.addActionListener(e -> showRoster(selected()));

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new BorderLayout(8, 0));
        JPanel combos = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        combos.add(departmentFilter);
        filters.add(search, BorderLayout.CENTER);
        filters.add(combos, BorderLayout.EAST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(deleteButton);
        actions.add(rosterButton);
        actions.add(editButton);
        actions.add(addButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 2, 6);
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
        footer.add(Ui.muted("Double-click a course to edit  ·  select a row to view its class roster"), BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        updateActions();
    }

    @Override
    public void refreshData() {
        Integer previous = departmentFilter.getSelectedItem() instanceof Option<?> o ? (Integer) o.getValue() : null;
        java.awt.event.ActionListener[] listeners = departmentFilter.getActionListeners();
        for (java.awt.event.ActionListener l : listeners) {
            departmentFilter.removeActionListener(l);
        }
        departmentFilter.removeAllItems();
        departmentFilter.addItem(Option.of(null, "All departments"));
        for (Department d : departmentService.findAll()) {
            departmentFilter.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }
        if (previous != null) {
            for (int i = 0; i < departmentFilter.getItemCount(); i++) {
                if (previous.equals(departmentFilter.getItemAt(i).getValue())) {
                    departmentFilter.setSelectedIndex(i);
                    break;
                }
            }
        }
        for (java.awt.event.ActionListener l : listeners) {
            departmentFilter.addActionListener(l);
        }
        reload();
    }

    private void reload() {
        Integer deptId = null;
        if (departmentFilter.getSelectedItem() instanceof Option<?> option) {
            deptId = (Integer) option.getValue();
        }
        List<Course> rows = service.search(search.getText(), deptId);
        model.setRows(rows);
        countLabel.setText(rows.size() + (rows.size() == 1 ? " course" : " courses"));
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
        boolean hasSelection = selected() != null;
        editButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
        rosterButton.setEnabled(hasSelection);
    }

    private void openDialog(Course course) {
        CourseDialog dialog = new CourseDialog(SwingUtilities.getWindowAncestor(this), course,
                departmentService.findAll(), teacherService.findAll());
        if (dialog.showDialog()) {
            Course saved = dialog.saved();
            reload();
            Notifications.success(this, course == null
                    ? "Course created successfully.\n" + saved.getCode() + " — " + saved.getTitle()
                    + " is now part of the catalog."
                    : "Course updated successfully.");
        }
    }

    private void deleteSelected() {
        Course course = selected();
        if (course == null) {
            return;
        }
        List<Enrollment> enrolled = enrollmentService.findByCourse(course.getId());
        boolean confirmed = Notifications.confirm(this,
                "Delete " + course.getCode() + " — " + course.getTitle() + "?\n\n"
                        + "This also permanently removes " + enrolled.size() + " enrollment record(s) and their "
                        + "attendance history. Student CGPAs will be recalculated. This cannot be undone.",
                "Delete course");
        if (!confirmed) {
            return;
        }
        try {
            if (service.delete(course.getId())) {
                Notifications.success(this, "Course deleted successfully.");
            } else {
                Notifications.error(this, "The course no longer exists in the database.");
            }
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void showRoster(Course course) {
        if (course == null) {
            return;
        }
        List<Enrollment> roster = enrollmentService.findByCourse(course.getId());
        SimpleTableModel<Enrollment> rosterModel = new SimpleTableModel<>(List.of(
                new SimpleTableModel.Column<>("Roll No", 120, Enrollment::getRollNo),
                new SimpleTableModel.Column<>("Student", 170, Enrollment::getStudentName),
                new SimpleTableModel.Column<>("Program", 180, Enrollment::getProgram),
                new SimpleTableModel.Column<>("Sem", 50, Enrollment::getSemester),
                new SimpleTableModel.Column<>("Marks", 70, e -> e.getMarks() == null ? "—" : String.format(java.util.Locale.ENGLISH, "%.1f", e.getMarks())),
                new SimpleTableModel.Column<>("Grade", 60, e -> e.getGrade() == null ? "—" : e.getGrade()),
                new SimpleTableModel.Column<>("Status", 95, Enrollment::getStatus)));
        JTable rosterTable = new JTable(rosterModel);
        Ui.configureTable(rosterTable, rosterModel);
        Ui.centerColumns(rosterTable, 3, 4, 5);
        Ui.badgeColumn(rosterTable, 6);
        rosterTable.setPreferredScrollableViewportSize(new Dimension(820, 360));
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(Color.WHITE);
        panel.add(Ui.html("<b>" + Ui.esc(course.getCode() + " — " + course.getTitle()) + "</b> &nbsp;·&nbsp; "
                + roster.size() + " enrolled student(s) &nbsp;·&nbsp; " + Ui.esc(course.getScheduleLabel()), 13f, Theme.TEXT_SECONDARY),
                BorderLayout.NORTH);
        javax.swing.JScrollPane scroll = Ui.tableScroll(rosterTable);
        scroll.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        panel.add(scroll, BorderLayout.CENTER);
        javax.swing.JOptionPane.showMessageDialog(SwingUtilities.getWindowAncestor(this), panel,
                "Class roster — " + course.getCode(), javax.swing.JOptionPane.PLAIN_MESSAGE);
    }
}
