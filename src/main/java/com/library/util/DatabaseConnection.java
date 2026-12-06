package com.library.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a fresh JDBC connection for each unit of work. */
public final class DatabaseConnection {
    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        String url = required("LIBRARY_DB_URL");
        String username = required("LIBRARY_DB_USER");
        String password = required("LIBRARY_DB_PASSWORD");
        return DriverManager.getConnection(url, username, password);
    }

    private static String required(String name) throws SQLException {
        String value = System.getenv(name);
        if (value == null || value.trim().isEmpty()) {
            throw new SQLException("Missing required environment variable: " + name);
        }
        return value;
    }
}
