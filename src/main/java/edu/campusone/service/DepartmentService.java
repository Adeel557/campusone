package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Department;

import java.util.List;
import java.util.Optional;

/** CRUD access and summary counts for academic departments. */
public class DepartmentService implements Manageable<Department> {

    /** Read-only department row enriched with live student, faculty and course counts. */
    public record DepartmentOverview(Department department, int studentCount, int teacherCount, int courseCount) {
    }

    @Override
    public List<Department> findAll() {
        return Database.query(
                "SELECT id, code, name, building, hod FROM departments ORDER BY name",
                rs -> new Department(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                        rs.getString("building"), rs.getString("hod")));
    }

    @Override
    public Optional<Department> findById(int id) {
        return Database.queryOne(
                "SELECT id, code, name, building, hod FROM departments WHERE id = ?",
                rs -> new Department(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                        rs.getString("building"), rs.getString("hod")),
                id);
    }

    public Optional<Department> findByCode(String code) {
        return Database.queryOne(
                "SELECT id, code, name, building, hod FROM departments WHERE code = ?",
                rs -> new Department(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                        rs.getString("building"), rs.getString("hod")),
                code == null ? "" : code.trim().toUpperCase());
    }

    @Override
    public List<Department> search(String keyword) {
        String pattern = "%" + (keyword == null ? "" : keyword.trim().toLowerCase()) + "%";
        return Database.query(
                "SELECT id, code, name, building, hod FROM departments "
                        + "WHERE ? = '%%' OR LOWER(code) LIKE ? OR LOWER(name) LIKE ? "
                        + "   OR LOWER(COALESCE(building, '')) LIKE ? OR LOWER(COALESCE(hod, '')) LIKE ? "
                        + "ORDER BY code",
                rs -> new Department(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                        rs.getString("building"), rs.getString("hod")),
                pattern, pattern, pattern, pattern, pattern);
    }

    public List<DepartmentOverview> searchOverviews(String keyword) {
        String pattern = "%" + (keyword == null ? "" : keyword.trim().toLowerCase()) + "%";
        return Database.query(
                "SELECT d.id, d.code, d.name, d.building, d.hod, "
                        + "  (SELECT COUNT(*) FROM students s WHERE s.department_id = d.id) AS student_count, "
                        + "  (SELECT COUNT(*) FROM teachers t WHERE t.department_id = d.id) AS teacher_count, "
                        + "  (SELECT COUNT(*) FROM courses c WHERE c.department_id = d.id) AS course_count "
                        + "FROM departments d "
                        + "WHERE ? = '%%' OR LOWER(d.code) LIKE ? OR LOWER(d.name) LIKE ? "
                        + "   OR LOWER(COALESCE(d.building, '')) LIKE ? OR LOWER(COALESCE(d.hod, '')) LIKE ? "
                        + "ORDER BY d.code",
                rs -> new DepartmentOverview(
                        new Department(rs.getInt("id"), rs.getString("code"), rs.getString("name"),
                                rs.getString("building"), rs.getString("hod")),
                        rs.getInt("student_count"),
                        rs.getInt("teacher_count"),
                        rs.getInt("course_count")),
                pattern, pattern, pattern, pattern, pattern);
    }

    @Override
    public Department save(Department department) {
        String code = department.getCode() == null ? "" : department.getCode().trim().toUpperCase();
        String name = department.getName() == null ? "" : department.getName().trim();
        String building = blankToNull(department.getBuilding());
        String hod = blankToNull(department.getHod());

        if (code.isEmpty() || !code.matches("[A-Z0-9]{2,10}")) {
            throw new AppException("Department code must be 2 to 10 letters or numbers (for example CS, SE, BBA).");
        }
        if (name.length() < 3) {
            throw new AppException("Department name must be at least 3 characters long.");
        }
        if (department.getId() <= 0) {
            if (findByCode(code).isPresent()) {
                throw new AppException("A department with code " + code + " already exists.");
            }
            int id = Database.insert(
                    "INSERT INTO departments (code, name, building, hod) VALUES (?, ?, ?, ?) RETURNING id",
                    code, name, building, hod);
            return findById(id).orElseThrow(() -> new AppException("Department was created but could not be reloaded."));
        }

        Optional<Department> existingCode = findByCode(code);
        if (existingCode.isPresent() && existingCode.get().getId() != department.getId()) {
            throw new AppException("Another department already uses the code " + code + ".");
        }
        int updated = Database.update(
                "UPDATE departments SET code = ?, name = ?, building = ?, hod = ? WHERE id = ?",
                code, name, building, hod, department.getId());
        if (updated == 0) {
            throw new AppException("This department no longer exists in the database.");
        }
        return findById(department.getId()).orElseThrow(() -> new AppException("Could not reload department."));
    }

    @Override
    public boolean delete(int id) {
        return Database.update("DELETE FROM departments WHERE id = ?", id) > 0;
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
