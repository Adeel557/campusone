package edu.campusone.db;

import edu.campusone.config.AppConfig;
import edu.campusone.exception.AppException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Creates the database schema on startup and seeds realistic demo data on the
 * very first run. Existing data is never overwritten.
 */
public final class SchemaManager {

    private SchemaManager() {
    }

    public static void initialize() {
        AppConfig.requireDatabaseConfigured();
        if (!Database.ping()) {
            throw new AppException("CampusOne could not connect to PostgreSQL at " + AppConfig.targetDescription()
                    + ".\n\nStart the database (run start-db.bat) or update db.properties, then try again.");
        }
        Database.executeScript(loadResource("/db/schema.sql"));
        int userCount = Database.queryOne("SELECT COUNT(*) FROM users", rs -> rs.getInt(1)).orElse(0);
        if (userCount == 0) {
            DataSeeder.seed();
        }
    }

    private static String loadResource(String path) {
        try (InputStream in = SchemaManager.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new AppException("Required database resource is missing: " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new AppException("Could not read database schema: " + ex.getMessage(), ex);
        }
    }
}
