package edu.campusone.ui.student;

import edu.campusone.model.AppSession;
import edu.campusone.model.AttendanceRecord;
import edu.campusone.model.AttendanceSummary;
import edu.campusone.service.AttendanceService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/** Student module: per-course attendance summary plus a clickable session history. */
public class StudentAttendancePage extends JPanel implements Refreshable {

    private final AppSession session;
    private final AttendanceService service = new AttendanceService();

    private final SimpleTableModel<AttendanceSummary> summaryModel = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Code", 80, AttendanceSummary::getCourseCode),
            new SimpleTableModel.Column<>("Course Title", 215, AttendanceSummary::getCourseTitle),
            new SimpleTableModel.Column<>("Sessions", 75, AttendanceSummary::getTotalSessions),
            new SimpleTableModel.Column<>("Present", 65, AttendanceSummary::getPresent),
            new SimpleTableModel.Column<>("Late", 55, AttendanceSummary::getLate),
            new SimpleTableModel.Column<>("Absent", 65, AttendanceSummary::getAbsent),
            new SimpleTableModel.Column<>("Excused", 70, AttendanceSummary::getExcused),
            new SimpleTableModel.Column<>("Attendance", 90, s -> String.format(Locale.ENGLISH, "%.1f%%", s.getPercentage())),
            new SimpleTableModel.Column<>("Standing", 95, AttendanceSummary::getStanding)));
    private final JTable summaryTable = new JTable(summaryModel);

    private final SimpleTableModel<AttendanceRecord> sessionModel = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Date", 130, r -> Ui.formatDate(r.getDate())),
            new SimpleTableModel.Column<>("Day", 100, r -> r.getDate().getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH)),
            new SimpleTableModel.Column<>("Status", 100, AttendanceRecord::getStatus),
            new SimpleTableModel.Column<>("Remarks", 340, r -> r.getRemarks() == null ? "—" : r.getRemarks())));
    private final JTable sessionTable = new JTable(sessionModel);

    private final JPanel overallPillHolder = Ui.transparentPanel(new BorderLayout());
    private final JLabel detailTitle = Ui.label("Session history", 15.5f, Font.BOLD, Theme.TEXT);
    private final JLabel detailSubtitle = Ui.label("Select a course above to see every recorded session.", 12f, Font.PLAIN, Theme.MUTED);
    private final JLabel summaryCount = Ui.label("0 courses", 12f, Font.BOLD, Theme.TEXT_SECONDARY);
    private final RoundedPanel summaryCard = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
    private final RoundedPanel detailCard = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);

    private int studentId;

    public StudentAttendancePage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout());

        // ---------------- summary card ----------------
        summaryCard.setBorder(new EmptyBorder(16, 18, 10, 18));
        JPanel summaryHeader = Ui.transparentPanel(new BorderLayout());
        JPanel summaryTitles = Ui.vertical();
        summaryTitles.add(Ui.label("Course attendance summary", 15.5f, Font.BOLD, Theme.TEXT));
        summaryTitles.add(Ui.label("Present + late sessions count towards your attendance percentage", 12f, Font.PLAIN, Theme.MUTED));
        summaryHeader.add(summaryTitles, BorderLayout.WEST);
        JPanel right = Ui.transparentPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        right.add(overallPillHolder);
        right.add(summaryCount);
        summaryHeader.add(right, BorderLayout.EAST);
        summaryHeader.setBorder(new EmptyBorder(0, 0, 8, 0));
        summaryCard.add(summaryHeader, BorderLayout.NORTH);

        Ui.configureTable(summaryTable, summaryModel);
        summaryTable.setRowHeight(42);
        Ui.centerColumns(summaryTable, 0, 2, 3, 4, 5, 6, 7);
        Ui.badgeColumn(summaryTable, 8);
        summaryTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedSessions();
            }
        });
        summaryCard.add(Ui.tableScroll(summaryTable), BorderLayout.CENTER);

        // ---------------- detail card ----------------
        detailCard.setBorder(new EmptyBorder(16, 18, 10, 18));
        JPanel detailHeader = Ui.transparentPanel(new BorderLayout());
        JPanel detailTitles = Ui.vertical();
        detailTitles.add(detailTitle);
        detailTitles.add(javax.swing.Box.createVerticalStrut(2));
        detailTitles.add(detailSubtitle);
        detailHeader.add(detailTitles, BorderLayout.WEST);
        detailHeader.setBorder(new EmptyBorder(0, 0, 8, 0));
        detailCard.add(detailHeader, BorderLayout.NORTH);

        Ui.configureTable(sessionTable, sessionModel);
        sessionTable.setRowHeight(42);
        Ui.centerColumns(sessionTable, 0, 1);
        Ui.badgeColumn(sessionTable, 2);
        detailCard.add(Ui.tableScroll(sessionTable), BorderLayout.CENTER);

        // Both cards live in a vertical page so the summary never squeezes the session history.
        JPanel body = Ui.vertical();
        body.setBorder(new EmptyBorder(0, 0, 12, 0));
        summaryCard.setAlignmentX(LEFT_ALIGNMENT);
        detailCard.setAlignmentX(LEFT_ALIGNMENT);
        detailCard.setPreferredSize(new Dimension(800, 318));
        detailCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 318));
        body.add(summaryCard);
        body.add(javax.swing.Box.createVerticalStrut(14));
        body.add(detailCard);
        body.add(javax.swing.Box.createVerticalGlue());
        javax.swing.JScrollPane scroll = Ui.pageScroll(body);
        add(scroll, BorderLayout.CENTER);
        sizeSummaryCard(0);
    }

    /** Grows the summary card so every course row is visible without an inner scrollbar. */
    private void sizeSummaryCard(int rows) {
        int height = 128 + Math.max(1, Math.min(rows, 8)) * 42;
        summaryCard.setPreferredSize(new Dimension(800, height));
        summaryCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    @Override
    public void refreshData() {
        if (session.getStudent() == null) {
            return;
        }
        studentId = session.getStudent().getId();
        try {
            List<AttendanceSummary> summaries = service.getStudentSummaries(studentId);
            summaryModel.setRows(summaries);
            sizeSummaryCard(summaries.size());
            summaryCount.setText(summaries.size() + (summaries.size() == 1 ? " course" : " courses"));
            int sessions = 0;
            int attended = 0;
            for (AttendanceSummary s : summaries) {
                sessions += s.getTotalSessions();
                attended += s.getAttendedSessions();
            }
            double overall = sessions == 0 ? 0.0 : attended * 100.0 / sessions;
            String tone = sessions == 0 ? "neutral" : overall >= 85 ? "success" : overall >= 75 ? "warning" : "danger";
            overallPillHolder.removeAll();
            JLabel pill = Ui.pill(String.format(Locale.ENGLISH, "Overall %.1f%%", overall), tone);
            overallPillHolder.add(pill, BorderLayout.CENTER);
            overallPillHolder.revalidate();
            overallPillHolder.repaint();
            revalidate();

            if (summaries.isEmpty()) {
                sessionModel.setRows(List.of());
                detailTitle.setText("Session history");
                detailSubtitle.setText("No courses registered yet.");
            } else {
                summaryTable.setRowSelectionInterval(0, 0);
                loadSelectedSessions();
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void loadSelectedSessions() {
        int row = summaryTable.getSelectedRow();
        if (row < 0 || row >= summaryModel.getRowCount()) {
            return;
        }
        AttendanceSummary summary = summaryModel.getRowAt(row);
        try {
            List<AttendanceRecord> sessions = service.getStudentSessions(studentId, summary.getCourseId());
            sessionModel.setRows(sessions);
            detailTitle.setText("Session history — " + summary.getCourseCode() + " " + summary.getCourseTitle());
            detailSubtitle.setText(sessions.size() + (sessions.size() == 1 ? " session recorded" : " sessions recorded")
                    + "  ·  " + summary.getPresent() + " present, " + summary.getLate() + " late, "
                    + summary.getAbsent() + " absent, " + summary.getExcused() + " excused"
                    + "  ·  " + summary.getStandingLabel() + " standing");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
