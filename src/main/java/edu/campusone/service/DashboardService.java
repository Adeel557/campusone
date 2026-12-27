package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.model.AttendanceSummary;
import edu.campusone.model.Student;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only aggregates that power the three role dashboards. */
public class DashboardService {

    public record AdminStats(int totalStudents, int activeStudents, int totalTeachers, int totalCourses,
                             int openCourses, int totalEnrollments, int activeEnrollments) {
    }

    public record TeacherStats(int myCourses, int myStudents, int gradedEntries, int pendingGrades,
                               double attendanceRate) {
    }

    public record StudentStats(double cgpa, int activeCourses, int currentCredits, int completedCredits,
                               int gradedCourses, double attendanceRate, BigDecimal outstanding) {
    }

    public AdminStats adminStats() {
        return Database.queryOne(
                "SELECT "
                        + "(SELECT COUNT(*) FROM students) AS total_students, "
                        + "(SELECT COUNT(*) FROM students WHERE status = 'ACTIVE') AS active_students, "
                        + "(SELECT COUNT(*) FROM teachers) AS total_teachers, "
                        + "(SELECT COUNT(*) FROM courses) AS total_courses, "
                        + "(SELECT COUNT(*) FROM courses WHERE status = 'OPEN') AS open_courses, "
                        + "(SELECT COUNT(*) FROM enrollments) AS total_enrollments, "
                        + "(SELECT COUNT(*) FROM enrollments WHERE status <> 'DROPPED') AS active_enrollments",
                rs -> new AdminStats(
                        rs.getInt("total_students"), rs.getInt("active_students"),
                        rs.getInt("total_teachers"), rs.getInt("total_courses"),
                        rs.getInt("open_courses"), rs.getInt("total_enrollments"),
                        rs.getInt("active_enrollments")))
                .orElse(new AdminStats(0, 0, 0, 0, 0, 0, 0));
    }

    /** Student head-count by department code, largest first. */
    public Map<String, Integer> studentsByDepartment() {
        Map<String, Integer> data = new LinkedHashMap<>();
        Database.query(
                "SELECT COALESCE(d.code, 'OTHER') AS dept_code, COUNT(*) AS total "
                        + "FROM students s LEFT JOIN departments d ON d.id = s.department_id "
                        + "GROUP BY d.code ORDER BY total DESC, dept_code",
                rs -> {
                    data.put(rs.getString("dept_code"), rs.getInt("total"));
                    return null;
                });
        return data;
    }

    public TeacherStats teacherStats(int teacherId) {
        TeacherStats base = Database.queryOne(
                "SELECT "
                        + "(SELECT COUNT(*) FROM courses WHERE teacher_id = ?) AS my_courses, "
                        + "(SELECT COUNT(DISTINCT e.student_id) FROM enrollments e "
                        + " JOIN courses c ON c.id = e.course_id "
                        + " WHERE c.teacher_id = ? AND e.status <> 'DROPPED') AS my_students, "
                        + "(SELECT COUNT(*) FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + " WHERE c.teacher_id = ? AND e.status <> 'DROPPED' AND e.marks IS NOT NULL) AS graded, "
                        + "(SELECT COUNT(*) FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + " WHERE c.teacher_id = ? AND e.status <> 'DROPPED' AND e.marks IS NULL) AS pending",
                rs -> new TeacherStats(rs.getInt("my_courses"), rs.getInt("my_students"),
                        rs.getInt("graded"), rs.getInt("pending"), 0.0),
                teacherId, teacherId, teacherId, teacherId).orElse(new TeacherStats(0, 0, 0, 0, 0.0));
        double rate = new AttendanceService().getTeacherAttendanceRate(teacherId);
        return new TeacherStats(base.myCourses(), base.myStudents(), base.gradedEntries(), base.pendingGrades(), rate);
    }

    /** Count of each letter grade awarded in a teacher's courses, highest grade first. */
    public Map<String, Integer> gradeDistributionForTeacher(int teacherId) {
        List<Map.Entry<String, Integer>> counts = Database.query(
                "SELECT e.grade, COUNT(*) AS total FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + "WHERE c.teacher_id = ? AND e.status <> 'DROPPED' AND e.grade IS NOT NULL GROUP BY e.grade",
                rs -> Map.entry(rs.getString("grade"), rs.getInt("total")),
                teacherId);
        Map<String, Integer> raw = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : counts) {
            raw.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
        Map<String, Integer> ordered = new LinkedHashMap<>();
        for (String grade : StandardGradeScale.INSTANCE.gradesInOrder()) {
            if (raw.containsKey(grade)) {
                ordered.put(grade, raw.get(grade));
            }
        }
        return ordered;
    }

    public StudentStats studentStats(int studentId) {
        Student student = new StudentService().findById(studentId).orElse(null);
        double cgpa = student == null ? 0.0 : student.getCgpa();
        int[] counts = Database.queryOne(
                "SELECT COUNT(*) FILTER (WHERE e.status = 'ENROLLED') AS active_courses, "
                        + "COALESCE(SUM(c.credit_hours) FILTER (WHERE e.status = 'ENROLLED'), 0) AS current_credits, "
                        + "COALESCE(SUM(c.credit_hours) FILTER (WHERE e.status = 'COMPLETED'), 0) AS completed_credits, "
                        + "COUNT(*) FILTER (WHERE e.grade IS NOT NULL) AS graded_courses "
                        + "FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + "WHERE e.student_id = ? AND e.status <> 'DROPPED'",
                rs -> new int[]{rs.getInt("active_courses"), rs.getInt("current_credits"),
                        rs.getInt("completed_credits"), rs.getInt("graded_courses")},
                studentId).orElse(new int[]{0, 0, 0, 0});

        List<AttendanceSummary> summaries = new AttendanceService().getStudentSummaries(studentId);
        int totalSessions = 0;
        int attended = 0;
        for (AttendanceSummary summary : summaries) {
            totalSessions += summary.getTotalSessions();
            attended += summary.getAttendedSessions();
        }
        double attendanceRate = totalSessions == 0 ? 0.0 : (attended * 100.0) / totalSessions;
        BigDecimal outstanding = new FeeService().outstandingForStudent(studentId);
        return new StudentStats(cgpa, counts[0], counts[1], counts[2], counts[3], attendanceRate, outstanding);
    }

    /** Builds chart-ready data: course code → attendance percentage. */
    public Map<String, Double> attendanceByCourse(int studentId) {
        Map<String, Double> data = new LinkedHashMap<>();
        List<AttendanceSummary> summaries = new ArrayList<>(new AttendanceService().getStudentSummaries(studentId));
        for (AttendanceSummary summary : summaries) {
            if (summary.getTotalSessions() > 0) {
                data.put(summary.getCourseCode(), summary.getPercentage());
            }
        }
        return data;
    }
}
