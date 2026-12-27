package edu.campusone.service;

import edu.campusone.db.Database;
import edu.campusone.exception.AppException;
import edu.campusone.model.Fee;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Manager class for student fee invoices, balances and demo payments. */
public class FeeService implements Manageable<Fee> {

    private static final String BASE_SELECT =
            "SELECT f.id, f.student_id, s.roll_no, TRIM(s.first_name || ' ' || s.last_name) AS student_name, "
                    + "f.title, f.amount, f.paid_amount, f.due_date, f.status, f.paid_at, f.payment_method "
                    + "FROM fees f JOIN students s ON s.id = f.student_id ";

    /** Immutable totals used by the finance dashboards. */
    public record FeeSummary(BigDecimal totalBilled, BigDecimal totalCollected,
                             BigDecimal totalOutstanding, int overdueCount, int unpaidCount) {
    }

    private static Fee map(ResultSet rs) throws SQLException {
        Fee f = new Fee();
        f.setId(rs.getInt("id"));
        f.setStudentId(rs.getInt("student_id"));
        f.setRollNo(rs.getString("roll_no"));
        f.setStudentName(rs.getString("student_name"));
        f.setTitle(rs.getString("title"));
        f.setAmount(rs.getBigDecimal("amount"));
        f.setPaidAmount(rs.getBigDecimal("paid_amount"));
        f.setDueDate(rs.getObject("due_date", LocalDate.class));
        f.setStatus(rs.getString("status"));
        f.setPaidAt(rs.getObject("paid_at", LocalDateTime.class));
        f.setPaymentMethod(rs.getString("payment_method"));
        return f;
    }

    /** Flags unpaid invoices whose due date has passed as OVERDUE. */
    public void refreshOverdue() {
        Database.update("UPDATE fees SET status = 'OVERDUE' WHERE status = 'PENDING' AND due_date < CURRENT_DATE");
    }

    @Override
    public List<Fee> findAll() {
        refreshOverdue();
        return Database.query(BASE_SELECT + "ORDER BY CASE f.status WHEN 'OVERDUE' THEN 0 WHEN 'PENDING' THEN 1 "
                + "ELSE 2 END, f.due_date, s.roll_no", FeeService::map);
    }

    @Override
    public Optional<Fee> findById(int id) {
        refreshOverdue();
        return Database.queryOne(BASE_SELECT + "WHERE f.id = ?", FeeService::map, id);
    }

    public List<Fee> findByStudent(int studentId) {
        refreshOverdue();
        return Database.query(
                BASE_SELECT + "WHERE f.student_id = ? ORDER BY CASE f.status WHEN 'OVERDUE' THEN 0 "
                        + "WHEN 'PENDING' THEN 1 ELSE 2 END, f.due_date",
                FeeService::map, studentId);
    }

    @Override
    public List<Fee> search(String keyword) {
        return search(keyword, null);
    }

    public List<Fee> search(String keyword, String status) {
        refreshOverdue();
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1 = 1 ");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append("AND (LOWER(s.roll_no) LIKE ? OR LOWER(s.first_name || ' ' || s.last_name) LIKE ? "
                    + "OR LOWER(f.title) LIKE ?) ");
            String like = "%" + keyword.trim().toLowerCase() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append("AND f.status = ? ");
            params.add(status.toUpperCase());
        }
        sql.append("ORDER BY CASE f.status WHEN 'OVERDUE' THEN 0 WHEN 'PENDING' THEN 1 ELSE 2 END, "
                + "f.due_date, s.roll_no");
        return Database.query(sql.toString(), FeeService::map, params.toArray());
    }

    public BigDecimal outstandingForStudent(int studentId) {
        refreshOverdue();
        return Database.queryOne(
                "SELECT COALESCE(SUM(amount - paid_amount), 0) FROM fees WHERE student_id = ? AND status <> 'PAID'",
                rs -> rs.getBigDecimal(1), studentId).orElse(BigDecimal.ZERO);
    }

    public FeeSummary summary() {
        refreshOverdue();
        return Database.queryOne(
                "SELECT COALESCE(SUM(amount), 0) AS billed, COALESCE(SUM(paid_amount), 0) AS collected, "
                        + "COALESCE(SUM(CASE WHEN status <> 'PAID' THEN amount - paid_amount ELSE 0 END), 0) AS outstanding, "
                        + "COUNT(*) FILTER (WHERE status = 'OVERDUE') AS overdue, "
                        + "COUNT(*) FILTER (WHERE status <> 'PAID') AS unpaid FROM fees",
                rs -> new FeeSummary(rs.getBigDecimal("billed"), rs.getBigDecimal("collected"),
                        rs.getBigDecimal("outstanding"), rs.getInt("overdue"), rs.getInt("unpaid")))
                .orElse(new FeeSummary(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0));
    }

    public FeeSummary summaryForStudent(int studentId) {
        refreshOverdue();
        return Database.queryOne(
                "SELECT COALESCE(SUM(amount), 0) AS billed, COALESCE(SUM(paid_amount), 0) AS collected, "
                        + "COALESCE(SUM(CASE WHEN status <> 'PAID' THEN amount - paid_amount ELSE 0 END), 0) AS outstanding, "
                        + "COUNT(*) FILTER (WHERE status = 'OVERDUE') AS overdue, "
                        + "COUNT(*) FILTER (WHERE status <> 'PAID') AS unpaid FROM fees WHERE student_id = ?",
                rs -> new FeeSummary(rs.getBigDecimal("billed"), rs.getBigDecimal("collected"),
                        rs.getBigDecimal("outstanding"), rs.getInt("overdue"), rs.getInt("unpaid")),
                studentId)
                .orElse(new FeeSummary(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0, 0));
    }

    @Override
    public Fee save(Fee fee) {
        if (fee == null) {
            throw new AppException("Invoice is missing.");
        }
        fee.setTitle(fee.getTitle() == null ? "" : fee.getTitle().trim());
        if (fee.getTitle().length() < 3 || fee.getTitle().length() > 120) {
            throw new AppException("Invoice title must be between 3 and 120 characters.");
        }
        if (fee.getAmount() == null || fee.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException("Invoice amount must be greater than zero.");
        }
        if (fee.getAmount().compareTo(new BigDecimal("10000000")) > 0) {
            throw new AppException("Invoice amount looks too large. Please check the value.");
        }
        if (fee.getDueDate() == null) {
            throw new AppException("Please enter a due date in YYYY-MM-DD format.");
        }
        BigDecimal amount = fee.getAmount().setScale(2, java.math.RoundingMode.HALF_UP);

        if (fee.getId() <= 0) {
            if (fee.getStudentId() <= 0) {
                throw new AppException("Please select a student.");
            }
            String status = fee.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "PENDING";
            int id = Database.insert(
                    "INSERT INTO fees (student_id, title, amount, paid_amount, due_date, status) "
                            + "VALUES (?, ?, ?, 0, ?, ?) RETURNING id",
                    fee.getStudentId(), fee.getTitle(), amount, fee.getDueDate(), status);
            return findById(id).orElse(fee);
        }

        Fee existing = findById(fee.getId()).orElseThrow(() -> new AppException("Invoice not found."));
        BigDecimal newPaid = existing.getPaidAmount().min(amount);
        String newStatus;
        LocalDateTime paidAt = existing.getPaidAt();
        String method = existing.getPaymentMethod();
        if (newPaid.compareTo(amount) >= 0) {
            newStatus = "PAID";
        } else {
            newStatus = fee.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "PENDING";
            if ("PAID".equals(existing.getStatus())) {
                // The amount was increased above what was already paid.
                paidAt = null;
                method = null;
            }
        }
        Database.update(
                "UPDATE fees SET title = ?, amount = ?, paid_amount = ?, due_date = ?, status = ?, "
                        + "paid_at = ?, payment_method = ? WHERE id = ?",
                fee.getTitle(), amount, newPaid, fee.getDueDate(), newStatus, paidAt, method, fee.getId());
        return findById(fee.getId()).orElse(fee);
    }

    /**
     * Completes a demo payment for the full outstanding balance. No real
     * payment gateway is contacted; the method is stored for the receipt.
     */
    public Fee pay(int feeId, String paymentMethod) {
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new AppException("Please choose a payment method.");
        }
        Database.inTransaction(tx -> {
            List<Object[]> rows = tx.query("SELECT amount, paid_amount, status FROM fees WHERE id = ?",
                    rs -> new Object[]{rs.getBigDecimal(1), rs.getBigDecimal(2), rs.getString(3)}, feeId);
            if (rows.isEmpty()) {
                throw new AppException("Invoice not found.");
            }
            String status = (String) rows.get(0)[2];
            if ("PAID".equals(status)) {
                throw new AppException("This invoice has already been paid.");
            }
            BigDecimal amount = (BigDecimal) rows.get(0)[0];
            tx.update("UPDATE fees SET paid_amount = ?, status = 'PAID', paid_at = NOW(), payment_method = ? "
                    + "WHERE id = ?", amount, paymentMethod.trim(), feeId);
            return null;
        });
        return findById(feeId).orElseThrow(() -> new AppException("Invoice not found."));
    }

    @Override
    public boolean delete(int id) {
        return Database.update("DELETE FROM fees WHERE id = ?", id) > 0;
    }
}
