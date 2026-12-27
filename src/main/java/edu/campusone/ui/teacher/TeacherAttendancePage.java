package edu.campusone.ui.teacher;

import edu.campusone.model.AppSession;
import edu.campusone.model.AttendanceRecord;
import edu.campusone.model.Course;
import edu.campusone.model.Teacher;
import edu.campusone.service.AttendanceService;
import edu.campusone.service.CourseService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BadgeRenderer;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableColumn;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Faculty module: pick a course and date, then edit attendance inline in a
 * JTable (JComboBox status editor + free-text remarks) and save it in one
 * transaction. Existing marks for the same date are updated.
 */
public class TeacherAttendancePage extends JPanel implements Refreshable {

    private static final String[] STATUSES = {"PRESENT", "ABSENT", "LATE", "EXCUSED"};

    private final AppSession session;
    private final CourseService courseService = new CourseService();
    private final AttendanceService service = new AttendanceService();

    private final JComboBox<Option<Integer>> courseCombo = Ui.combo();
    private final JTextField dateField = Ui.field("YYYY-MM-DD");
    private final JButton loadButton = Ui.secondaryButton("Load roster", FontAwesomeSolid.SYNC_ALT);
    private final JButton allPresentButton = Ui.softButton("Mark all present", FontAwesomeSolid.CHECK);
    private final JButton saveButton = Ui.primaryButton("Save attendance", FontAwesomeSolid.SAVE);
    private final JLabel statusLabel = Ui.label("Choose a course and date to begin", 12.5f, Font.BOLD, Theme.MUTED);
    private final JLabel countLabel = Ui.label("0 students", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);

    private final RosterTableModel model = new RosterTableModel();
    private final JTable table = new JTable(model);

    private boolean adjusting;
    private Integer loadedCourseId;
    private LocalDate loadedDate;

    public TeacherAttendancePage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        courseCombo.setPreferredSize(new Dimension(300, 38));
        dateField.setPreferredSize(new Dimension(130, 38));

        courseCombo.addActionListener(e -> {
            if (!adjusting) {
                loadRoster();
            }
        });
        loadButton.addActionListener(e -> loadRoster());
        dateField.addActionListener(e -> loadRoster());
        allPresentButton.addActionListener(e -> markAllPresent());
        saveButton.addActionListener(e -> save());

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        filters.add(Ui.label("Course", 12f, Font.BOLD, Theme.TEXT_SECONDARY));
        filters.add(courseCombo);
        filters.add(Ui.label("Date", 12f, Font.BOLD, Theme.TEXT_SECONDARY));
        filters.add(dateField);
        filters.add(loadButton);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(allPresentButton);
        actions.add(saveButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        Ui.styleTable(table);
        table.setRowHeight(46);
        table.putClientProperty("terminateEditOnFocusLost", true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
        table.getColumnModel().getColumn(3).setPreferredWidth(360);
        TableColumn statusColumn = table.getColumnModel().getColumn(2);
        JComboBox<String> editorBox = new JComboBox<>(STATUSES);
        editorBox.setFont(Ui.font(Font.PLAIN, 13f));
        statusColumn.setCellEditor(new javax.swing.DefaultCellEditor(editorBox));
        statusColumn.setCellRenderer(new BadgeRenderer());
        table.setDefaultRenderer(Object.class, new UiStatusRenderer());

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(statusLabel, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        // Placeholder card before any course is loaded.
        model.setRows(new ArrayList<>());
    }

    @Override
    public void refreshData() {
        adjusting = true;
        try {
            Teacher teacher = session.getTeacher();
            List<Course> courses = teacher == null ? List.of() : courseService.findByTeacherId(teacher.getId());
            Integer previous = null;
            if (courseCombo.getSelectedItem() instanceof Option<?> option) {
                previous = (Integer) option.getValue();
            }
            courseCombo.removeAllItems();
            for (Course c : courses) {
                courseCombo.addItem(Option.of(c.getId(), c.getCode() + " — " + c.getTitle()));
            }
            if (previous != null) {
                for (int i = 0; i < courseCombo.getItemCount(); i++) {
                    if (previous.equals(courseCombo.getItemAt(i).getValue())) {
                        courseCombo.setSelectedIndex(i);
                        break;
                    }
                }
            }
            if (dateField.getText() == null || dateField.getText().isBlank()) {
                dateField.setText(LocalDate.now().toString());
            }
        } finally {
            adjusting = false;
        }
        if (courseCombo.getItemCount() == 0) {
            model.setRows(new ArrayList<>());
            statusLabel.setText("No courses are assigned to you yet");
            countLabel.setText("0 students");
            saveButton.setEnabled(false);
            allPresentButton.setEnabled(false);
            return;
        }
        Integer selectedCourse = selectedCourseId();
        LocalDate selectedDate = parsedDateSilently();
        if (loadedCourseId != null && loadedCourseId.equals(selectedCourse) && loadedDate != null
                && loadedDate.equals(selectedDate) && !model.isDirty()) {
            return; // already showing fresh data for this course and date
        }
        loadRoster();
    }

    private Integer selectedCourseId() {
        return courseCombo.getSelectedItem() instanceof Option<?> option ? (Integer) option.getValue() : null;
    }

    private LocalDate parsedDateSilently() {
        try {
            return LocalDate.parse(dateField.getText().trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private void loadRoster() {
        if (adjusting) {
            return;
        }
        if (loadedCourseId != null && loadedCourseId.equals(selectedCourseId()) && loadedDate != null
                && loadedDate.equals(parsedDateSilently()) && !model.isDirty()) {
            return;
        }
        Integer courseId = selectedCourseId();
        if (courseId == null) {
            return;
        }
        final LocalDate date;
        try {
            String raw = dateField.getText() == null ? "" : dateField.getText().trim();
            date = LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            Notifications.error(this, "Please enter a valid attendance date in YYYY-MM-DD format, for example "
                    + LocalDate.now() + ".");
            return;
        }
        if (date.isAfter(LocalDate.now())) {
            Notifications.error(this, "Attendance cannot be recorded for a future date. Choose today or an earlier date.");
            return;
        }
        try {
            if (table.isEditing()) {
                table.getCellEditor().stopCellEditing();
            }
            List<AttendanceRecord> rows = service.getRoster(courseId, date);
            if (rows.isEmpty()) {
                model.setRows(new ArrayList<>());
                loadedCourseId = courseId;
                loadedDate = date;
                countLabel.setText("0 students");
                statusLabel.setText("No students are enrolled in this course");
                saveButton.setEnabled(false);
                allPresentButton.setEnabled(false);
                return;
            }
            int alreadyMarked = 0;
            for (AttendanceRecord r : rows) {
                if (r.getStatus() == null || r.getStatus().isBlank()) {
                    r.setStatus("PRESENT"); // sensible default for a new session
                    r.setRemarks(null);
                } else {
                    alreadyMarked++;
                }
            }
            model.setRows(rows);
            loadedCourseId = courseId;
            loadedDate = date;
            saveButton.setEnabled(true);
            allPresentButton.setEnabled(true);
            countLabel.setText(rows.size() + (rows.size() == 1 ? " student" : " students")
                    + (alreadyMarked == rows.size() ? " · attendance already recorded for this date" : ""));
            statusLabel.setForeground(Theme.SUCCESS_DARK);
            statusLabel.setText(alreadyMarked == rows.size() ? "Showing saved attendance" : "New session — review and save");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void markAllPresent() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        boolean changed = false;
        for (AttendanceRecord r : model.rows) {
            if (!"PRESENT".equals(r.getStatus())) {
                r.setStatus("PRESENT");
                changed = true;
            }
        }
        if (changed) {
            model.markDirty();
        }
    }

    private void save() {
        if (table.isEditing()) {
            try {
                if (!table.getCellEditor().stopCellEditing()) {
                    return;
                }
            } catch (Exception ignored) {
                // fall through to validation below
            }
        }
        Integer courseId = selectedCourseId();
        LocalDate date = parsedDateSilently();
        if (courseId == null || date == null) {
            Notifications.error(this, "Please choose a course and a valid date first.");
            return;
        }
        if (loadedCourseId == null || !loadedCourseId.equals(courseId) || loadedDate == null || !loadedDate.equals(date)) {
            Notifications.error(this, "Please load the roster for the selected course and date before saving.");
            return;
        }
        if (model.rows.isEmpty()) {
            Notifications.error(this, "There are no students to mark for this course.");
            return;
        }
        try {
            int present = 0;
            int absent = 0;
            int late = 0;
            for (AttendanceRecord r : model.rows) {
                switch (r.getStatus() == null ? "" : r.getStatus()) {
                    case "PRESENT" -> present++;
                    case "ABSENT" -> absent++;
                    case "LATE" -> late++;
                    default -> {
                    }
                }
            }
            service.saveAttendance(courseId, date, model.rows, session.getUserId());
            model.clearDirty();
            statusLabel.setForeground(Theme.SUCCESS_DARK);
            statusLabel.setText("Saved successfully");
            countLabel.setText(model.rows.size() + " students · " + present + " present, " + absent
                    + " absent, " + late + " late");
            Notifications.success(this, "Attendance saved successfully for " + date + ".\n"
                    + present + " present · " + absent + " absent · " + late + " late · "
                    + (model.rows.size() - present - absent - late) + " excused.");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    /** Padded renderer for the read-only text columns; the status column uses BadgeRenderer. */
    private static final class UiStatusRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value == null ? "—" : value, isSelected, false, row, column);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setFont(Ui.font(column == 0 ? Font.BOLD : Font.PLAIN, 13f));
            if (!isSelected) {
                setForeground(column == 0 ? Theme.PRIMARY_DARK : Theme.TEXT);
            }
            return this;
        }
    }

    /** Editable table model backed by an ArrayList of AttendanceRecord objects. */
    private final class RosterTableModel extends AbstractTableModel {
        private final String[] columns = {"Roll No", "Student", "Status", "Remarks (optional)"};
        private List<AttendanceRecord> rows = new ArrayList<>();
        private boolean dirty;

        void setRows(List<AttendanceRecord> newRows) {
            rows = new ArrayList<>(newRows);
            dirty = false;
            fireTableDataChanged();
        }

        void markDirty() {
            dirty = true;
            fireTableRowsUpdated(0, Math.max(0, rows.size() - 1));
        }

        boolean isDirty() {
            return dirty;
        }

        void clearDirty() {
            dirty = false;
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 2 || columnIndex == 3;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            AttendanceRecord r = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> r.getRollNo();
                case 1 -> r.getStudentName();
                case 2 -> r.getStatus();
                default -> r.getRemarks() == null ? "" : r.getRemarks();
            };
        }

        @Override
        public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
            AttendanceRecord r = rows.get(rowIndex);
            if (columnIndex == 2) {
                r.setStatus(aValue == null ? null : aValue.toString().toUpperCase());
            } else if (columnIndex == 3) {
                String text = aValue == null ? "" : aValue.toString().trim();
                if (text.length() > 200) {
                    Notifications.error(null, "Remarks must be 200 characters or fewer.");
                    return;
                }
                r.setRemarks(text.isEmpty() ? null : text);
            }
            dirty = true;
            statusLabel.setForeground(Theme.WARNING_DARK);
            statusLabel.setText("Unsaved changes — click Save attendance");
            fireTableCellUpdated(rowIndex, columnIndex);
        }
    }
}
