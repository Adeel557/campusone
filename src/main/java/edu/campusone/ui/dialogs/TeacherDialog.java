package edu.campusone.ui.dialogs;

import edu.campusone.model.Department;
import edu.campusone.model.Teacher;
import edu.campusone.service.TeacherService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.Option;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;

/** Add / edit form for a faculty member. */
public class TeacherDialog extends FormDialog {

    private final TeacherService service = new TeacherService();
    private final Teacher original;
    private Teacher saved;

    private final JTextField firstName = Ui.field("e.g. Ayesha");
    private final JTextField lastName = Ui.field("e.g. Khan");
    private final JTextField employeeNo = Ui.field("e.g. T-1009");
    private final JTextField joiningDate = Ui.field("YYYY-MM-DD");
    private final JTextField email = Ui.field("name@campusone.edu");
    private final JTextField phone = Ui.field("+92-300-1234567");
    private final JComboBox<Option<Integer>> department = Ui.combo();
    private final JTextField designation = Ui.field("e.g. Assistant Professor");
    private final JTextField qualification = Ui.field("e.g. PhD Computer Science");
    private final JTextField office = Ui.field("e.g. C-214");
    private final JComboBox<String> status = Ui.combo();

    public TeacherDialog(Window owner, Teacher teacher, List<Department> departments) {
        super(owner, teacher == null ? "Add faculty member" : "Edit faculty member",
                teacher == null ? "Create a faculty profile and portal login in one step."
                        : "Update this faculty member's profile and portal access.",
                FontAwesomeSolid.CHALKBOARD_TEACHER, Theme.TEAL, Theme.TEAL_SOFT, 660,
                teacher == null ? "Add faculty" : "Save changes");
        this.original = teacher;

        for (String value : TeacherService.statuses()) {
            status.addItem(value);
        }
        for (Department d : departments) {
            department.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }

        addField("First name", firstName, 0, 0);
        addField("Last name", lastName, 1, 0);
        addField("Employee number", employeeNo, 0, 1);
        addField("Joining date", joiningDate, 1, 1);
        addField("University email", email, 0, 2);
        addField("Phone", phone, 1, 2);
        addField("Department", department, 0, 3);
        addField("Designation", designation, 1, 3);
        addField("Highest qualification", qualification, 0, 4);
        addField("Office / cabin", office, 1, 4);
        addField("Employment status", status, 0, 5);

        if (teacher == null) {
            if (!departments.isEmpty()) {
                department.setSelectedIndex(0);
            }
            joiningDate.setText(LocalDate.now().toString());
            status.setSelectedItem("ACTIVE");
            office.setText("C-101");
            qualification.setText("PhD");
            addWideComponent(note("<b>Default portal password:</b> <code>Teacher@123</code>. The faculty member signs in "
                    + "with this email address. Inactive faculty cannot access the portal."), 6);
        } else {
            firstName.setText(teacher.getFirstName());
            lastName.setText(teacher.getLastName());
            employeeNo.setText(teacher.getEmployeeNo());
            email.setText(teacher.getEmail());
            phone.setText(teacher.getPhone() == null ? "" : teacher.getPhone());
            selectOption(department, teacher.getDepartmentId());
            designation.setText(teacher.getDesignation());
            qualification.setText(teacher.getQualification() == null ? "" : teacher.getQualification());
            office.setText(teacher.getOffice() == null ? "" : teacher.getOffice());
            status.setSelectedItem(teacher.getStatus());
            joiningDate.setText(teacher.getJoiningDate() == null ? "" : teacher.getJoiningDate().toString());
            addWideComponent(note("Deleting a faculty member keeps their courses in the catalog but leaves those "
                    + "courses unassigned until you pick a new teacher."), 6);
        }
    }

    public Teacher saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        Teacher t = original == null ? new Teacher() : original;
        t.setFirstName(text(firstName));
        t.setLastName(text(lastName));
        t.setEmployeeNo(text(employeeNo));
        t.setEmail(text(email));
        t.setPhone(text(phone));
        t.setDepartmentId(selectedValue(department));
        t.setDesignation(text(designation));
        t.setQualification(text(qualification));
        t.setOffice(text(office));
        t.setStatus((String) status.getSelectedItem());
        t.setJoiningDate(parseDate(text(joiningDate), "Joining date", false));
        saved = service.save(t);
        return true;
    }
}
