package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Course;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Manager class for the course catalogue, schedules and faculty allocation. */
public class CourseService implements Manageable<Course> {

    private static final List<String> STATUSES = List.of("OPEN", "CLOSED", "ARCHIVED");
    private static final List<String> DAYS = List.of(
            "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday");

    private static final String BASE_SELECT =
            "SELECT c.id, c.code, c.title, c.description, c.department_id, d.name AS department_name, "
                    + "d.code AS department_code, c.credit_hours, c.capacity, c.teacher_id, "
                    + "TRIM(t.first_name || ' ' || t.last_name) AS teacher_name, c.schedule_day, c.start_time, "
                    + "c.end_time, c.room, c.status, "
                    + "(SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status <> 'DROPPED') "
                    + "AS enrolled_count "
                    + "FROM courses c LEFT JOIN departments d ON d.id = c.department_id "
                    + "LEFT JOIN teachers t ON t.id = c.teacher_id ";

    public static Course mapCourse(ResultSet rs) throws SQLException {
        Course c = new Course();
        c.setId(rs.getInt("id"));
        c.setCode(rs.getString("code"));
        c.setTitle(rs.getString("title"));
        c.setDescription(rs.getString("description"));
        int deptId = rs.getInt("department_id");
        c.setDepartmentId(rs.wasNull() ? null : deptId);
        c.setDepartmentName(rs.getString("department_name"));
        c.setDepartmentCode(rs.getString("department_code"));
        c.setCreditHours(rs.getInt("credit_hours"));
        c.setCapacity(rs.getInt("capacity"));
        int teacherId = rs.getInt("teacher_id");
        c.setTeacherId(rs.wasNull() ? null : teacherId);
        c.setTeacherName(rs.getString("teacher_name"));
        c.setScheduleDay(rs.getString("schedule_day"));
        c.setStartTime(rs.getObject("start_time", LocalTime.class));
        c.setEndTime(rs.getObject("end_time", LocalTime.class));
        c.setRoom(rs.getString("room"));
        c.setStatus(rs.getString("status"));
        c.setEnrolledCount(rs.getInt("enrolled_count"));
        return c;
    }

    @Override
    public List<Course> findAll() {
        return Database.query(BASE_SELECT + "ORDER BY c.code", CourseService::mapCourse);
    }

    @Override
    public Optional<Course> findById(int id) {
        return Database.queryOne(BASE_SELECT + "WHERE c.id = ?", CourseService::mapCourse, id);
    }

    public List<Course> findByTeacherId(int teacherId) {
        return Database.query(BASE_SELECT + "WHERE c.teacher_id = ? ORDER BY c.code",
                CourseService::mapCourse, teacherId);
    }

    @Override
    public List<Course> search(String keyword) {
        return search(keyword, null);
    }

    public List<Course> search(String keyword, Integer departmentId) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(c.code) LIKE ? OR LOWER(c.title) LIKE ? "
                    + "OR LOWER(COALESCE(t.first_name || ' ' || t.last_name, '')) LIKE ? "
                    + "OR LOWER(COALESCE(d.code, '')) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            for (int i = 0; i < 4; i++) {
                params.add(like);
            }
        }
        if (departmentId != null) {
            sql.append("AND c.department_id = ? ");
            params.add(departmentId);
        }
        sql.append("ORDER BY c.code");
        return Database.query(sql.toString(), CourseService::mapCourse, params.toArray());
    }

    @Override
    public Course save(Course c) {
        normalizeAndValidate(c);
        ensureUniqueCode(c);
        if (c.getId() <= 0) {
            int id = Database.insert(
                    "INSERT INTO courses (code, title, description, department_id, credit_hours, capacity, "
                            + "teacher_id, schedule_day, start_time, end_time, room, status) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                    c.getCode(), c.getTitle(), emptyToNull(c.getDescription()), c.getDepartmentId(),
                    c.getCreditHours(), c.getCapacity(), c.getTeacherId(), c.getScheduleDay(),
                    c.getStartTime(), c.getEndTime(), emptyToNull(c.getRoom()), c.getStatus());
            c.setId(id);
            return c;
        }
        Database.update(
                "UPDATE courses SET code = ?, title = ?, description = ?, department_id = ?, credit_hours = ?, "
                        + "capacity = ?, teacher_id = ?, schedule_day = ?, start_time = ?, end_time = ?, room = ?, "
                        + "status = ? WHERE id = ?",
                c.getCode(), c.getTitle(), emptyToNull(c.getDescription()), c.getDepartmentId(),
                c.getCreditHours(), c.getCapacity(), c.getTeacherId(), c.getScheduleDay(),
                c.getStartTime(), c.getEndTime(), emptyToNull(c.getRoom()), c.getStatus(), c.getId());
        return c;
    }

    @Override
    public boolean delete(int id) {
        List<Integer> affectedStudents = Database.query(
                "SELECT DISTINCT student_id FROM enrollments WHERE course_id = ?", rs -> rs.getInt(1), id);
        if (Database.update("DELETE FROM courses WHERE id = ?", id) == 0) {
            return false;
        }
        // Removing a course also removes its enrollments, so cached CGPAs are refreshed.
        EnrollmentService enrollmentService = new EnrollmentService();
        for (Integer studentId : affectedStudents) {
            enrollmentService.recalculateCgpa(studentId);
        }
        return true;
    }

    public static List<String> statuses() {
        return STATUSES;
    }

    public static List<String> days() {
        return DAYS;
    }

    private void ensureUniqueCode(Course c) {
        if (Database.queryOne("SELECT id FROM courses WHERE UPPER(code) = ? AND id <> ?",
                rs -> rs.getInt(1), c.getCode(), c.getId()).isPresent()) {
            throw new AppException("A course with code " + c.getCode() + " already exists.");
        }
    }

    private void normalizeAndValidate(Course c) {
        if (c == null) {
            throw new AppException("Course record is missing.");
        }
        c.setCode(trim(c.getCode()).toUpperCase());
        c.setTitle(trim(c.getTitle()));
        c.setDescription(trim(c.getDescription()));
        c.setRoom(trim(c.getRoom()));
        c.setStatus(c.getStatus() == null ? "OPEN" : c.getStatus().trim().toUpperCase());
        c.setScheduleDay(trim(c.getScheduleDay()));

        if (!c.getCode().matches("[A-Z0-9][A-Z0-9\\-]{1,14}")) {
            throw new AppException("Course code may contain letters, digits and hyphens (2–15 characters), e.g. CS-201.");
        }
        if (c.getTitle().length() < 3 || c.getTitle().length() > 120) {
            throw new AppException("Course title must be between 3 and 120 characters.");
        }
        if (c.getDepartmentId() == null) {
            throw new AppException("Please select a department.");
        }
        if (c.getCreditHours() < 1 || c.getCreditHours() > 6) {
            throw new AppException("Credit hours must be between 1 and 6.");
        }
        if (c.getCapacity() < 1 || c.getCapacity() > 500) {
            throw new AppException("Seat capacity must be between 1 and 500.");
        }
        if (c.getId() > 0) {
            List<Integer> counts = Database.query(
                    "SELECT COUNT(*) FROM enrollments WHERE course_id = ? AND status <> 'DROPPED'",
                    rs -> rs.getInt(1), c.getId());
            int enrolled = counts.isEmpty() ? 0 : counts.get(0);
            if (c.getCapacity() < enrolled) {
                throw new AppException("Capacity cannot be lower than the " + enrolled + " students already enrolled.");
            }
        }
        if (c.getScheduleDay().isEmpty() || !DAYS.contains(c.getScheduleDay())) {
            throw new AppException("Please choose a valid class day (Monday to Saturday).");
        }
        if (c.getStartTime() == null || c.getEndTime() == null) {
            throw new AppException("Please enter both start and end times in 24-hour format (e.g. 09:00).");
        }
        if (!c.getStartTime().isBefore(c.getEndTime())) {
            throw new AppException("Class end time must be after the start time.");
        }
        if (c.getRoom().isEmpty() || c.getRoom().length() > 30) {
            throw new AppException("Please enter a room or lab (1–30 characters).");
        }
        if (!STATUSES.contains(c.getStatus())) {
            throw new AppException("Please choose a valid course status.");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
