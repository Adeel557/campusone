package edu.campusone.ui.dialogs;

import edu.campusone.model.Department;
import edu.campusone.model.Student;
import edu.campusone.service.StudentService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.Option;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Window;
import java.time.LocalDate;
import java.util.List;

/** Add / edit form for a student record (also manages the linked portal login). */
public class StudentDialog extends FormDialog {

    private final StudentService service = new StudentService();
    private final Student original;
    private final boolean creating;
    private Student saved;

    private final JTextField firstName = Ui.field("e.g. Hamza");
    private final JTextField lastName = Ui.field("e.g. Ali");
    private final JTextField rollNo = Ui.field("e.g. SP26-BSCS-015");
    private final JTextField email = Ui.field("name@campusone.edu");
    private final JTextField phone = Ui.field("+92-300-1234567");
    private final JComboBox<String> gender = Ui.combo();
    private final JTextField dob = Ui.field("YYYY-MM-DD");
    private final JComboBox<Option<Integer>> department = Ui.combo();
    private final JTextField program = Ui.field("e.g. BS Computer Science");
    private final JSpinner semester = Ui.spinner(new SpinnerNumberModel(1, 1, 12, 1));
    private final JTextField batch = Ui.field("e.g. 2026 – 2030");
    private final JComboBox<String> status = Ui.combo();
    private final JTextField admissionDate = Ui.field("YYYY-MM-DD");
    private final JTextField address = Ui.field("House, street, city");

    public StudentDialog(Window owner, Student student, List<Department> departments) {
        super(owner, student == null ? "Add new student" : "Edit student",
                student == null ? "Create a student profile and a secure portal login at the same time."
                        : "Update the student's academic and contact details. Changes stay in sync with the portal login.",
                FontAwesomeSolid.USER_GRADUATE, Theme.PRIMARY, Theme.PRIMARY_SOFT, 660, student == null ? "Add student" : "Save changes");
        this.original = student;
        this.creating = student == null;

        gender.addItem("Male");
        gender.addItem("Female");
        gender.addItem("Other");
        gender.addItem("Prefer not to say");
        for (String value : StudentService.statuses()) {
            status.addItem(value);
        }
        for (Department d : departments) {
            department.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }

        addField("First name", firstName, 0, 0);
        addField("Last name", lastName, 1, 0);
        addField("Roll number", rollNo, 0, 1);
        addField("Admission date", admissionDate, 1, 1);
        addField("University email", email, 0, 2);
        addField("Phone", phone, 1, 2);
        addField("Gender", gender, 0, 3);
        addField("Date of birth", dob, 1, 3);
        addField("Department", department, 0, 4);
        addField("Degree program", program, 1, 4);
        addField("Current semester", semester, 0, 5);
        addField("Batch", batch, 1, 5);
        addField("Enrollment status", status, 0, 6);
        addField("Home address", address, 1, 6);

        if (creating) {
            department.addActionListener(e -> {
                Integer deptId = selectedValue(department);
                String code = departments.stream().filter(d -> deptId != null && d.getId() == deptId)
                        .map(Department::getCode).findFirst().orElse(null);
                if (code != null) {
                    rollNo.setText(service.suggestRollNo(code));
                }
            });
            if (!departments.isEmpty()) {
                department.setSelectedIndex(0);
                rollNo.setText(service.suggestRollNo(departments.get(0).getCode()));
            }
            admissionDate.setText(LocalDate.now().toString());
            semester.setValue(1);
            program.setText("BS Computer Science");
            status.setSelectedItem("ACTIVE");
            addWideComponent(note("<b>Default portal password:</b> <code>Student@123</code>. The student signs in with "
                    + "this email address and can change it later from their profile."), 7);
        } else {
            firstName.setText(student.getFirstName());
            lastName.setText(student.getLastName());
            rollNo.setText(student.getRollNo());
            email.setText(student.getEmail());
            phone.setText(student.getPhone() == null ? "" : student.getPhone());
            gender.setSelectedItem(student.getGender() == null ? "Prefer not to say" : student.getGender());
            dob.setText(student.getDateOfBirth() == null ? "" : student.getDateOfBirth().toString());
            selectOption(department, student.getDepartmentId());
            program.setText(student.getProgram());
            semester.setValue(Math.max(1, Math.min(12, student.getSemester())));
            batch.setText(student.getBatch() == null ? "" : student.getBatch());
            status.setSelectedItem(student.getStatus());
            admissionDate.setText(student.getAdmissionDate() == null ? "" : student.getAdmissionDate().toString());
            address.setText(student.getAddress() == null ? "" : student.getAddress());
            addWideComponent(note("CGPA is recalculated automatically from graded courses and is shown on the "
                    + "student's transcript."), 7);
        }
    }

    /** The student that was created or updated, or {@code null} if nothing was saved. */
    public Student saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        Student s = original == null ? new Student() : original;
        s.setFirstName(text(firstName));
        s.setLastName(text(lastName));
        s.setRollNo(text(rollNo));
        s.setEmail(text(email));
        s.setPhone(text(phone));
        s.setGender((String) gender.getSelectedItem());
        s.setDateOfBirth(parseDate(text(dob), "Date of birth", false));
        s.setDepartmentId(selectedValue(department));
        s.setProgram(text(program));
        s.setSemester((Integer) semester.getValue());
        s.setBatch(text(batch));
        s.setStatus((String) status.getSelectedItem());
        s.setAdmissionDate(parseDate(text(admissionDate), "Admission date", false));
        s.setAddress(text(address));
        saved = service.save(s);
        return true;
    }
}
