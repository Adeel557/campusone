package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Announcement;
import edu.campusone.model.Role;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Manager class for campus-wide and role-targeted announcements. */
public class AnnouncementService implements Manageable<Announcement> {

    private static final Set<String> AUDIENCES = Set.of("ALL", "STUDENTS", "TEACHERS", "ADMINS");
    private static final Set<String> PRIORITIES = Set.of("NORMAL", "IMPORTANT", "URGENT");
    private static final String ORDER = " ORDER BY a.pinned DESC, a.created_at DESC, a.id DESC";

    private static final String BASE_SELECT =
            "SELECT a.id, a.title, a.body, a.audience, a.priority, a.pinned, a.posted_by, "
                    + "COALESCE(u.full_name, 'CampusOne Administration') AS posted_by_name, a.created_at "
                    + "FROM announcements a LEFT JOIN users u ON u.id = a.posted_by ";

    private static Announcement map(ResultSet rs) throws SQLException {
        Announcement a = new Announcement();
        a.setId(rs.getInt("id"));
        a.setTitle(rs.getString("title"));
        a.setBody(rs.getString("body"));
        a.setAudience(rs.getString("audience"));
        a.setPriority(rs.getString("priority"));
        a.setPinned(rs.getBoolean("pinned"));
        int postedBy = rs.getInt("posted_by");
        a.setPostedBy(rs.wasNull() ? null : postedBy);
        a.setPostedByName(rs.getString("posted_by_name"));
        a.setCreatedAt(rs.getObject("created_at", LocalDateTime.class));
        return a;
    }

    @Override
    public List<Announcement> findAll() {
        return Database.query(BASE_SELECT + ORDER, AnnouncementService::map);
    }

    @Override
    public Optional<Announcement> findById(int id) {
        return Database.queryOne(BASE_SELECT + "WHERE a.id = ?", AnnouncementService::map, id);
    }

    /** Visibility rule: everyone sees ALL notices, portals also see their own audience. */
    public List<Announcement> findForRole(Role role) {
        if (role == null) {
            return List.of();
        }
        return Database.query(
                BASE_SELECT + "WHERE a.audience = 'ALL' OR a.audience = ?" + ORDER,
                AnnouncementService::map, role.getAudience());
    }

    @Override
    public List<Announcement> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String like = "%" + keyword.trim().toLowerCase() + "%";
        return Database.query(
                BASE_SELECT + "WHERE LOWER(a.title) LIKE ? OR LOWER(a.body) LIKE ?" + ORDER,
                AnnouncementService::map, like, like);
    }

    public List<Announcement> search(String keyword, String priority, String audience) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(a.title) LIKE ? OR LOWER(a.body) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
        }
        if (priority != null && !priority.isBlank() && !"ALL".equalsIgnoreCase(priority)) {
            sql.append("AND a.priority = ? ");
            params.add(priority.toUpperCase());
        }
        if (audience != null && !audience.isBlank() && !"ALL".equalsIgnoreCase(audience)) {
            sql.append("AND a.audience = ? ");
            params.add(audience.toUpperCase());
        }
        sql.append(ORDER);
        return Database.query(sql.toString(), AnnouncementService::map, params.toArray());
    }

    @Override
    public Announcement save(Announcement a) {
        if (a == null) {
            throw new AppException("Announcement is missing.");
        }
        a.setTitle(a.getTitle() == null ? "" : a.getTitle().trim());
        a.setBody(a.getBody() == null ? "" : a.getBody().trim());
        a.setAudience(a.getAudience() == null ? "ALL" : a.getAudience().trim().toUpperCase());
        a.setPriority(a.getPriority() == null ? "NORMAL" : a.getPriority().trim().toUpperCase());

        if (a.getTitle().length() < 4 || a.getTitle().length() > 160) {
            throw new AppException("Title must be between 4 and 160 characters.");
        }
        if (a.getBody().length() < 10) {
            throw new AppException("Announcement message must be at least 10 characters long.");
        }
        if (a.getBody().length() > 5000) {
            throw new AppException("Announcement message is too long (maximum 5000 characters).");
        }
        if (!AUDIENCES.contains(a.getAudience())) {
            throw new AppException("Please choose a valid audience.");
        }
        if (!PRIORITIES.contains(a.getPriority())) {
            throw new AppException("Please choose a valid priority.");
        }

        if (a.getId() <= 0) {
            int id = Database.insert(
                    "INSERT INTO announcements (title, body, audience, priority, pinned, posted_by) "
                            + "VALUES (?, ?, ?, ?, ?, ?) RETURNING id",
                    a.getTitle(), a.getBody(), a.getAudience(), a.getPriority(), a.isPinned(), a.getPostedBy());
            a.setId(id);
            return findById(id).orElse(a);
        }
        Database.update(
                "UPDATE announcements SET title = ?, body = ?, audience = ?, priority = ?, pinned = ? WHERE id = ?",
                a.getTitle(), a.getBody(), a.getAudience(), a.getPriority(), a.isPinned(), a.getId());
        return findById(a.getId()).orElse(a);
    }

    public void setPinned(int id, boolean pinned) {
        if (Database.update("UPDATE announcements SET pinned = ? WHERE id = ?", pinned, id) == 0) {
            throw new AppException("Announcement not found.");
        }
    }

    @Override
    public boolean delete(int id) {
        return Database.update("DELETE FROM announcements WHERE id = ?", id) > 0;
    }
}
