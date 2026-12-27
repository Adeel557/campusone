package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Student;
import edu.campusone.util.PasswordHasher;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Manager class for student records. Adding a student also creates a secure
 * portal login; updating keeps the login in sync and deleting removes both.
 */
public class StudentService implements Manageable<Student> {

    public static final String DEFAULT_PASSWORD = "Student@123";
    public static final String DEFAULT_PASSWORD_HASH = PasswordHasher.hash(DEFAULT_PASSWORD);

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[+0-9()\\-\\s]{7,25}$");
    private static final String[] STATUSES = {"ACTIVE", "SUSPENDED", "GRADUATED", "INACTIVE"};

    private static final String BASE_SELECT =
            "SELECT s.id, s.user_id, s.roll_no, s.first_name, s.last_name, s.email, s.phone, s.gender, "
                    + "s.date_of_birth, s.department_id, d.name AS department_name, d.code AS department_code, "
                    + "s.program, s.semester, s.batch, s.cgpa, s.status, s.address, s.admission_date "
                    + "FROM students s LEFT JOIN departments d ON d.id = s.department_id ";

    public static Student mapStudent(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getInt("id"));
        int userId = rs.getInt("user_id");
        s.setUserId(rs.wasNull() ? null : userId);
        s.setRollNo(rs.getString("roll_no"));
        s.setFirstName(rs.getString("first_name"));
        s.setLastName(rs.getString("last_name"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setGender(rs.getString("gender"));
        s.setDateOfBirth(rs.getObject("date_of_birth", LocalDate.class));
        int deptId = rs.getInt("department_id");
        s.setDepartmentId(rs.wasNull() ? null : deptId);
        s.setDepartmentName(rs.getString("department_name"));
        s.setDepartmentCode(rs.getString("department_code"));
        s.setProgram(rs.getString("program"));
        s.setSemester(rs.getInt("semester"));
        s.setBatch(rs.getString("batch"));
        s.setCgpa(rs.getDouble("cgpa"));
        s.setStatus(rs.getString("status"));
        s.setAddress(rs.getString("address"));
        s.setAdmissionDate(rs.getObject("admission_date", LocalDate.class));
        return s;
    }

    @Override
    public List<Student> findAll() {
        return Database.query(BASE_SELECT + "ORDER BY s.id", StudentService::mapStudent);
    }

    @Override
    public Optional<Student> findById(int id) {
        return Database.queryOne(BASE_SELECT + "WHERE s.id = ?", StudentService::mapStudent, id);
    }

    public Optional<Student> findByUserId(int userId) {
        return Database.queryOne(BASE_SELECT + "WHERE s.user_id = ?", StudentService::mapStudent, userId);
    }

    @Override
    public List<Student> search(String keyword) {
        return search(keyword, null, null);
    }

    /** Search and filter students; any parameter may be null or blank. */
    public List<Student> search(String keyword, String status, Integer departmentId) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(s.roll_no) LIKE ? OR LOWER(s.first_name || ' ' || s.last_name) LIKE ? "
                    + "OR LOWER(s.email) LIKE ? OR LOWER(COALESCE(s.program, '')) LIKE ? "
                    + "OR LOWER(COALESCE(d.code, '')) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND s.status = ? ");
            params.add(status.toUpperCase());
        }
        if (departmentId != null) {
            sql.append("AND s.department_id = ? ");
            params.add(departmentId);
        }
        sql.append("ORDER BY s.id");
        return Database.query(sql.toString(), StudentService::mapStudent, params.toArray());
    }

    public List<Student> recent(int limit) {
        return Database.query(BASE_SELECT + "ORDER BY s.created_at DESC, s.id DESC LIMIT ?",
                StudentService::mapStudent, limit);
    }

    @Override
    public Student save(Student s) {
        normalizeAndValidate(s);
        if (s.getId() <= 0) {
            return insert(s);
        }
        return update(s);
    }

    private Student insert(Student s) {
        ensureUnique(s, 0);
        return Database.inTransaction(tx -> {
            String fullName = s.getFullName();
            int userId = tx.insert(
                    "INSERT INTO users (email, password_hash, role, full_name, active) "
                            + "VALUES (?, ?, 'STUDENT', ?, TRUE) RETURNING id",
                    s.getEmail(), DEFAULT_PASSWORD_HASH, fullName);
            int id = tx.insert(
                    "INSERT INTO students (user_id, roll_no, first_name, last_name, email, phone, gender, "
                            + "date_of_birth, department_id, program, semester, batch, status, address, admission_date) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                    userId, s.getRollNo(), s.getFirstName(), s.getLastName(), s.getEmail(),
                    emptyToNull(s.getPhone()), emptyToNull(s.getGender()), s.getDateOfBirth(), s.getDepartmentId(),
                    s.getProgram(), s.getSemester(), emptyToNull(s.getBatch()), s.getStatus(),
                    emptyToNull(s.getAddress()),
                    s.getAdmissionDate() == null ? LocalDate.now() : s.getAdmissionDate());
            s.setId(id);
            s.setUserId(userId);
            return s;
        });
    }

    private Student update(Student s) {
        ensureUnique(s, s.getId());
        return Database.inTransaction(tx -> {
            tx.update(
                    "UPDATE students SET roll_no = ?, first_name = ?, last_name = ?, email = ?, phone = ?, "
                            + "gender = ?, date_of_birth = ?, department_id = ?, program = ?, semester = ?, "
                            + "batch = ?, status = ?, address = ? WHERE id = ?",
                    s.getRollNo(), s.getFirstName(), s.getLastName(), s.getEmail(), emptyToNull(s.getPhone()),
                    emptyToNull(s.getGender()), s.getDateOfBirth(), s.getDepartmentId(), s.getProgram(),
                    s.getSemester(), emptyToNull(s.getBatch()), s.getStatus(), emptyToNull(s.getAddress()), s.getId());

            Integer userId = s.getUserId();
            if (userId == null) {
                List<Integer> ids = tx.query("SELECT user_id FROM students WHERE id = ? AND user_id IS NOT NULL",
                        rs -> rs.getInt(1), s.getId());
                userId = ids.isEmpty() ? null : ids.get(0);
            }
            if (userId == null) {
                userId = tx.insert(
                        "INSERT INTO users (email, password_hash, role, full_name, active) "
                                + "VALUES (?, ?, 'STUDENT', ?, TRUE) RETURNING id",
                        s.getEmail(), DEFAULT_PASSWORD_HASH, s.getFullName());
                tx.update("UPDATE students SET user_id = ? WHERE id = ?", userId, s.getId());
                s.setUserId(userId);
            } else {
                tx.update("UPDATE users SET email = ?, full_name = ?, active = ? WHERE id = ?",
                        s.getEmail(), s.getFullName(), !"INACTIVE".equals(s.getStatus()), userId);
            }
            return s;
        });
    }

    @Override
    public boolean delete(int id) {
        return Database.inTransaction(tx -> {
            List<Integer> userIds = tx.query("SELECT user_id FROM students WHERE id = ?",
                    rs -> {
                        int value = rs.getInt(1);
                        return rs.wasNull() ? -1 : value;
                    }, id);
            if (userIds.isEmpty()) {
                return false;
            }
            tx.update("DELETE FROM students WHERE id = ?", id);
            int userId = userIds.get(0);
            if (userId > 0) {
                tx.update("DELETE FROM users WHERE id = ?", userId);
            }
            return true;
        });
    }

    /**
     * Builds the next sequential roll number for a department, for example
     * SP26-BSCS-015. The user can still edit the suggested value.
     */
    public String suggestRollNo(String departmentCode) {
        String code = (departmentCode == null || departmentCode.isBlank() ? "GEN" : departmentCode).toUpperCase();
        String prefix = "SP" + String.format("%02d", Year.now().getValue() % 100) + "-" + code + "-";
        List<String> existing = Database.query(
                "SELECT roll_no FROM students WHERE roll_no LIKE ?",
                rs -> rs.getString(1), prefix + "%");
        int max = 0;
        for (String roll : existing) {
            try {
                max = Math.max(max, Integer.parseInt(roll.substring(prefix.length())));
            } catch (NumberFormatException ignored) {
                // ignore hand-entered values that do not follow the pattern
            }
        }
        return prefix + String.format("%03d", max + 1);
    }

    public static List<String> statuses() {
        return List.of(STATUSES);
    }

    private void ensureUnique(Student s, int excludeId) {
        if (Database.queryOne("SELECT id FROM students WHERE LOWER(email) = ? AND id <> ?",
                rs -> rs.getInt(1), s.getEmail(), excludeId).isPresent()
                || Database.queryOne("SELECT id FROM users WHERE LOWER(email) = ? AND NOT (role = 'STUDENT' AND id = ?)",
                rs -> rs.getInt(1), s.getEmail(), s.getUserId() == null ? -1 : s.getUserId()).isPresent()) {
            throw new AppException("A portal account with this email already exists. Please use another email.");
        }
        if (Database.queryOne("SELECT id FROM students WHERE UPPER(roll_no) = ? AND id <> ?",
                rs -> rs.getInt(1), s.getRollNo(), excludeId).isPresent()) {
            throw new AppException("This roll number is already assigned to another student.");
        }
    }

    private void normalizeAndValidate(Student s) {
        if (s == null) {
            throw new AppException("Student record is missing.");
        }
        s.setFirstName(trim(s.getFirstName()));
        s.setLastName(trim(s.getLastName()));
        s.setEmail(trim(s.getEmail()).toLowerCase());
        s.setRollNo(trim(s.getRollNo()).toUpperCase());
        s.setPhone(trim(s.getPhone()));
        s.setProgram(trim(s.getProgram()));
        s.setBatch(trim(s.getBatch()));
        s.setAddress(trim(s.getAddress()));
        if (s.getStatus() == null || s.getStatus().isBlank()) {
            s.setStatus("ACTIVE");
        } else {
            s.setStatus(s.getStatus().trim().toUpperCase());
        }

        if (s.getFirstName().length() < 2 || s.getLastName().length() < 1) {
            throw new AppException("Please enter the student's first and last name.");
        }
        if (!s.getRollNo().matches("[A-Z0-9][A-Z0-9\\-]{2,29}")) {
            throw new AppException("Roll number may contain letters, digits and hyphens (3–30 characters).");
        }
        if (!EMAIL.matcher(s.getEmail()).matches()) {
            throw new AppException("Please enter a valid email address, for example name@campusone.edu.");
        }
        if (!s.getPhone().isEmpty() && !PHONE.matcher(s.getPhone()).matches()) {
            throw new AppException("Please enter a valid phone number (7–25 digits, may include + and -).");
        }
        if (s.getDepartmentId() == null) {
            throw new AppException("Please select a department.");
        }
        if (s.getProgram().length() < 2 || s.getProgram().length() > 80) {
            throw new AppException("Please enter a degree program (2–80 characters).");
        }
        if (s.getSemester() < 1 || s.getSemester() > 12) {
            throw new AppException("Semester must be between 1 and 12.");
        }
        if (s.getBatch() != null && s.getBatch().length() > 20) {
            throw new AppException("Batch should be 20 characters or fewer.");
        }
        if (s.getDateOfBirth() != null && !s.getDateOfBirth().isBefore(LocalDate.now())) {
            throw new AppException("Date of birth must be in the past.");
        }
        if (!STATUSES_LIST.contains(s.getStatus())) {
            throw new AppException("Please choose a valid student status.");
        }
    }

    private static final List<String> STATUSES_LIST = List.of(STATUSES);

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static String emptyToNull(String value) {
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
