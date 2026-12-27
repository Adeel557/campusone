package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Department;
import edu.campusone.model.Teacher;
import edu.campusone.service.DepartmentService;
import edu.campusone.service.TeacherService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.dialogs.TeacherDialog;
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

/** Admin module: faculty directory with department and status filters. */
public class FacultyPage extends JPanel implements Refreshable {

    private final TeacherService service = new TeacherService();
    private final DepartmentService departmentService = new DepartmentService();

    private final SimpleTableModel<Teacher> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Employee No", 105, Teacher::getEmployeeNo),
            new SimpleTableModel.Column<>("Faculty Member", 165, Teacher::getFullName),
            new SimpleTableModel.Column<>("Department", 105, t -> t.getDepartmentCode() == null ? "—" : t.getDepartmentCode()),
            new SimpleTableModel.Column<>("Designation", 150, Teacher::getDesignation),
            new SimpleTableModel.Column<>("University Email", 215, Teacher::getEmail),
            new SimpleTableModel.Column<>("Status", 95, Teacher::getStatus)));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search name, employee no, email or designation…");
    private final JComboBox<Option<Integer>> departmentFilter = Ui.combo();
    private final JComboBox<String> statusFilter = Ui.combo();
    private final JButton addButton = Ui.primaryButton("Add faculty", FontAwesomeSolid.USER_PLUS);
    private final JButton editButton = Ui.secondaryButton("Edit", FontAwesomeSolid.PEN);
    private final JButton deleteButton = Ui.dangerButton("Delete", FontAwesomeSolid.TRASH_ALT);
    private final JLabel countLabel = Ui.label("0 faculty members", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);

    public FacultyPage(AppSession session, MainFrame main) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        departmentFilter.addItem(Option.of(null, "All departments"));
        for (Department d : departmentService.findAll()) {
            departmentFilter.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }
        departmentFilter.setPreferredSize(new Dimension(172, 38));
        statusFilter.addItem("All statuses");
        TeacherService.statuses().forEach(statusFilter::addItem);
        statusFilter.setPreferredSize(new Dimension(128, 38));
        search.setPreferredSize(new Dimension(245, 38));

        Ui.onTextChange(search, this::reload);
        departmentFilter.addActionListener(e -> reload());
        statusFilter.addActionListener(e -> reload());
        addButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected()));
        deleteButton.addActionListener(e -> deleteSelected());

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

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.badgeColumn(table, 5);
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
        footer.add(Ui.muted("Faculty can sign in with the default password Teacher@123"), BorderLayout.EAST);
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
        String status = (String) statusFilter.getSelectedItem();
        if ("All statuses".equals(status)) {
            status = null;
        }
        List<Teacher> rows = service.search(search.getText(), deptId, status);
        model.setRows(rows);
        countLabel.setText(rows.size() + (rows.size() == 1 ? " faculty member" : " faculty members"));
        updateActions();
    }

    private Teacher selected() {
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

    private void openDialog(Teacher teacher) {
        TeacherDialog dialog = new TeacherDialog(SwingUtilities.getWindowAncestor(this), teacher,
                departmentService.findAll());
        if (dialog.showDialog()) {
            Teacher saved = dialog.saved();
            reload();
            Notifications.success(this, teacher == null
                    ? "Faculty member added successfully.\n" + saved.getFullName() + " can sign in with the default password Teacher@123."
                    : "Faculty record updated successfully.");
        }
    }

    private void deleteSelected() {
        Teacher teacher = selected();
        if (teacher == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Delete " + teacher.getFullName() + " (" + teacher.getEmployeeNo() + ")?\n\n"
                        + "The portal login will be removed. Courses assigned to this faculty member will remain in "
                        + "the catalog as unassigned.",
                "Delete faculty member");
        if (!confirmed) {
            return;
        }
        try {
            if (service.delete(teacher.getId())) {
                Notifications.success(this, "Faculty member deleted successfully.");
            } else {
                Notifications.error(this, "The faculty member no longer exists in the database.");
            }
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
