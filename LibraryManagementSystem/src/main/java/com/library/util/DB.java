package com.library.util;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Loads safe defaults, optional local configuration, and environment overrides. */
public final class DB {
    private DB() {}

    public static Connection getConnection() throws SQLException {
        Properties props = new Properties();
        try (InputStream in = DB.class.getResourceAsStream("/db.properties")) {
            if (in == null) throw new IllegalStateException("db.properties not found");
            props.load(in);
            Path local = Path.of("db.local.properties");
            if (Files.exists(local)) {
                try (InputStream config = Files.newInputStream(local)) {
                    props.load(config);
                }
            }
        } catch (Exception e) {
            throw new SQLException("Unable to read database configuration", e);
        }
        return DriverManager.getConnection(
            setting(props, "LIBRARY_DB_URL", "db.url"),
            setting(props, "LIBRARY_DB_USER", "db.username"),
            setting(props, "LIBRARY_DB_PASSWORD", "db.password"));
    }

    private static String setting(Properties props, String env, String key) {
        String override = System.getProperty("library." + key);
        if (override != null) return override;
        String value = System.getenv(env);
        return value != null ? value : props.getProperty(key);
    }
}
