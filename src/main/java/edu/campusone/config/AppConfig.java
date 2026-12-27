package edu.campusone.config;

import edu.campusone.exception.AppException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads database settings in this order (highest priority first):
 *   1. JVM system properties  (-Dcampusone.db.url=...)
 *   2. Environment variables  (CAMPUSONE_DB_URL, CAMPUSONE_DB_USER, CAMPUSONE_DB_PASSWORD)
 *   3. db.properties in the working directory
 *   4. db.properties on the classpath
 */
public final class AppConfig {

    public static final String APP_NAME = "CampusOne";
    public static final String APP_TAGLINE = "University Management Suite";
    public static final String APP_VERSION = "1.0.0";

    private static final Properties FILE_PROPS = loadProperties();

    private AppConfig() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path file = Path.of("db.properties");
        if (Files.isRegularFile(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
                return props;
            } catch (IOException ignored) {
                // fall back to the bundled defaults
            }
        }
        try (InputStream in = AppConfig.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // defaults are used below
        }
        return props;
    }

    public static String dbUrl() {
        return resolve("campusone.db.url", "CAMPUSONE_DB_URL", "db.url",
                "jdbc:postgresql://localhost:5433/campusone");
    }

    public static String dbUser() {
        return resolve("campusone.db.user", "CAMPUSONE_DB_USER", "db.user", "campusone");
    }

    public static String dbPassword() {
        return resolve("campusone.db.password", "CAMPUSONE_DB_PASSWORD", "db.password", "campusone");
    }

    private static String resolve(String systemKey, String envKey, String fileKey, String fallback) {
        String value = System.getProperty(systemKey);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        if (value == null || value.isBlank()) {
            value = FILE_PROPS.getProperty(fileKey);
        }
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }

    /** Friendly, non-technical target description shown in connection errors. */
    public static String targetDescription() {
        String url = dbUrl();
        return url.replace("jdbc:postgresql://", "");
    }

    public static void requireDatabaseConfigured() {
        if (dbUrl().isBlank()) {
            throw new AppException("No database URL is configured. Please update db.properties.");
        }
    }
}
