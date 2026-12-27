package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.AppSession;
import edu.campusone.model.Role;
import edu.campusone.model.Student;
import edu.campusone.model.Teacher;
import edu.campusone.model.User;
import edu.campusone.util.PasswordHasher;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Authenticates portal users against PBKDF2 hashes stored in PostgreSQL and
 * returns a role-specific session object.
 */
public class AuthService {

    private static User mapUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setFullName(rs.getString("full_name"));
        user.setActive(rs.getBoolean("active"));
        user.setLastLoginAt(rs.getObject("last_login_at", LocalDateTime.class));
        user.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return user;
    }

    public AppSession login(String email, String password) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (normalizedEmail.isEmpty() || password == null || password.isEmpty()) {
            throw new AppException("Please enter both your email address and password.");
        }

        User user = Database.queryOne(
                "SELECT id, email, password_hash, role, full_name, active, last_login_at, created_at "
                        + "FROM users WHERE LOWER(email) = ?",
                AuthService::mapUser, normalizedEmail).orElse(null);

        if (user == null || !PasswordHasher.verify(password, user.getPasswordHash())) {
            throw new AppException("Incorrect email or password. Please check your details and try again.");
        }
        if (!user.isActive()) {
            throw new AppException("This account has been deactivated. Please contact the administrator.");
        }

        AppSession session;
        switch (user.getRole()) {
            case STUDENT -> {
                Student student = new StudentService().findByUserId(user.getId())
                        .orElseThrow(() -> new AppException("No student profile is linked to this account."));
                if (!"ACTIVE".equals(student.getStatus())) {
                    throw new AppException("Your student portal access is currently " + student.getStatus().toLowerCase()
                            + ". Please contact the registrar's office.");
                }
                session = AppSession.forStudent(user, student);
            }
            case TEACHER -> {
                Teacher teacher = new TeacherService().findByUserId(user.getId())
                        .orElseThrow(() -> new AppException("No faculty profile is linked to this account."));
                if ("INACTIVE".equals(teacher.getStatus())) {
                    throw new AppException("Your faculty portal access is inactive. Please contact the administration.");
                }
                session = AppSession.forTeacher(user, teacher);
            }
            case ADMIN -> session = AppSession.forAdmin(user);
            default -> throw new AppException("Unsupported account role.");
        }

        Database.update("UPDATE users SET last_login_at = NOW() WHERE id = ?", user.getId());
        return session;
    }

    /**
     * Verifies the user's current password and replaces it with a new PBKDF2 hash.
     */
    public void changePassword(int userId, String currentPassword, String newPassword, String confirmPassword) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new AppException("Please enter your current password.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new AppException("New password must be at least 8 characters long.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new AppException("New password and confirmation do not match.");
        }
        if (currentPassword.equals(newPassword)) {
            throw new AppException("New password must be different from your current password.");
        }
        User user = Database.queryOne(
                "SELECT id, email, password_hash, role, full_name, active, last_login_at, created_at "
                        + "FROM users WHERE id = ?",
                AuthService::mapUser, userId)
                .orElseThrow(() -> new AppException("Account not found."));
        if (!PasswordHasher.verify(currentPassword, user.getPasswordHash())) {
            throw new AppException("Your current password is incorrect.");
        }
        String newHash = PasswordHasher.hash(newPassword);
        Database.update("UPDATE users SET password_hash = ? WHERE id = ?", newHash, userId);
    }

    /** Returns the user's most recent login timestamp, if available. */
    public LocalDateTime lastLoginAt(int userId) {
        return Database.queryOne("SELECT last_login_at FROM users WHERE id = ?",
                rs -> rs.getObject("last_login_at", LocalDateTime.class), userId).orElse(null);
    }
}
