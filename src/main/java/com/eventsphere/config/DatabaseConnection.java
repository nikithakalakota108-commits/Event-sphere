package com.eventsphere.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Centralized JDBC connection and transaction manager for SQLite.
 * Ensures foreign keys are enforced on every connection.
 */
public final class DatabaseConnection {

    @FunctionalInterface
    public interface TransactionWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    private DatabaseConnection() {
    }

    static {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("SQLite JDBC driver not found on classpath.", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        Path dbFile = Paths.get(AppConfig.getDbPath());
        if (dbFile.getParent() != null) {
            try {
                Files.createDirectories(dbFile.getParent());
            } catch (IOException e) {
                throw new SQLException("Unable to create database directory: " + e.getMessage(), e);
            }
        }
        Connection conn = DriverManager.getConnection(AppConfig.getJdbcUrl());
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
            stmt.execute("PRAGMA busy_timeout = 5000;");
        }
        return conn;
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && conn.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    public static String testConnectionDetailed() {
        try (Connection conn = getConnection()) {
            if (conn != null && conn.isValid(2)) {
                return "OK";
            }
            return "Connection invalid.";
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    public static <T> T executeInTransaction(TransactionWork<T> work) throws SQLException {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);
            T result = work.execute(conn);
            conn.commit();
            return result;
        } catch (SQLException | RuntimeException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }
}
