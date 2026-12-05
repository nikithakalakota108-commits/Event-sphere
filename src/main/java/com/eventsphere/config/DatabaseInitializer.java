package com.eventsphere.config;

import com.eventsphere.util.PasswordUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Safely initializes the EventSphere SQLite schema, initial administrator account,
 * and optional sample demonstration data.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void initializeDatabase(boolean includeSampleData) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            runSqlResource(conn, "/database/schema.sql");
            seedDefaultUsersIfEmpty(conn);
            if (includeSampleData && isEventsTableEmpty(conn)) {
                runSqlResource(conn, "/database/sample_data.sql");
                seedInitialActivityLogIfEmpty(conn);
            }
        }
    }

    public static boolean isSchemaReady() {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    private static void seedDefaultUsersIfEmpty(Connection conn) throws SQLException {
        try (PreparedStatement countStmt = conn.prepareStatement("SELECT COUNT(*) FROM users");
             ResultSet rs = countStmt.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertUserSql = "INSERT INTO users (full_name, username, email, password_hash, role, active) VALUES (?, ?, ?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(insertUserSql)) {
            ps.setString(1, "System Administrator");
            ps.setString(2, "admin");
            ps.setString(3, "admin@eventsphere.local");
            ps.setString(4, PasswordUtil.hashPassword("Admin@123"));
            ps.setString(5, "Administrator");
            ps.executeUpdate();

            ps.setString(1, "Alex Morgan");
            ps.setString(2, "organizer");
            ps.setString(3, "organizer@eventsphere.local");
            ps.setString(4, PasswordUtil.hashPassword("Organizer@123"));
            ps.setString(5, "Event Organizer");
            ps.executeUpdate();
        }
    }

    private static boolean isEventsTableEmpty(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM events");
             ResultSet rs = ps.executeQuery()) {
            return !rs.next() || rs.getInt(1) == 0;
        }
    }

    private static void seedInitialActivityLogIfEmpty(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM activity_logs");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }
        String sql = "INSERT INTO activity_logs (user_id, username, action, module, details) VALUES (1, 'admin', 'INITIALIZE', 'System', ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "Initialized EventSphere SQLite schema and sample demonstration records.");
            ps.executeUpdate();
        }
    }

    private static void runSqlResource(Connection conn, String resourcePath) throws SQLException {
        List<String> statements = loadSqlStatements(resourcePath);
        try (Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                if (!sql.isBlank()) {
                    stmt.execute(sql);
                }
            }
        }
    }

    private static List<String> loadSqlStatements(String resourcePath) {
        List<String> statements = new ArrayList<>();
        try (InputStream is = DatabaseInitializer.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IllegalStateException("Missing SQL resource: " + resourcePath);
            }
            StringBuilder current = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("--") || trimmed.startsWith("#")) {
                        continue;
                    }
                    current.append(line).append('\n');
                    if (trimmed.endsWith(";")) {
                        String sql = current.toString().trim();
                        sql = sql.substring(0, sql.length() - 1).trim();
                        if (!sql.isEmpty()) {
                            statements.add(sql);
                        }
                        current.setLength(0);
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed reading SQL script " + resourcePath, e);
        }
        return statements;
    }
}
