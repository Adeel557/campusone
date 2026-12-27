package edu.campusone.db;

import edu.campusone.config.AppConfig;
import edu.campusone.exception.AppException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Small JDBC helper. Every operation borrows a short-lived connection from
 * DriverManager, uses try-with-resources and translates SQLExceptions into
 * AppException. Multi-step operations run inside {@link #inTransaction}.
 */
public final class Database {

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private Database() {
    }

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException ex) {
            throw new ExceptionInInitializerError("PostgreSQL JDBC driver is missing from the classpath");
        }
    }

    private static Connection openConnection() throws SQLException {
        return DriverManager.getConnection(AppConfig.dbUrl(), AppConfig.dbUser(), AppConfig.dbPassword());
    }

    private static AppException translate(SQLException ex) {
        String state = ex.getSQLState();
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        if (state != null && state.startsWith("08")) {
            return new AppException("Cannot reach PostgreSQL at " + AppConfig.targetDescription()
                    + ". Make sure the database is running and db.properties is correct.", ex);
        }
        if ("23505".equals(state)) {
            return new AppException("That record already exists. Please use a unique value.", ex);
        }
        if ("23503".equals(state)) {
            return new AppException("This record is still linked to other data and cannot be changed.", ex);
        }
        return new AppException("Database error: " + firstLine(message), ex);
    }

    private static String firstLine(String text) {
        int idx = text.indexOf('\n');
        return idx >= 0 ? text.substring(0, idx) : text;
    }

    /** Runs a multi-statement SQL script (used for schema creation). */
    public static void executeScript(String sql) {
        try (Connection conn = openConnection(); Statement statement = conn.createStatement()) {
            statement.execute(sql);
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    public static boolean ping() {
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1")) {
            ps.executeQuery().close();
            return true;
        } catch (SQLException ex) {
            return false;
        }
    }

    public static <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection conn = openConnection()) {
            return query(conn, sql, mapper, params);
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    public static <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = query(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /** Executes an INSERT ... RETURNING id statement and returns the generated id. */
    public static int insert(String sql, Object... params) {
        try (Connection conn = openConnection()) {
            return insert(conn, sql, params);
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    public static int update(String sql, Object... params) {
        try (Connection conn = openConnection()) {
            return update(conn, sql, params);
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    public static <T> T inTransaction(Function<Tx, T> work) {
        try (Connection conn = openConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Tx tx = new Tx(conn);
                T result = work.apply(tx);
                conn.commit();
                return result;
            } catch (RuntimeException ex) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                    // keep the original exception
                }
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // connection is about to be closed
                }
            }
        } catch (SQLException ex) {
            throw translate(ex);
        }
    }

    // ------------------------------------------------------------------
    // Shared connection-bound implementations
    // ------------------------------------------------------------------

    private static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    private static <T> List<T> query(Connection conn, String sql, RowMapper<T> mapper, Object... params)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
                return rows;
            }
        }
    }

    private static int insert(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Insert did not return a generated id");
    }

    private static int update(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /** Transaction-scoped helper that reuses one JDBC connection. */
    public static final class Tx {
        private final Connection connection;
        private boolean failed;

        private Tx(Connection connection) {
            this.connection = connection;
        }

        public int update(String sql, Object... params) {
            try {
                return Database.update(connection, sql, params);
            } catch (SQLException ex) {
                failed = true;
                throw translate(ex);
            }
        }

        public int insert(String sql, Object... params) {
            try {
                return Database.insert(connection, sql, params);
            } catch (SQLException ex) {
                failed = true;
                throw translate(ex);
            }
        }

        public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
            try {
                return Database.query(connection, sql, mapper, params);
            } catch (SQLException ex) {
                failed = true;
                throw translate(ex);
            }
        }

        public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
            List<T> rows = query(sql, mapper, params);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        }

        public boolean isFailed() {
            return failed;
        }
    }
}
