package edu.campusone.ui.dialogs;

import edu.campusone.model.Course;
import edu.campusone.model.Department;
import edu.campusone.model.Teacher;
import edu.campusone.service.CourseService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.Option;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.Dimension;
import java.awt.Window;
import java.time.LocalTime;
import java.util.List;

/** Add / edit form for a course in the catalog. */
public class CourseDialog extends FormDialog {

    private final CourseService service = new CourseService();
    private final Course original;
    private final List<Teacher> teachers;
    private Course saved;

    private final JTextField code = Ui.field("e.g. CS-410");
    private final JTextField title = Ui.field("e.g. Software Engineering");
    private final JComboBox<Option<Integer>> department = Ui.combo();
    private final JComboBox<Option<Integer>> teacher = Ui.combo();
    private final JSpinner credits = Ui.spinner(new SpinnerNumberModel(3, 1, 6, 1));
    private final JSpinner capacity = Ui.spinner(new SpinnerNumberModel(40, 1, 500, 5));
    private final JComboBox<String> day = Ui.combo();
    private final JTextField room = Ui.field("e.g. C-204 or Lab-2");
    private final JTextField startTime = Ui.field("e.g. 09:00 or 2:30 PM");
    private final JTextField endTime = Ui.field("e.g. 10:30");
    private final JComboBox<String> status = Ui.combo();
    private final JTextArea description = Ui.textArea(3, "Short description shown to students (optional)");

    public CourseDialog(Window owner, Course course, List<Department> departments, List<Teacher> teachers) {
        super(owner, course == null ? "Add new course" : "Edit course",
                course == null ? "Create a catalog course, assign an instructor and schedule its weekly class."
                        : "Update course details, instructor, schedule or seat capacity.",
                FontAwesomeSolid.BOOK_OPEN, Theme.PRIMARY, Theme.PRIMARY_SOFT, 680, course == null ? "Add course" : "Save changes");
        this.original = course;
        this.teachers = teachers;

        for (String value : CourseService.statuses()) {
            status.addItem(value);
        }
        for (String value : CourseService.days()) {
            day.addItem(value);
        }
        for (Department d : departments) {
            department.addItem(Option.of(d.getId(), d.getCode() + " — " + d.getName()));
        }
        teacher.addItem(Option.of(null, "Unassigned (assign later)"));
        for (Teacher t : teachers) {
            teacher.addItem(Option.of(t.getId(), t.getFullName() + " · " + t.getDesignation()
                    + (t.getDepartmentCode() == null ? "" : " (" + t.getDepartmentCode() + ")")));
        }

        addField("Course code", code, 0, 0);
        addField("Course title", title, 1, 0);
        addField("Department", department, 0, 1);
        addField("Instructor", teacher, 1, 1);
        addField("Credit hours", credits, 0, 2);
        addField("Seat capacity", capacity, 1, 2);
        addField("Class day", day, 0, 3);
        addField("Room / lab", room, 1, 3);
        addField("Start time", startTime, 0, 4);
        addField("End time", endTime, 1, 4);
        addField("Course status", status, 0, 5);
        javax.swing.JScrollPane descScroll = Ui.textAreaScroll(description);
        descScroll.setPreferredSize(new Dimension(600, 82));
        addField("Description (optional)", descScroll, 0, 6, 2);
        addWideComponent(note("Times accept 24-hour (<b>14:30</b>) or 12-hour (<b>2:30 PM</b>) formats. "
                + "Set status to <b>Closed</b> to stop new enrollments."), 7);

        if (course == null) {
            if (!departments.isEmpty()) {
                department.setSelectedIndex(0);
            }
            status.setSelectedItem("OPEN");
            day.setSelectedItem("Monday");
        } else {
            code.setText(course.getCode());
            title.setText(course.getTitle());
            selectOption(department, course.getDepartmentId());
            selectOption(teacher, course.getTeacherId());
            credits.setValue(Math.max(1, Math.min(6, course.getCreditHours())));
            capacity.setValue(Math.max(1, Math.min(500, course.getCapacity())));
            day.setSelectedItem(course.getScheduleDay());
            room.setText(course.getRoom() == null ? "" : course.getRoom());
            startTime.setText(course.getStartTime() == null ? "" : course.getStartTime().toString());
            endTime.setText(course.getEndTime() == null ? "" : course.getEndTime().toString());
            status.setSelectedItem(course.getStatus());
            description.setText(course.getDescription() == null ? "" : course.getDescription());
        }
    }

    public Course saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        Course c = original == null ? new Course() : original;
        c.setCode(text(code));
        c.setTitle(text(title));
        c.setDescription(description.getText());
        c.setDepartmentId(selectedValue(department));
        c.setTeacherId(selectedValue(teacher));
        c.setCreditHours((Integer) credits.getValue());
        c.setCapacity((Integer) capacity.getValue());
        c.setScheduleDay((String) day.getSelectedItem());
        c.setRoom(text(room));
        c.setStartTime(parseTime(text(startTime), "Start time"));
        c.setEndTime(parseTime(text(endTime), "End time"));
        c.setStatus((String) status.getSelectedItem());
        if (c.getStartTime() == null) {
            throw new edu.campusone.exception.AppException("Please enter a start time, for example 09:00.");
        }
        if (c.getEndTime() == null) {
            throw new edu.campusone.exception.AppException("Please enter an end time, for example 10:30.");
        }
        saved = service.save(c);
        return true;
    }
}
