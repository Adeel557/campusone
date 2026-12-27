package edu.campusone.ui.dialogs;

import edu.campusone.exception.AppException;
import edu.campusone.model.Enrollment;
import edu.campusone.service.EnrollmentService;
import edu.campusone.service.StandardGradeScale;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Window;
import java.util.Locale;

/**
 * Lets a faculty member enter or change marks for one student. The letter
 * grade preview updates as the teacher types, using the same GradeScale that
 * the service layer applies when saving.
 */
public class MarksDialog extends FormDialog {

    private final EnrollmentService service = new EnrollmentService();
    private final Enrollment enrollment;
    private final JTextField marksField = Ui.field("Marks between 0 and 100");
    private final JLabel preview = new JLabel(" ");
    private double savedMarks;
    private String savedGrade;

    public MarksDialog(Window owner, Enrollment enrollment) {
        super(owner, enrollment.getMarks() == null ? "Record marks" : "Update marks",
                enrollment.getCourseCode() + " — " + enrollment.getCourseTitle(),
                FontAwesomeSolid.PEN, Theme.WARNING, Theme.WARNING_SOFT, 540,
                enrollment.getMarks() == null ? "Save marks" : "Update marks");
        this.enrollment = enrollment;

        RoundedPanel studentCard = new RoundedPanel(new BorderLayout(), Theme.SURFACE_ALT, 12, Theme.BORDER);
        studentCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        JPanel names = Ui.vertical();
        names.add(Ui.label(enrollment.getStudentName(), 15f, Font.BOLD, Theme.TEXT));
        names.add(Ui.label(enrollment.getRollNo() + " · " + enrollment.getProgram() + " · Semester "
                + enrollment.getSemester(), 12f, Font.PLAIN, Theme.MUTED));
        studentCard.add(names, BorderLayout.CENTER);
        String current = enrollment.getMarks() == null ? "Not graded yet"
                : String.format(Locale.ENGLISH, "%.1f%%  ·  %s", enrollment.getMarks(), enrollment.getGrade());
        JLabel currentLabel = Ui.label(current, 12.5f, Font.BOLD, Theme.PRIMARY_DARK);
        studentCard.add(currentLabel, BorderLayout.EAST);
        addWideComponent(studentCard, 0);

        addField("Marks obtained (out of 100)", marksField, 0, 1, 2);

        preview.setFont(Ui.font(Font.BOLD, 13.5f));
        preview.setForeground(Theme.MUTED);
        preview.setBorder(new EmptyBorder(0, 2, 10, 0));
        addWideComponent(preview, 2);

        addWideComponent(note("<b>Scale:</b> A ≥ 90 · A- ≥ 85 · B+ ≥ 80 · B ≥ 75 · B- ≥ 70 · C+ ≥ 65 · C ≥ 60 · "
                + "C- ≥ 55 · D ≥ 50 · F below 50. Saving recalculates the student's CGPA immediately."), 3);

        if (enrollment.getMarks() != null) {
            marksField.setText(enrollment.getMarks() % 1 == 0
                    ? String.valueOf(enrollment.getMarks().longValue())
                    : String.valueOf(enrollment.getMarks()));
        }
        Ui.onTextChange(marksField, this::updatePreview);
        updatePreview();
    }

    private void updatePreview() {
        String raw = marksField.getText() == null ? "" : marksField.getText().trim();
        if (raw.isEmpty()) {
            preview.setText("Enter marks to preview the letter grade");
            preview.setForeground(Theme.MUTED);
            return;
        }
        try {
            double value = Double.parseDouble(raw);
            if (value < 0 || value > 100) {
                preview.setText("Marks must be between 0 and 100");
                preview.setForeground(Theme.DANGER);
                return;
            }
            String grade = StandardGradeScale.INSTANCE.gradeFor(value);
            double points = StandardGradeScale.INSTANCE.gradePointFor(grade);
            preview.setText(String.format(Locale.ENGLISH, "Letter grade: %s  ·  %.1f grade points  ·  %s",
                    grade, points, StandardGradeScale.INSTANCE.remarkFor(grade)));
            preview.setForeground("F".equals(grade) ? Theme.DANGER : Theme.SUCCESS_DARK);
        } catch (NumberFormatException ex) {
            preview.setText("Marks must be a number, for example 84.5");
            preview.setForeground(Theme.DANGER);
        }
    }

    public double savedMarks() {
        return savedMarks;
    }

    public String savedGrade() {
        return savedGrade;
    }

    @Override
    protected boolean onSave() {
        String raw = marksField.getText() == null ? "" : marksField.getText().trim();
        if (raw.isEmpty()) {
            throw new AppException("Please enter the marks obtained (0 – 100).");
        }
        double value;
        try {
            value = Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            throw new AppException("Marks must be a number between 0 and 100.");
        }
        if (value < 0 || value > 100) {
            throw new AppException("Marks must be between 0 and 100.");
        }
        savedGrade = service.saveMarks(enrollment.getId(), value);
        savedMarks = value;
        return true;
    }
}
