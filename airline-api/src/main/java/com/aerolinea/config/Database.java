package com.aerolinea.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database {
    private static final String DEFAULT_URL = "jdbc:oracle:thin:@//localhost:1521/XEPDB1";
    private static final String DEFAULT_USER = "AIRLINE";
    private static final String DEFAULT_PASSWORD = "Airline123";

    private Database() {
    }

    public static Connection getConnection() throws SQLException {
        String url = envOrDefault("AIRLINE_DB_URL", DEFAULT_URL);
        String user = envOrDefault("AIRLINE_DB_USER", DEFAULT_USER);
        String password = envOrDefault("AIRLINE_DB_PASSWORD", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
