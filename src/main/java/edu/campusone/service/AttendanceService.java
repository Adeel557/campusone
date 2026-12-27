package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.AttendanceRecord;
import edu.campusone.model.AttendanceSummary;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/** Records daily attendance and calculates per-course attendance percentages. */
public class AttendanceService {

    private static final Set<String> STATUSES = Set.of("PRESENT", "ABSENT", "LATE", "EXCUSED");

    /**
     * Returns every actively enrolled student for a course together with their
     * attendance status for the chosen date (status is null if not marked yet).
     */
    public List<AttendanceRecord> getRoster(int courseId, LocalDate date) {
        return Database.query(
                "SELECT e.id AS enrollment_id, e.student_id, s.roll_no, "
                        + "TRIM(s.first_name || ' ' || s.last_name) AS student_name, e.course_id, "
                        + "c.code AS course_code, a.id AS attendance_id, a.date, a.status, a.remarks "
                        + "FROM enrollments e "
                        + "JOIN students s ON s.id = e.student_id "
                        + "JOIN courses c ON c.id = e.course_id "
                        + "LEFT JOIN attendance a ON a.enrollment_id = e.id AND a.date = ? "
                        + "WHERE e.course_id = ? AND e.status <> 'DROPPED' ORDER BY s.roll_no",
                rs -> {
                    AttendanceRecord r = new AttendanceRecord();
                    int attendanceId = rs.getInt("attendance_id");
                    r.setId(rs.wasNull() ? 0 : attendanceId);
                    r.setEnrollmentId(rs.getInt("enrollment_id"));
                    r.setStudentId(rs.getInt("student_id"));
                    r.setRollNo(rs.getString("roll_no"));
                    r.setStudentName(rs.getString("student_name"));
                    r.setCourseId(rs.getInt("course_id"));
                    r.setCourseCode(rs.getString("course_code"));
                    LocalDate stored = rs.getObject("date", LocalDate.class);
                    r.setDate(stored == null ? date : stored);
                    r.setStatus(rs.getString("status"));
                    r.setRemarks(rs.getString("remarks"));
                    return r;
                },
                date, courseId);
    }

    /** Inserts or updates attendance rows for one course session in a transaction. */
    public void saveAttendance(int courseId, LocalDate date, List<AttendanceRecord> records, int recordedBy) {
        if (date == null) {
            throw new AppException("Please choose an attendance date.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new AppException("Attendance cannot be recorded for a future date.");
        }
        if (records == null || records.isEmpty()) {
            throw new AppException("There are no enrolled students to mark for this course.");
        }
        for (AttendanceRecord r : records) {
            if (r.getStatus() == null || !STATUSES.contains(r.getStatus())) {
                throw new AppException("Please choose a valid attendance status for every student.");
            }
            if (r.getRemarks() != null && r.getRemarks().length() > 200) {
                throw new AppException("Remarks must be 200 characters or fewer.");
            }
        }
        Database.inTransaction(tx -> {
            for (AttendanceRecord r : records) {
                tx.update(
                        "INSERT INTO attendance (enrollment_id, date, status, remarks, recorded_by) "
                                + "VALUES (?, ?, ?, ?, ?) "
                                + "ON CONFLICT (enrollment_id, date) DO UPDATE SET "
                                + "status = EXCLUDED.status, remarks = EXCLUDED.remarks, "
                                + "recorded_by = EXCLUDED.recorded_by, updated_at = NOW()",
                        r.getEnrollmentId(), date, r.getStatus(), emptyToNull(r.getRemarks()), recordedBy);
            }
            return null;
        });
    }

    /** One summary row per non-dropped course in which the student is enrolled. */
    public List<AttendanceSummary> getStudentSummaries(int studentId) {
        return Database.query(
                "SELECT c.id, c.code, c.title, c.credit_hours, "
                        + "COUNT(a.id) AS total_sessions, "
                        + "COUNT(*) FILTER (WHERE a.status = 'PRESENT') AS present_count, "
                        + "COUNT(*) FILTER (WHERE a.status = 'ABSENT') AS absent_count, "
                        + "COUNT(*) FILTER (WHERE a.status = 'LATE') AS late_count, "
                        + "COUNT(*) FILTER (WHERE a.status = 'EXCUSED') AS excused_count "
                        + "FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + "LEFT JOIN attendance a ON a.enrollment_id = e.id "
                        + "WHERE e.student_id = ? AND e.status <> 'DROPPED' "
                        + "GROUP BY c.id, c.code, c.title, c.credit_hours, e.status "
                        + "ORDER BY CASE e.status WHEN 'ENROLLED' THEN 0 ELSE 1 END, c.code",
                rs -> {
                    AttendanceSummary s = new AttendanceSummary();
                    s.setCourseId(rs.getInt("id"));
                    s.setCourseCode(rs.getString("code"));
                    s.setCourseTitle(rs.getString("title"));
                    s.setCreditHours(rs.getInt("credit_hours"));
                    s.setTotalSessions(rs.getInt("total_sessions"));
                    s.setPresent(rs.getInt("present_count"));
                    s.setAbsent(rs.getInt("absent_count"));
                    s.setLate(rs.getInt("late_count"));
                    s.setExcused(rs.getInt("excused_count"));
                    return s;
                },
                studentId);
    }

    /** Session-by-session attendance history for one student and course. */
    public List<AttendanceRecord> getStudentSessions(int studentId, int courseId) {
        return Database.query(
                "SELECT a.date, a.status, a.remarks, e.id AS enrollment_id, e.student_id, e.course_id, "
                        + "c.code AS course_code, s.roll_no, TRIM(s.first_name || ' ' || s.last_name) AS student_name "
                        + "FROM attendance a JOIN enrollments e ON e.id = a.enrollment_id "
                        + "JOIN courses c ON c.id = e.course_id JOIN students s ON s.id = e.student_id "
                        + "WHERE e.student_id = ? AND e.course_id = ? ORDER BY a.date DESC",
                rs -> {
                    AttendanceRecord r = new AttendanceRecord();
                    r.setId(rs.getInt("enrollment_id"));
                    r.setEnrollmentId(rs.getInt("enrollment_id"));
                    r.setStudentId(rs.getInt("student_id"));
                    r.setStudentName(rs.getString("student_name"));
                    r.setRollNo(rs.getString("roll_no"));
                    r.setCourseId(rs.getInt("course_id"));
                    r.setCourseCode(rs.getString("course_code"));
                    r.setDate(rs.getObject("date", LocalDate.class));
                    r.setStatus(rs.getString("status"));
                    r.setRemarks(rs.getString("remarks"));
                    return r;
                },
                studentId, courseId);
    }

    /** Attendance rate (present + late) across every course taught by a faculty member. */
    public double getTeacherAttendanceRate(int teacherId) {
        return Database.queryOne(
                "SELECT COALESCE(ROUND(100.0 * COUNT(*) FILTER (WHERE a.status IN ('PRESENT', 'LATE')) "
                        + "/ NULLIF(COUNT(*), 0), 1), 0) "
                        + "FROM attendance a JOIN enrollments e ON e.id = a.enrollment_id "
                        + "JOIN courses c ON c.id = e.course_id WHERE c.teacher_id = ?",
                rs -> rs.getDouble(1), teacherId).orElse(0.0);
    }

    private static String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
