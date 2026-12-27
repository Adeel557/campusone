package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Enrollment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Manages course registrations, marks and CGPA calculation. This class is the
 * busiest manager: admin enrolment screens, the faculty gradebook and the
 * student transcript all read from it.
 */
public class EnrollmentService implements Manageable<Enrollment> {

    private static final GradeScale SCALE = StandardGradeScale.INSTANCE;
    private static final List<String> STATUSES = List.of("ENROLLED", "COMPLETED", "DROPPED");

    private static final String BASE_SELECT =
            "SELECT e.id, e.student_id, s.roll_no, TRIM(s.first_name || ' ' || s.last_name) AS student_name, "
                    + "s.program, s.semester, e.course_id, c.code AS course_code, c.title AS course_title, "
                    + "c.credit_hours, COALESCE(TRIM(t.first_name || ' ' || t.last_name), 'Unassigned') AS teacher_name, "
                    + "e.enrolled_at, e.marks, e.grade, e.status "
                    + "FROM enrollments e "
                    + "JOIN students s ON s.id = e.student_id "
                    + "JOIN courses c ON c.id = e.course_id "
                    + "LEFT JOIN teachers t ON t.id = c.teacher_id ";

    public static Enrollment mapEnrollment(ResultSet rs) throws SQLException {
        Enrollment e = new Enrollment();
        e.setId(rs.getInt("id"));
        e.setStudentId(rs.getInt("student_id"));
        e.setRollNo(rs.getString("roll_no"));
        e.setStudentName(rs.getString("student_name"));
        e.setProgram(rs.getString("program"));
        e.setSemester(rs.getInt("semester"));
        e.setCourseId(rs.getInt("course_id"));
        e.setCourseCode(rs.getString("course_code"));
        e.setCourseTitle(rs.getString("course_title"));
        e.setCreditHours(rs.getInt("credit_hours"));
        e.setTeacherName(rs.getString("teacher_name"));
        e.setEnrolledAt(rs.getObject("enrolled_at", java.time.LocalDate.class));
        BigDecimal marks = rs.getBigDecimal("marks");
        e.setMarks(marks == null ? null : marks.doubleValue());
        e.setGrade(rs.getString("grade"));
        e.setStatus(rs.getString("status"));
        return e;
    }

    @Override
    public List<Enrollment> findAll() {
        return search(null, null, null);
    }

    @Override
    public Optional<Enrollment> findById(int id) {
        return Database.queryOne(BASE_SELECT + "WHERE e.id = ?", EnrollmentService::mapEnrollment, id);
    }

    @Override
    public List<Enrollment> search(String keyword) {
        return search(keyword, null, null);
    }

    /** Flexible admin search: keyword, course filter and status filter are all optional. */
    public List<Enrollment> search(String keyword, Integer courseId, String status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(s.roll_no) LIKE ? OR LOWER(s.first_name || ' ' || s.last_name) LIKE ? "
                    + "OR LOWER(c.code) LIKE ? OR LOWER(c.title) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            for (int i = 0; i < 4; i++) {
                params.add(like);
            }
        }
        if (courseId != null) {
            sql.append("AND e.course_id = ? ");
            params.add(courseId);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND e.status = ? ");
            params.add(status.toUpperCase());
        }
        sql.append("ORDER BY CASE e.status WHEN 'ENROLLED' THEN 0 WHEN 'COMPLETED' THEN 1 ELSE 2 END, "
                + "s.roll_no, c.code");
        return Database.query(sql.toString(), EnrollmentService::mapEnrollment, params.toArray());
    }

    /** All non-dropped enrollments for one student, current courses first. */
    public List<Enrollment> findByStudentId(int studentId) {
        return Database.query(
                BASE_SELECT + "WHERE e.student_id = ? AND e.status <> 'DROPPED' "
                        + "ORDER BY CASE e.status WHEN 'ENROLLED' THEN 0 ELSE 1 END, c.code",
                EnrollmentService::mapEnrollment, studentId);
    }

    public List<Enrollment> findByCourse(int courseId) {
        return Database.query(
                BASE_SELECT + "WHERE e.course_id = ? AND e.status <> 'DROPPED' ORDER BY s.roll_no",
                EnrollmentService::mapEnrollment, courseId);
    }

    /** Enrolls a student, or reactivates a previously dropped enrollment. */
    public void enroll(int studentId, int courseId) {
        Database.inTransaction(tx -> {
            List<String> student = tx.query("SELECT status FROM students WHERE id = ?",
                    rs -> rs.getString(1), studentId);
            if (student.isEmpty()) {
                throw new AppException("The selected student no longer exists.");
            }
            if (!"ACTIVE".equals(student.get(0))) {
                throw new AppException("Only active students can be enrolled in courses.");
            }

            List<Object[]> course = tx.query(
                    "SELECT c.status, c.capacity, "
                            + "(SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status <> 'DROPPED') "
                            + "FROM courses c WHERE c.id = ?",
                    rs -> new Object[]{rs.getString(1), rs.getInt(2), rs.getInt(3)}, courseId);
            if (course.isEmpty()) {
                throw new AppException("The selected course no longer exists.");
            }
            String courseStatus = (String) course.get(0)[0];
            int capacity = (Integer) course.get(0)[1];
            int enrolled = (Integer) course.get(0)[2];
            if (!"OPEN".equals(courseStatus)) {
                throw new AppException("Enrollment is closed for this course.");
            }

            List<Object[]> existing = tx.query(
                    "SELECT id, status FROM enrollments WHERE student_id = ? AND course_id = ?",
                    rs -> new Object[]{rs.getInt(1), rs.getString(2)}, studentId, courseId);
            if (!existing.isEmpty()) {
                int enrollmentId = (Integer) existing.get(0)[0];
                String existingStatus = (String) existing.get(0)[1];
                if (!"DROPPED".equals(existingStatus)) {
                    throw new AppException("This student is already enrolled in the selected course.");
                }
                if (enrolled >= capacity) {
                    throw new AppException("This course is full (" + capacity + " of " + capacity + " seats taken).");
                }
                tx.update("DELETE FROM attendance WHERE enrollment_id = ?", enrollmentId);
                tx.update("UPDATE enrollments SET status = 'ENROLLED', marks = NULL, grade = NULL, "
                        + "enrolled_at = CURRENT_DATE WHERE id = ?", enrollmentId);
                recalcInTx(tx, studentId);
                return null;
            }

            if (enrolled >= capacity) {
                throw new AppException("This course is full (" + capacity + " of " + capacity + " seats taken).");
            }
            tx.insert("INSERT INTO enrollments (student_id, course_id, status) VALUES (?, ?, 'ENROLLED') RETURNING id",
                    studentId, courseId);
            return null;
        });
    }

    /** Drops an enrollment while keeping the audit row; it can be reactivated later. */
    public void drop(int enrollmentId) {
        Database.inTransaction(tx -> {
            List<Object[]> rows = tx.query("SELECT student_id, status FROM enrollments WHERE id = ?",
                    rs -> new Object[]{rs.getInt(1), rs.getString(2)}, enrollmentId);
            if (rows.isEmpty()) {
                throw new AppException("The selected enrollment no longer exists.");
            }
            int studentId = (Integer) rows.get(0)[0];
            if ("DROPPED".equals(rows.get(0)[1])) {
                throw new AppException("This enrollment has already been dropped.");
            }
            tx.update("DELETE FROM attendance WHERE enrollment_id = ?", enrollmentId);
            tx.update("UPDATE enrollments SET status = 'DROPPED', marks = NULL, grade = NULL WHERE id = ?",
                    enrollmentId);
            recalcInTx(tx, studentId);
            return null;
        });
    }

    /** Permanently removes an enrollment (and its attendance) from the database. */
    @Override
    public boolean delete(int enrollmentId) {
        return Database.inTransaction(tx -> {
            List<Integer> students = tx.query("SELECT student_id FROM enrollments WHERE id = ?",
                    rs -> rs.getInt(1), enrollmentId);
            if (students.isEmpty()) {
                return false;
            }
            tx.update("DELETE FROM attendance WHERE enrollment_id = ?", enrollmentId);
            tx.update("DELETE FROM enrollments WHERE id = ?", enrollmentId);
            recalcInTx(tx, students.get(0));
            return true;
        });
    }

    /**
     * Saves an enrollment through the generic {@link Manageable} contract:
     * new rows are enrolled by student/course id, existing rows accept an
     * optional marks update and a lifecycle status change.
     */
    @Override
    public Enrollment save(Enrollment enrollment) {
        if (enrollment == null) {
            throw new AppException("Enrollment details are missing.");
        }
        if (enrollment.getId() <= 0) {
            if (enrollment.getStudentId() <= 0 || enrollment.getCourseId() <= 0) {
                throw new AppException("Please select both a student and a course.");
            }
            enroll(enrollment.getStudentId(), enrollment.getCourseId());
            return Database.queryOne(
                    BASE_SELECT + "WHERE e.student_id = ? AND e.course_id = ? AND e.status <> 'DROPPED'",
                    EnrollmentService::mapEnrollment, enrollment.getStudentId(), enrollment.getCourseId())
                    .orElseThrow(() -> new AppException("Enrollment could not be loaded after saving."));
        }

        Enrollment existing = findById(enrollment.getId())
                .orElseThrow(() -> new AppException("Enrollment not found."));
        String targetStatus = enrollment.getStatus() == null ? existing.getStatus()
                : enrollment.getStatus().trim().toUpperCase();
        if (!STATUSES.contains(targetStatus)) {
            throw new AppException("Status must be Enrolled, Completed or Dropped.");
        }
        if ("DROPPED".equals(targetStatus) && !"DROPPED".equals(existing.getStatus())) {
            drop(existing.getId());
            return findById(existing.getId()).orElse(existing);
        }
        if ("DROPPED".equals(existing.getStatus()) && !"DROPPED".equals(targetStatus)) {
            throw new AppException("A dropped enrollment can only be reactivated by enrolling the student again.");
        }
        if (enrollment.getMarks() != null) {
            saveMarks(existing.getId(), enrollment.getMarks());
        } else if (existing.getMarks() != null) {
            Database.inTransaction(tx -> {
                tx.update("UPDATE enrollments SET marks = NULL, grade = NULL WHERE id = ?", existing.getId());
                recalcInTx(tx, existing.getStudentId());
                return null;
            });
        }
        Database.update("UPDATE enrollments SET status = ? WHERE id = ?", targetStatus, existing.getId());
        return findById(existing.getId()).orElse(existing);
    }

    /**
     * Records marks for an enrollment, converts them to a letter grade through
     * the GradeScale interface and refreshes the student's CGPA.
     *
     * @return the calculated letter grade
     */
    public String saveMarks(int enrollmentId, double marks) {
        if (marks < 0 || marks > 100) {
            throw new AppException("Marks must be between 0 and 100.");
        }
        return Database.inTransaction(tx -> {
            List<Object[]> rows = tx.query("SELECT student_id, status FROM enrollments WHERE id = ?",
                    rs -> new Object[]{rs.getInt(1), rs.getString(2)}, enrollmentId);
            if (rows.isEmpty()) {
                throw new AppException("The selected enrollment no longer exists.");
            }
            if ("DROPPED".equals(rows.get(0)[1])) {
                throw new AppException("Marks cannot be recorded for a dropped enrollment.");
            }
            int studentId = (Integer) rows.get(0)[0];
            String grade = SCALE.gradeFor(marks);
            BigDecimal rounded = BigDecimal.valueOf(marks).setScale(2, RoundingMode.HALF_UP);
            tx.update("UPDATE enrollments SET marks = ?, grade = ? WHERE id = ?", rounded, grade, enrollmentId);
            recalcInTx(tx, studentId);
            return grade;
        });
    }

    /** Recomputes and stores a student's CGPA from all graded, non-dropped courses. */
    public void recalculateCgpa(int studentId) {
        Database.inTransaction(tx -> {
            recalcInTx(tx, studentId);
            return null;
        });
    }

    private void recalcInTx(Database.Tx tx, int studentId) {
        List<Object[]> rows = tx.query(
                "SELECT e.grade, c.credit_hours FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + "WHERE e.student_id = ? AND e.status <> 'DROPPED' AND e.grade IS NOT NULL",
                rs -> new Object[]{rs.getString(1), rs.getInt(2)}, studentId);
        double totalPoints = 0.0;
        int totalCredits = 0;
        for (Object[] row : rows) {
            double point = SCALE.gradePointFor((String) row[0]);
            int credits = (Integer) row[1];
            totalPoints += point * credits;
            totalCredits += credits;
        }
        double cgpa = totalCredits == 0 ? 0.0 : totalPoints / totalCredits;
        BigDecimal rounded = BigDecimal.valueOf(cgpa).setScale(2, RoundingMode.HALF_UP);
        BigDecimal max = new BigDecimal("4.00");
        if (rounded.compareTo(max) > 0) {
            rounded = max;
        }
        tx.update("UPDATE students SET cgpa = ? WHERE id = ?", rounded, studentId);
    }

    public static List<String> statuses() {
        return STATUSES;
    }
}
