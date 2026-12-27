package edu.campusone.ui.student;

import edu.campusone.model.AppSession;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Student;
import edu.campusone.service.DashboardService;
import edu.campusone.service.EnrollmentService;
import edu.campusone.service.ReportService;
import edu.campusone.service.StandardGradeScale;
import edu.campusone.service.StudentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.components.StatCard;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.util.List;
import java.util.Locale;

/** Student module: results, CGPA summary and transcript exports (HTML + CSV). */
public class GradesPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final EnrollmentService enrollmentService = new EnrollmentService();
    private final StudentService studentService = new StudentService();
    private final DashboardService dashboardService = new DashboardService();
    private final ReportService reportService = new ReportService();

    private final StatCard cgpaCard = new StatCard("Cumulative GPA", "0.00", "out of 4.00",
            FontAwesomeSolid.GRADUATION_CAP, Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final StatCard activeCard = new StatCard("Current credits", "0", "this semester",
            FontAwesomeSolid.BOOK_OPEN, Theme.TEAL, Theme.TEAL_SOFT);
    private final StatCard completedCard = new StatCard("Completed credits", "0", "earned so far",
            FontAwesomeSolid.CHECK_CIRCLE, Theme.SUCCESS, Theme.SUCCESS_SOFT);
    private final StatCard gradedCard = new StatCard("Graded courses", "0", "with final marks",
            FontAwesomeSolid.AWARD, Theme.PURPLE, Theme.PURPLE_SOFT);

    private final SimpleTableModel<Enrollment> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Code", 90, Enrollment::getCourseCode),
            new SimpleTableModel.Column<>("Course Title", 260, Enrollment::getCourseTitle),
            new SimpleTableModel.Column<>("Credit Hours", 95, Enrollment::getCreditHours),
            new SimpleTableModel.Column<>("Marks (%)", 85, e -> e.getMarks() == null ? "—" : String.format(Locale.ENGLISH, "%.1f", e.getMarks())),
            new SimpleTableModel.Column<>("Grade", 70, e -> e.getGrade() == null ? "—" : e.getGrade()),
            new SimpleTableModel.Column<>("Grade Points", 95, e -> e.getGrade() == null ? "—"
                    : String.format(Locale.ENGLISH, "%.1f", StandardGradeScale.INSTANCE.gradePointFor(e.getGrade()))),
            new SimpleTableModel.Column<>("Status", 105, Enrollment::getStatus)));
    private final JTable table = new JTable(model);
    private final JLabel countLabel = Ui.label("0 courses", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
    private final JLabel footerNote = Ui.label("", 12.5f, Font.PLAIN, Theme.MUTED);
    private final JButton exportHtml = Ui.primaryButton("Export transcript (HTML)", FontAwesomeSolid.FILE_CODE);
    private final JButton exportCsv = Ui.secondaryButton("Export CSV", FontAwesomeSolid.FILE_CSV);

    private Student student;
    private List<Enrollment> enrollments = List.of();

    public GradesPage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        exportHtml.addActionListener(e -> export(true));
        exportCsv.addActionListener(e -> export(false));

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(cgpaCard);
        cards.add(activeCard);
        cards.add(completedCard);
        cards.add(gradedCard);
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setPreferredSize(new Dimension(800, 122));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 18, 14, 16));
        JPanel titles = Ui.vertical();
        titles.add(Ui.label("Academic record", 15.5f, Font.BOLD, Theme.TEXT));
        titles.add(Ui.label("Current and completed coursework · export an official transcript or CSV file",
                12f, Font.PLAIN, Theme.MUTED));
        toolbar.add(titles, BorderLayout.WEST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0));
        actions.add(exportCsv);
        actions.add(exportHtml);
        toolbar.add(actions, BorderLayout.EAST);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));

        JPanel north = Ui.vertical();
        north.add(cards);
        north.add(Ui.vgap(14));
        north.add(toolbar);
        add(north, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 0, 2, 3, 5);
        table.getColumnModel().getColumn(4).setCellRenderer(new GradeRenderer());
        Ui.badgeColumn(table, 6);

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(footerNote, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student sessionStudent = session.getStudent();
        if (sessionStudent == null) {
            return;
        }
        student = studentService.findById(sessionStudent.getId()).orElse(sessionStudent);
        enrollments = enrollmentService.findByStudentId(student.getId());
        DashboardService.StudentStats stats = dashboardService.studentStats(student.getId());

        cgpaCard.setValue(String.format(Locale.ENGLISH, "%.2f", stats.cgpa()));
        cgpaCard.setCaption(stats.cgpa() >= 3.5 ? "Dean's List standing" : stats.cgpa() >= 2.0 ? "Good standing" : "Needs support");
        activeCard.setValue(String.valueOf(stats.currentCredits()));
        activeCard.setCaption(stats.activeCourses() + " active this semester");
        completedCard.setValue(String.valueOf(stats.completedCredits()));
        completedCard.setCaption("From completed courses");
        gradedCard.setValue(String.valueOf(stats.gradedCourses()));
        gradedCard.setCaption("With final marks");

        model.setRows(enrollments);
        countLabel.setText(enrollments.size() + (enrollments.size() == 1 ? " course" : " courses")
                + "  ·  Marks are out of 100; letter grades follow the standard 4.00 scale");
        footerNote.setText("CGPA = Σ (grade points × credit hours) ÷ Σ credit hours");
    }

    private void export(boolean html) {
        if (student == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(html ? "Save academic transcript" : "Save results as CSV");
        String base = "CampusOne-Transcript-" + student.getRollNo().replaceAll("[^A-Za-z0-9\\-]", "");
        chooser.setSelectedFile(new File(base + (html ? ".html" : ".csv")));
        chooser.setFileFilter(new FileNameExtensionFilter(html ? "HTML document (*.html)" : "CSV spreadsheet (*.csv)",
                html ? "html" : "csv"));
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return;
        }
        File file = chooser.getSelectedFile();
        String extension = html ? ".html" : ".csv";
        if (!file.getName().toLowerCase(Locale.ENGLISH).endsWith(extension)) {
            file = new File(file.getParentFile(), file.getName() + extension);
        }
        try {
            if (html) {
                reportService.exportTranscriptHtml(student, enrollments, file);
                boolean open = Notifications.confirm(this,
                        "Transcript exported successfully.\n\n" + file.getAbsolutePath()
                                + "\n\nThe file is a standalone HTML page with styling and a print button — open it in any "
                                + "browser to preview, print or save as PDF.\n\nOpen it now?",
                        "Transcript exported");
                if (open) {
                    openInBrowser(file);
                }
            } else {
                reportService.exportTranscriptCsv(student, enrollments, file);
                Notifications.success(this, "CSV exported successfully.\n\n" + file.getAbsolutePath()
                        + "\n\nOpen it in Excel, Google Sheets or any spreadsheet app.");
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void openInBrowser(File file) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(file.toURI());
            } else {
                Notifications.info(this, "Automatic opening is not supported on this system. Open the file manually:\n" + file.getAbsolutePath());
            }
        } catch (Exception ex) {
            Notifications.info(this, "Could not open a browser automatically. Open this file manually:\n" + file.getAbsolutePath());
        }
    }

    /** Colours letter grades: green for strong grades, indigo for passing, red for F. */
    private static final class GradeRenderer extends DefaultTableCellRenderer {
        GradeRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value == null ? "—" : value, isSelected, false, row, column);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setFont(Ui.font(Font.BOLD, 13.5f));
            String grade = value == null ? "" : value.toString();
            if (!isSelected) {
                if (grade.startsWith("A") || grade.startsWith("B+")) {
                    setForeground(Theme.SUCCESS_DARK);
                } else if ("F".equals(grade)) {
                    setForeground(Theme.DANGER);
                } else if ("—".equals(grade)) {
                    setForeground(Theme.FAINT);
                } else {
                    setForeground(Theme.PRIMARY_DARK);
                }
            }
            return this;
        }
    }
}
