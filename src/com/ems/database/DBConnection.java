package com.ems.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections to the MySQL employee_management database.
 * Configuration is loaded from classpath resource db.properties and can be
 * overridden via environment variables EMS_DB_URL, EMS_DB_USER, and EMS_DB_PASSWORD.
 */
public final class DBConnection {

    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/employee_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "root";

    private static final String driver;
    private static final String url;
    private static final String username;
    private static final String password;

    static {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load db.properties: " + e.getMessage());
        }

        driver = resolveConfig("EMS_DB_DRIVER", props.getProperty("db.driver"), DEFAULT_DRIVER);
        url = resolveConfig("EMS_DB_URL", props.getProperty("db.url"), DEFAULT_URL);
        username = resolveConfig("EMS_DB_USER", props.getProperty("db.username"), DEFAULT_USER);
        password = resolveConfig("EMS_DB_PASSWORD", props.getProperty("db.password"), DEFAULT_PASSWORD);

        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                    "MySQL JDBC Driver not found (" + driver + "). Ensure mysql-connector-j JAR is in WEB-INF/lib.");
        }
    }

    private DBConnection() {
    }

    private static String resolveConfig(String envKey, String propValue, String fallback) {
        String env = System.getenv(envKey);
        if (env != null && !env.trim().isEmpty()) {
            return env.trim();
        }
        if (propValue != null && !propValue.trim().isEmpty()) {
            return propValue.trim();
        }
        return fallback;
    }

    /**
     * Opens and returns a new JDBC Connection to MySQL.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }
}
