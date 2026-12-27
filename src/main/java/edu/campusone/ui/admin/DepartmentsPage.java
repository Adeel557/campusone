package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Department;
import edu.campusone.service.DepartmentService;
import edu.campusone.service.DepartmentService.DepartmentOverview;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.components.StatCard;
import edu.campusone.ui.dialogs.DepartmentDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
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
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/** Admin module: manage academic departments and monitor head-counts across the university. */
public class DepartmentsPage extends JPanel implements Refreshable {

    private final DepartmentService service = new DepartmentService();

    private final StatCard deptCountCard = new StatCard("Departments", "0", "Academic units",
            FontAwesomeSolid.BUILDING, Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final StatCard studentTotalCard = new StatCard("Assigned students", "0", "Across departments",
            FontAwesomeSolid.USER_GRADUATE, Theme.TEAL, Theme.TEAL_SOFT);
    private final StatCard facultyTotalCard = new StatCard("Assigned faculty", "0", "Teaching staff",
            FontAwesomeSolid.CHALKBOARD_TEACHER, Theme.WARNING, Theme.WARNING_SOFT);
    private final StatCard courseTotalCard = new StatCard("Catalog courses", "0", "Linked to departments",
            FontAwesomeSolid.BOOK_OPEN, Theme.PURPLE, Theme.PURPLE_SOFT);

    private final SimpleTableModel<DepartmentOverview> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Code", 75, o -> o.department().getCode()),
            new SimpleTableModel.Column<>("Department Name", 230, o -> o.department().getName()),
            new SimpleTableModel.Column<>("Building", 150, o -> o.department().getBuilding() == null ? "—" : o.department().getBuilding()),
            new SimpleTableModel.Column<>("Head of Department", 180, o -> o.department().getHod() == null ? "—" : o.department().getHod()),
            new SimpleTableModel.Column<>("Students", 78, DepartmentOverview::studentCount),
            new SimpleTableModel.Column<>("Faculty", 72, DepartmentOverview::teacherCount),
            new SimpleTableModel.Column<>("Courses", 72, DepartmentOverview::courseCount)));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search code, name, building or HOD…");
    private final JButton addButton = Ui.primaryButton("Add department", FontAwesomeSolid.PLUS);
    private final JButton editButton = Ui.secondaryButton("Edit", FontAwesomeSolid.PEN);
    private final JButton deleteButton = Ui.dangerButton("Delete", FontAwesomeSolid.TRASH_ALT);
    private final JLabel countLabel = Ui.label("0 departments", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);

    public DepartmentsPage(AppSession session, MainFrame main) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(deptCountCard);
        cards.add(studentTotalCard);
        cards.add(facultyTotalCard);
        cards.add(courseTotalCard);
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setPreferredSize(new Dimension(900, 122));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));

        search.setPreferredSize(new Dimension(280, 38));
        Ui.onTextChange(search, this::reload);
        addButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected() == null ? null : selected().department()));
        deleteButton.addActionListener(e -> deleteSelected());

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        toolbar.add(search, BorderLayout.CENTER);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(deleteButton);
        actions.add(editButton);
        actions.add(addButton);
        toolbar.add(actions, BorderLayout.EAST);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JPanel north = Ui.vertical();
        north.add(cards);
        north.add(Ui.vgap(14));
        north.add(toolbar);
        add(north, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 0, 4, 5, 6);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) {
                    openDialog(selected().department());
                }
            }
        });

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(Ui.muted("Double-click a row to edit  ·  counts update live from PostgreSQL"), BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        updateActions();
    }

    @Override
    public void refreshData() {
        reload();
    }

    private void reload() {
        List<DepartmentOverview> all = service.searchOverviews(null);
        int students = 0;
        int faculty = 0;
        int courses = 0;
        for (DepartmentOverview o : all) {
            students += o.studentCount();
            faculty += o.teacherCount();
            courses += o.courseCount();
        }
        deptCountCard.setValue(String.valueOf(all.size()));
        studentTotalCard.setValue(String.valueOf(students));
        facultyTotalCard.setValue(String.valueOf(faculty));
        courseTotalCard.setValue(String.valueOf(courses));

        List<DepartmentOverview> rows = service.searchOverviews(search.getText());
        model.setRows(rows);
        countLabel.setText(rows.size() + (rows.size() == 1 ? " department" : " departments"));
        updateActions();
    }

    private DepartmentOverview selected() {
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

    private void openDialog(Department department) {
        try {
            DepartmentDialog dialog = new DepartmentDialog(SwingUtilities.getWindowAncestor(this), department);
            if (dialog.showDialog()) {
                Department saved = dialog.saved();
                reload();
                Notifications.success(this, department == null
                        ? "Department created successfully.\n" + saved.getCode() + " — " + saved.getName() + "."
                        : "Department updated successfully.");
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void deleteSelected() {
        DepartmentOverview ov = selected();
        if (ov == null) {
            return;
        }
        Department d = ov.department();
        boolean confirmed = Notifications.confirm(this,
                "Delete department " + d.getCode() + " — " + d.getName() + "?\n\n"
                        + ov.studentCount() + " student(s), " + ov.teacherCount() + " faculty member(s) and "
                        + ov.courseCount() + " course(s) will remain in the system with no department assigned.",
                "Delete department");
        if (!confirmed) {
            return;
        }
        try {
            if (service.delete(d.getId())) {
                Notifications.success(this, "Department deleted successfully.");
            } else {
                Notifications.error(this, "The department no longer exists in the database.");
            }
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
