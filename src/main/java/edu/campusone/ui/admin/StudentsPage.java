package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Department;
import edu.campusone.model.Student;
import edu.campusone.service.DepartmentService;
import edu.campusone.service.ReportService;
import edu.campusone.service.StudentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.dialogs.StudentDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import java.util.Locale;

/** Admin module: search, filter and manage student records. */
public class StudentsPage extends JPanel implements Refreshable {

    private final MainFrame main;
    private final StudentService service = new StudentService();
    private final DepartmentService departmentService = new DepartmentService();
    private final ReportService reportService = new ReportService();

    private final SimpleTableModel<Student> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Roll No", 130, Student::getRollNo),
            new SimpleTableModel.Column<>("Student", 160, Student::getFullName),
            new SimpleTableModel.Column<>("Department", 105, s -> s.getDepartmentCode() == null ? "—" : s.getDepartmentCode()),
            new SimpleTableModel.Column<>("Degree Program", 185, Student::getProgram),
            new SimpleTableModel.Column<>("Sem", 50, Student::getSemester),
            new SimpleTableModel.Column<>("CGPA", 65, s -> String.format(Locale.ENGLISH, "%.2f", s.getCgpa())),
            new SimpleTableModel.Column<>("Status", 100, Student::getStatus)));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search name, roll no, email or program…");
    private final JComboBox<String> statusFilter = Ui.combo();
    private final JComboBox<Option<Integer>> departmentFilter = Ui.combo();
    private final JButton addButton = Ui.primaryButton("Add student", FontAwesomeSolid.USER_PLUS);
    private final JButton editButton = Ui.secondaryButton("Edit", FontAwesomeSolid.PEN);
    private final JButton deleteButton = Ui.dangerButton("Delete", FontAwesomeSolid.TRASH_ALT);
    private final JButton exportCsvButton = Ui.secondaryButton("Export CSV", FontAwesomeSolid.FILE_CSV);
    private final JLabel countLabel = Ui.label("0 students", 12.5f, java.awt.Font.BOLD, Theme.TEXT_SECONDARY);
    private List<Department> departments = List.of();
    private List<Student> currentRows = List.of();

    public StudentsPage(AppSession session, MainFrame main) {
        this.main = main;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        statusFilter.addItem("All statuses");
        StudentService.statuses().forEach(statusFilter::addItem);
        statusFilter.setPreferredSize(new Dimension(128, 38));

        departmentFilter.addItem(Option.of(null, "All departments"));
        departments = departmentService.findAll();
        for (Department d : departments) {
            departmentFilter.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }
        departmentFilter.setPreferredSize(new Dimension(172, 38));

        addButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected()));
        deleteButton.addActionListener(e -> deleteSelected());

        search.setPreferredSize(new Dimension(250, 38));
        Ui.onTextChange(search, this::reload);
        statusFilter.addActionListener(e -> reload());
        departmentFilter.addActionListener(e -> reload());

        // ---------------- toolbar ----------------
        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new BorderLayout(8, 0));
        JPanel combos = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        combos.add(departmentFilter);
        combos.add(statusFilter);
        filters.add(search, BorderLayout.CENTER);
        filters.add(combos, BorderLayout.EAST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(deleteButton);
        actions.add(editButton);
        actions.add(addButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        // ---------------- table card ----------------
        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 4, 5);
        Ui.badgeColumn(table, 6);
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
        JScrollPane scroll = Ui.tableScroll(table);
        card.add(scroll, BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        JPanel footerLeft = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        footerLeft.add(countLabel);
        exportCsvButton.setFont(Ui.font(Font.BOLD, 12f));
        exportCsvButton.setBorder(new EmptyBorder(5, 10, 5, 10));
        exportCsvButton.addActionListener(e -> exportCsv());
        footerLeft.add(exportCsvButton);
        footer.add(footerLeft, BorderLayout.WEST);
        footer.add(Ui.muted("Double-click a row to edit  ·  click a column header to sort"), BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        updateActions();
    }

    @Override
    public void refreshData() {
        departments = departmentService.findAll();
        Integer previous = departmentFilter.getSelectedItem() instanceof Option<?> o ? (Integer) o.getValue() : null;
        java.awt.event.ActionListener[] listeners = departmentFilter.getActionListeners();
        for (java.awt.event.ActionListener l : listeners) {
            departmentFilter.removeActionListener(l);
        }
        departmentFilter.removeAllItems();
        departmentFilter.addItem(Option.of(null, "All departments"));
        for (Department d : departments) {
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
        String keyword = search.getText();
        String status = (String) statusFilter.getSelectedItem();
        if ("All statuses".equals(status)) {
            status = null;
        }
        Integer deptId = null;
        Object dept = departmentFilter.getSelectedItem();
        if (dept instanceof Option<?> option) {
            deptId = (Integer) option.getValue();
        }
        List<Student> rows = service.search(keyword, status, deptId);
        currentRows = rows;
        model.setRows(rows);
        countLabel.setText(rows.size() + (rows.size() == 1 ? " student" : " students"));
        updateActions();
    }

    private Student selected() {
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
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export students as CSV");
        chooser.setSelectedFile(new File("CampusOne-Students.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV spreadsheet (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ENGLISH).endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            reportService.exportStudentsCsv(currentRows, file);
            Notifications.success(this, "Exported " + currentRows.size() + " student(s) to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void openDialog(Student student) {
        StudentDialog dialog = new StudentDialog(SwingUtilities.getWindowAncestor(this), student,
                departmentService.findAll());
        if (dialog.showDialog()) {
            Student saved = dialog.saved();
            reload();
            Notifications.success(this, student == null
                    ? "Student added successfully.\n" + saved.getFullName() + " (" + saved.getRollNo() + ") can now sign in with the default password Student@123."
                    : "Student record updated successfully.");
        }
    }

    private void deleteSelected() {
        Student student = selected();
        if (student == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Delete " + student.getFullName() + " (" + student.getRollNo() + ")?\n\n"
                        + "This permanently removes the student's portal login, enrollments, attendance history and "
                        + "fee invoices. This action cannot be undone.",
                "Delete student");
        if (!confirmed) {
            return;
        }
        try {
            if (service.delete(student.getId())) {
                Notifications.success(this, "Student deleted successfully.");
            } else {
                Notifications.error(this, "The student no longer exists in the database.");
            }
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
