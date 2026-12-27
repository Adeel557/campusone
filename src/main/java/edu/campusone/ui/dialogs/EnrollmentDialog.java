package edu.campusone.ui.dialogs;

import edu.campusone.exception.AppException;
import edu.campusone.model.Course;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Student;
import edu.campusone.service.EnrollmentService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.Option;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Window;
import java.util.List;

/**
 * Enrolls a student in a course, or edits an existing registration (status
 * and marks). Marks are converted to a letter grade by the service layer.
 */
public class EnrollmentDialog extends FormDialog {

    private final EnrollmentService service = new EnrollmentService();
    private final Enrollment original;
    private Enrollment saved;

    private final JComboBox<Option<Integer>> student = Ui.combo();
    private final JComboBox<Option<Integer>> course = Ui.combo();
    private final JComboBox<String> status = Ui.combo();
    private final JTextField marks = Ui.field("0 – 100 (leave blank if not graded)");

    public EnrollmentDialog(Window owner, Enrollment enrollment, List<Student> students, List<Course> courses) {
        super(owner, enrollment == null ? "New enrollment" : "Edit enrollment",
                enrollment == null ? "Register an active student in an open course. Duplicate and capacity rules are checked automatically."
                        : "Update the registration status or record marks. The letter grade and CGPA are recalculated automatically.",
                FontAwesomeSolid.CLIPBOARD_LIST, Theme.PRIMARY, Theme.PRIMARY_SOFT, 620,
                enrollment == null ? "Enroll student" : "Save changes");
        this.original = enrollment;

        student.setPreferredSize(new java.awt.Dimension(520, 38));
        course.setPreferredSize(new java.awt.Dimension(520, 38));
        for (Student s : students) {
            student.addItem(Option.of(s.getId(), s.getRollNo() + " — " + s.getFullName()
                    + (s.getStatus().equals("ACTIVE") ? "" : " (" + s.getStatus().toLowerCase() + ")")));
        }
        for (Course c : courses) {
            course.addItem(Option.of(c.getId(), c.getCode() + " — " + c.getTitle() + " ("
                    + Math.max(0, c.getCapacity() - c.getEnrolledCount()) + " seats free)"));
        }

        if (enrollment == null) {
            addField("Student", student, 0, 0, 2);
            addField("Course", course, 0, 1, 2);
            addWideComponent(note("Only <b>active</b> students can be enrolled, and only in <b>open</b> courses with a free "
                    + "seat. Selecting a student who previously dropped the course reactivates the old registration."), 2);
        } else {
            status.addItem("ENROLLED");
            status.addItem("COMPLETED");
            status.addItem("DROPPED");
            JTextField studentLabel = Ui.field("");
            studentLabel.setText(enrollment.getRollNo() + " — " + enrollment.getStudentName());
            studentLabel.setEditable(false);
            JTextField courseLabel = Ui.field("");
            courseLabel.setText(enrollment.getCourseCode() + " — " + enrollment.getCourseTitle());
            courseLabel.setEditable(false);
            addField("Student", studentLabel, 0, 0, 2);
            addField("Course", courseLabel, 0, 1, 2);
            addField("Registration status", status, 0, 2);
            addField("Marks (0 – 100)", marks, 1, 2);
            status.setSelectedItem(enrollment.getStatus());
            marks.setText(enrollment.getMarks() == null ? "" : String.valueOf(enrollment.getMarks()));
            addWideComponent(note("Leave marks blank to clear an existing result. Setting the status to <b>Dropped</b> "
                    + "removes the student's attendance for this course and recalculates their CGPA."), 3);
        }
    }

    public Enrollment saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        if (original == null) {
            Integer studentId = selectedValue(student);
            Integer courseId = selectedValue(course);
            if (studentId == null || courseId == null) {
                throw new AppException("Please select both a student and a course.");
            }
            service.enroll(studentId, courseId);
            saved = service.search(null, courseId, null).stream()
                    .filter(e -> e.getStudentId() == studentId && !"DROPPED".equals(e.getStatus()))
                    .findFirst().orElse(null);
            return true;
        }

        String newStatus = (String) status.getSelectedItem();
        String marksText = text(marks);
        Double marksValue = null;
        if (!marksText.isEmpty()) {
            try {
                marksValue = Double.parseDouble(marksText);
            } catch (NumberFormatException ex) {
                throw new AppException("Marks must be a number between 0 and 100.");
            }
            if (marksValue < 0 || marksValue > 100) {
                throw new AppException("Marks must be between 0 and 100.");
            }
        }
        if ("DROPPED".equals(newStatus) && marksValue != null) {
            throw new AppException("Marks cannot be recorded for a dropped enrollment. Clear the marks field first.");
        }

        Enrollment change = new Enrollment();
        change.setId(original.getId());
        change.setStatus(newStatus);
        change.setMarks(marksValue);
        saved = service.save(change);
        return true;
    }
}
