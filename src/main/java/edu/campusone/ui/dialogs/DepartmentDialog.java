package edu.campusone.ui.dialogs;

import edu.campusone.model.Department;
import edu.campusone.service.DepartmentService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JTextField;
import java.awt.Window;

/** Add / edit modal form for an academic department. */
public class DepartmentDialog extends FormDialog {

    private final DepartmentService service = new DepartmentService();
    private final Department original;
    private Department saved;

    private final JTextField code = Ui.field("e.g. SE");
    private final JTextField name = Ui.field("e.g. Software Engineering");
    private final JTextField building = Ui.field("e.g. Academic Block D");
    private final JTextField hod = Ui.field("e.g. Dr. Bilal Ahmed");

    public DepartmentDialog(Window owner, Department department) {
        super(owner, department == null ? "Add department" : "Edit department",
                department == null ? "Create a new academic department to organize students, faculty and courses."
                        : "Update department details, building location or head of department.",
                FontAwesomeSolid.BUILDING, Theme.TEAL, Theme.TEAL_SOFT, 560,
                department == null ? "Add department" : "Save changes");
        this.original = department;

        addField("Department code", code, 0, 0);
        addField("Building / block", building, 1, 0);
        addField("Department name", name, 0, 1, 2);
        addField("Head of department (HOD)", hod, 0, 2, 2);

        if (department == null) {
            addWideComponent(note("Codes are uppercase (2–10 characters), such as <b>CS</b>, <b>SE</b> or <b>BBA</b>. "
                    + "New departments appear immediately in student, faculty and course filters."), 3);
        } else {
            code.setText(department.getCode());
            name.setText(department.getName());
            building.setText(department.getBuilding() == null ? "" : department.getBuilding());
            hod.setText(department.getHod() == null ? "" : department.getHod());
            addWideComponent(note("Deleting a department keeps existing students, faculty and courses, but clears "
                    + "their department link until reassigned."), 3);
        }
    }

    public Department saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        Department d = original == null ? new Department() : original;
        d.setCode(text(code));
        d.setName(text(name));
        d.setBuilding(text(building));
        d.setHod(text(hod));
        saved = service.save(d);
        return true;
    }
}
