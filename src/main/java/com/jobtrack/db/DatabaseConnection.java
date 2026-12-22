package com.jobtrack.db;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConnection {

    private static final Path DEFAULT_CONFIG_PATH = Path.of("config", "db.properties");
    private static final String KEY_URL = "db.url";
    private static final String KEY_USERNAME = "db.username";
    private static final String KEY_PASSWORD = "db.password";

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return getConnection(DEFAULT_CONFIG_PATH);
    }

    public static Connection getConnection(Path configPath) throws SQLException {
        Properties properties = loadProperties(configPath);
        String url = requireNonBlank(properties, KEY_URL);
        String username = requireNonBlank(properties, KEY_USERNAME);
        String password = requirePresent(properties, KEY_PASSWORD);

        return DriverManager.getConnection(url, username, password);
    }

    private static Properties loadProperties(Path configPath) {
        if (configPath == null || !Files.isRegularFile(configPath)) {
            throw new DatabaseConfigException(
                    "Database configuration file not found at: " + configPath
                            + ". Copy config/db.example.properties to config/db.properties and configure local credentials.");
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(configPath, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new DatabaseConfigException("Failed to read database configuration file: " + configPath, e);
        }
        return properties;
    }

    private static String requireNonBlank(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new DatabaseConfigException("Missing or empty database configuration property: " + key);
        }
        return value.trim();
    }

    private static String requirePresent(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new DatabaseConfigException("Missing database configuration property: " + key);
        }
        return value;
    }
}
