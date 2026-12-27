package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Teacher;
import edu.campusone.util.PasswordHasher;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Manager class for faculty records. Each faculty member gets a portal login
 * (default password Teacher@123) that stays linked to the faculty profile.
 */
public class TeacherService implements Manageable<Teacher> {

    public static final String DEFAULT_PASSWORD = "Teacher@123";
    public static final String DEFAULT_PASSWORD_HASH = PasswordHasher.hash(DEFAULT_PASSWORD);

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[+0-9()\\-\\s]{7,25}$");
    private static final List<String> STATUSES = List.of("ACTIVE", "ON_LEAVE", "INACTIVE");

    private static final String BASE_SELECT =
            "SELECT t.id, t.user_id, t.employee_no, t.first_name, t.last_name, t.email, t.phone, "
                    + "t.department_id, d.name AS department_name, d.code AS department_code, t.designation, "
                    + "t.qualification, t.office, t.joining_date, t.status "
                    + "FROM teachers t LEFT JOIN departments d ON d.id = t.department_id ";

    public static Teacher mapTeacher(ResultSet rs) throws SQLException {
        Teacher t = new Teacher();
        t.setId(rs.getInt("id"));
        int userId = rs.getInt("user_id");
        t.setUserId(rs.wasNull() ? null : userId);
        t.setEmployeeNo(rs.getString("employee_no"));
        t.setFirstName(rs.getString("first_name"));
        t.setLastName(rs.getString("last_name"));
        t.setEmail(rs.getString("email"));
        t.setPhone(rs.getString("phone"));
        int deptId = rs.getInt("department_id");
        t.setDepartmentId(rs.wasNull() ? null : deptId);
        t.setDepartmentName(rs.getString("department_name"));
        t.setDepartmentCode(rs.getString("department_code"));
        t.setDesignation(rs.getString("designation"));
        t.setQualification(rs.getString("qualification"));
        t.setOffice(rs.getString("office"));
        t.setJoiningDate(rs.getObject("joining_date", LocalDate.class));
        t.setStatus(rs.getString("status"));
        return t;
    }

    @Override
    public List<Teacher> findAll() {
        return Database.query(BASE_SELECT + "ORDER BY t.id", TeacherService::mapTeacher);
    }

    @Override
    public Optional<Teacher> findById(int id) {
        return Database.queryOne(BASE_SELECT + "WHERE t.id = ?", TeacherService::mapTeacher, id);
    }

    public Optional<Teacher> findByUserId(int userId) {
        return Database.queryOne(BASE_SELECT + "WHERE t.user_id = ?", TeacherService::mapTeacher, userId);
    }

    @Override
    public List<Teacher> search(String keyword) {
        return search(keyword, null, null);
    }

    public List<Teacher> search(String keyword, Integer departmentId, String status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(t.employee_no) LIKE ? OR LOWER(t.first_name || ' ' || t.last_name) LIKE ? "
                    + "OR LOWER(t.email) LIKE ? OR LOWER(COALESCE(t.designation, '')) LIKE ? "
                    + "OR LOWER(COALESCE(d.code, '')) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        if (departmentId != null) {
            sql.append("AND t.department_id = ? ");
            params.add(departmentId);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND t.status = ? ");
            params.add(status.toUpperCase());
        }
        sql.append("ORDER BY t.id");
        return Database.query(sql.toString(), TeacherService::mapTeacher, params.toArray());
    }

    @Override
    public Teacher save(Teacher t) {
        normalizeAndValidate(t);
        return t.getId() <= 0 ? insert(t) : update(t);
    }

    private Teacher insert(Teacher t) {
        ensureUnique(t, 0);
        return Database.inTransaction(tx -> {
            int userId = tx.insert(
                    "INSERT INTO users (email, password_hash, role, full_name, active) "
                            + "VALUES (?, ?, 'TEACHER', ?, TRUE) RETURNING id",
                    t.getEmail(), DEFAULT_PASSWORD_HASH, t.getFullName());
            int id = tx.insert(
                    "INSERT INTO teachers (user_id, employee_no, first_name, last_name, email, phone, "
                            + "department_id, designation, qualification, office, joining_date, status) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                    userId, t.getEmployeeNo(), t.getFirstName(), t.getLastName(), t.getEmail(),
                    emptyToNull(t.getPhone()), t.getDepartmentId(), emptyToNull(t.getDesignation()),
                    emptyToNull(t.getQualification()), emptyToNull(t.getOffice()),
                    t.getJoiningDate() == null ? LocalDate.now() : t.getJoiningDate(), t.getStatus());
            t.setId(id);
            t.setUserId(userId);
            return t;
        });
    }

    private Teacher update(Teacher t) {
        ensureUnique(t, t.getId());
        return Database.inTransaction(tx -> {
            tx.update(
                    "UPDATE teachers SET employee_no = ?, first_name = ?, last_name = ?, email = ?, phone = ?, "
                            + "department_id = ?, designation = ?, qualification = ?, office = ?, joining_date = ?, "
                            + "status = ? WHERE id = ?",
                    t.getEmployeeNo(), t.getFirstName(), t.getLastName(), t.getEmail(), emptyToNull(t.getPhone()),
                    t.getDepartmentId(), emptyToNull(t.getDesignation()), emptyToNull(t.getQualification()),
                    emptyToNull(t.getOffice()),
                    t.getJoiningDate() == null ? LocalDate.now() : t.getJoiningDate(), t.getStatus(), t.getId());

            Integer userId = t.getUserId();
            if (userId == null) {
                List<Integer> ids = tx.query("SELECT user_id FROM teachers WHERE id = ? AND user_id IS NOT NULL",
                        rs -> rs.getInt(1), t.getId());
                userId = ids.isEmpty() ? null : ids.get(0);
            }
            if (userId == null) {
                userId = tx.insert(
                        "INSERT INTO users (email, password_hash, role, full_name, active) "
                                + "VALUES (?, ?, 'TEACHER', ?, TRUE) RETURNING id",
                        t.getEmail(), DEFAULT_PASSWORD_HASH, t.getFullName());
                tx.update("UPDATE teachers SET user_id = ? WHERE id = ?", userId, t.getId());
                t.setUserId(userId);
            } else {
                tx.update("UPDATE users SET email = ?, full_name = ?, active = ? WHERE id = ?",
                        t.getEmail(), t.getFullName(), !"INACTIVE".equals(t.getStatus()), userId);
            }
            return t;
        });
    }

    @Override
    public boolean delete(int id) {
        return Database.inTransaction(tx -> {
            List<Integer> userIds = tx.query("SELECT user_id FROM teachers WHERE id = ?",
                    rs -> {
                        int value = rs.getInt(1);
                        return rs.wasNull() ? -1 : value;
                    }, id);
            if (userIds.isEmpty()) {
                return false;
            }
            // Courses keep existing with teacher_id set to NULL by the foreign key.
            tx.update("DELETE FROM teachers WHERE id = ?", id);
            int userId = userIds.get(0);
            if (userId > 0) {
                tx.update("DELETE FROM users WHERE id = ?", userId);
            }
            return true;
        });
    }

    public static List<String> statuses() {
        return STATUSES;
    }

    private void ensureUnique(Teacher t, int excludeId) {
        if (Database.queryOne("SELECT id FROM teachers WHERE LOWER(email) = ? AND id <> ?",
                rs -> rs.getInt(1), t.getEmail(), excludeId).isPresent()
                || Database.queryOne("SELECT id FROM users WHERE LOWER(email) = ? AND NOT (role = 'TEACHER' AND id = ?)",
                rs -> rs.getInt(1), t.getEmail(), t.getUserId() == null ? -1 : t.getUserId()).isPresent()) {
            throw new AppException("A portal account with this email already exists. Please use another email.");
        }
        if (Database.queryOne("SELECT id FROM teachers WHERE UPPER(employee_no) = ? AND id <> ?",
                rs -> rs.getInt(1), t.getEmployeeNo(), excludeId).isPresent()) {
            throw new AppException("This employee number is already assigned to another faculty member.");
        }
    }

    private void normalizeAndValidate(Teacher t) {
        if (t == null) {
            throw new AppException("Faculty record is missing.");
        }
        t.setFirstName(trim(t.getFirstName()));
        t.setLastName(trim(t.getLastName()));
        t.setEmail(trim(t.getEmail()).toLowerCase());
        t.setEmployeeNo(trim(t.getEmployeeNo()).toUpperCase());
        t.setPhone(trim(t.getPhone()));
        t.setDesignation(trim(t.getDesignation()));
        t.setQualification(trim(t.getQualification()));
        t.setOffice(trim(t.getOffice()));
        t.setStatus(t.getStatus() == null ? "ACTIVE" : t.getStatus().trim().toUpperCase());

        if (t.getFirstName().length() < 2 || t.getLastName().length() < 1) {
            throw new AppException("Please enter the faculty member's first and last name.");
        }
        if (!t.getEmployeeNo().matches("[A-Z0-9][A-Z0-9\\-]{1,29}")) {
            throw new AppException("Employee number may contain letters, digits and hyphens (2–30 characters).");
        }
        if (!EMAIL.matcher(t.getEmail()).matches()) {
            throw new AppException("Please enter a valid email address, for example name@campusone.edu.");
        }
        if (!t.getPhone().isEmpty() && !PHONE.matcher(t.getPhone()).matches()) {
            throw new AppException("Please enter a valid phone number (7–25 digits, may include + and -).");
        }
        if (t.getDepartmentId() == null) {
            throw new AppException("Please select a department.");
        }
        if (t.getDesignation().length() < 2 || t.getDesignation().length() > 80) {
            throw new AppException("Please enter a designation (for example Assistant Professor).");
        }
        if (t.getJoiningDate() != null && t.getJoiningDate().isAfter(LocalDate.now().plusDays(1))) {
            throw new AppException("Joining date cannot be in the future.");
        }
        if (!STATUSES.contains(t.getStatus())) {
            throw new AppException("Please choose a valid faculty status.");
        }
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
