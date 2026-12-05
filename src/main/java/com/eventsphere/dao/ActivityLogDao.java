package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.ActivityLog;
import com.eventsphere.util.SqlTypeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for system audit trail and activity history.
 */
public class ActivityLogDao {

    public void log(Integer userId, String username, String action, String module, String details) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            log(conn, userId, username, action, module, details);
        }
    }

    public void log(Connection conn, Integer userId, String username, String action, String module, String details) throws SQLException {
        String sql = "INSERT INTO activity_logs (user_id, username, action, module, details, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (userId != null) {
                ps.setInt(1, userId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, username);
            ps.setString(3, action);
            ps.setString(4, module);
            ps.setString(5, details);
            ps.setString(6, SqlTypeUtil.nowTimestamp());
            ps.executeUpdate();
        }
    }

    public List<ActivityLog> findRecent(int limit) throws SQLException {
        String sql = "SELECT log_id, user_id, username, action, module, details, created_at " +
                     "FROM activity_logs ORDER BY created_at DESC, log_id DESC LIMIT ?";
        List<ActivityLog> logs = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        }
        return logs;
    }

    public List<ActivityLog> search(String keyword, String module) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT log_id, user_id, username, action, module, details, created_at FROM activity_logs WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (username LIKE ? OR action LIKE ? OR details LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (module != null && !module.isBlank() && !"All".equalsIgnoreCase(module)) {
            sql.append(" AND module = ?");
            params.add(module);
        }
        sql.append(" ORDER BY created_at DESC, log_id DESC LIMIT 250");

        List<ActivityLog> logs = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    logs.add(mapRow(rs));
                }
            }
        }
        return logs;
    }

    private ActivityLog mapRow(ResultSet rs) throws SQLException {
        ActivityLog log = new ActivityLog();
        log.setLogId(rs.getInt("log_id"));
        int uid = rs.getInt("user_id");
        log.setUserId(rs.wasNull() ? null : uid);
        log.setUsername(rs.getString("username"));
        log.setAction(rs.getString("action"));
        log.setModule(rs.getString("module"));
        log.setDetails(rs.getString("details"));
        log.setCreatedAt(SqlTypeUtil.getLocalDateTime(rs, "created_at"));
        return log;
    }
}
