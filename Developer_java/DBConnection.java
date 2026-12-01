package cogs.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Connects to the cogs MySQL database. Change the password below.
public final class DBConnection {
    private static final String URL =
        env("DB_URL", "jdbc:mysql://localhost:3306/cogs");
    private static final String USER = env("DB_USER", "root");
    private static final String PASSWORD = env("DB_PASSWORD", "PUT YOUR ROOT PASSWORD HERE");

    private DBConnection() {}

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? fallback : v;
    }
}
