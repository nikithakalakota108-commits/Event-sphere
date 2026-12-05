package com.eventsphere.util;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Helper for consistent ISO-8601 date, time, timestamp, and decimal mapping with SQLite JDBC.
 */
public final class SqlTypeUtil {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private SqlTypeUtil() {
    }

    public static String formatDate(LocalDate date) {
        return date == null ? null : date.toString();
    }

    public static String formatTime(LocalTime time) {
        return time == null ? null : time.format(TIME_FMT);
    }

    public static String nowTimestamp() {
        return LocalDateTime.now().format(TS_FMT);
    }

    public static LocalDate getLocalDate(ResultSet rs, String col) throws SQLException {
        String raw = rs.getString(col);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return LocalDate.parse(raw.trim().substring(0, 10));
    }

    public static LocalTime getLocalTime(ResultSet rs, String col) throws SQLException {
        String raw = rs.getString(col);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String clean = raw.trim();
        if (clean.length() == 5) {
            clean += ":00";
        }
        return LocalTime.parse(clean.substring(0, 8));
    }

    public static LocalDateTime getLocalDateTime(ResultSet rs, String col) throws SQLException {
        String raw = rs.getString(col);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().replace(' ', 'T');
        if (normalized.length() > 19) {
            normalized = normalized.substring(0, 19);
        }
        return LocalDateTime.parse(normalized);
    }

    public static BigDecimal getBigDecimal(ResultSet rs, String col) throws SQLException {
        double val = rs.getDouble(col);
        return rs.wasNull() ? BigDecimal.ZERO : BigDecimal.valueOf(val);
    }
}
