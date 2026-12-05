package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.ScheduleItem;
import com.eventsphere.util.SqlTypeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Event Timeline Schedules and conflict lookups.
 */
public class ScheduleDao {

    public List<ScheduleItem> findSchedules(Integer eventId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT s.schedule_id, s.event_id, e.event_name, s.task_title, s.schedule_date, " +
                "s.start_time, s.end_time, s.venue_id, v.venue_name, s.vendor_id, vn.vendor_name, " +
                "s.resource_id, r.resource_name, s.status, s.notes " +
                "FROM schedules s " +
                "JOIN events e ON s.event_id = e.event_id " +
                "LEFT JOIN venues v ON s.venue_id = v.venue_id " +
                "LEFT JOIN vendors vn ON s.vendor_id = vn.vendor_id " +
                "LEFT JOIN resources r ON s.resource_id = r.resource_id WHERE 1=1");
        if (eventId != null && eventId > 0) {
            sql.append(" AND s.event_id = ?");
        }
        sql.append(" ORDER BY s.schedule_date ASC, s.start_time ASC");

        List<ScheduleItem> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (eventId != null && eventId > 0) {
                ps.setInt(1, eventId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public ScheduleItem create(ScheduleItem item) throws SQLException {
        String sql = "INSERT INTO schedules (event_id, task_title, schedule_date, start_time, end_time, " +
                     "venue_id, vendor_id, resource_id, status, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, item);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setScheduleId(keys.getInt(1));
                }
            }
        }
        return item;
    }

    public void update(ScheduleItem item) throws SQLException {
        String sql = "UPDATE schedules SET event_id = ?, task_title = ?, schedule_date = ?, start_time = ?, " +
                     "end_time = ?, venue_id = ?, vendor_id = ?, resource_id = ?, status = ?, notes = ? " +
                     "WHERE schedule_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, item);
            ps.setInt(11, item.getScheduleId());
            ps.executeUpdate();
        }
    }

    public void delete(int scheduleId) throws SQLException {
        String sql = "DELETE FROM schedules WHERE schedule_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, scheduleId);
            ps.executeUpdate();
        }
    }

    private void bindParams(PreparedStatement ps, ScheduleItem item) throws SQLException {
        ps.setInt(1, item.getEventId());
        ps.setString(2, item.getTaskTitle());
        ps.setString(3, SqlTypeUtil.formatDate(item.getScheduleDate()));
        ps.setString(4, SqlTypeUtil.formatTime(item.getStartTime()));
        ps.setString(5, SqlTypeUtil.formatTime(item.getEndTime()));
        if (item.getVenueId() != null && item.getVenueId() > 0) {
            ps.setInt(6, item.getVenueId());
        } else {
            ps.setNull(6, Types.INTEGER);
        }
        if (item.getVendorId() != null && item.getVendorId() > 0) {
            ps.setInt(7, item.getVendorId());
        } else {
            ps.setNull(7, Types.INTEGER);
        }
        if (item.getResourceId() != null && item.getResourceId() > 0) {
            ps.setInt(8, item.getResourceId());
        } else {
            ps.setNull(8, Types.INTEGER);
        }
        ps.setString(9, item.getStatus());
        ps.setString(10, item.getNotes());
    }

    private ScheduleItem mapRow(ResultSet rs) throws SQLException {
        ScheduleItem item = new ScheduleItem();
        item.setScheduleId(rs.getInt("schedule_id"));
        item.setEventId(rs.getInt("event_id"));
        item.setEventName(rs.getString("event_name"));
        item.setTaskTitle(rs.getString("task_title"));
        item.setScheduleDate(SqlTypeUtil.getLocalDate(rs, "schedule_date"));
        item.setStartTime(SqlTypeUtil.getLocalTime(rs, "start_time"));
        item.setEndTime(SqlTypeUtil.getLocalTime(rs, "end_time"));
        int vid = rs.getInt("venue_id");
        item.setVenueId(rs.wasNull() ? null : vid);
        item.setVenueName(rs.getString("venue_name"));
        int vnid = rs.getInt("vendor_id");
        item.setVendorId(rs.wasNull() ? null : vnid);
        item.setVendorName(rs.getString("vendor_name"));
        int rid = rs.getInt("resource_id");
        item.setResourceId(rs.wasNull() ? null : rid);
        item.setResourceName(rs.getString("resource_name"));
        item.setStatus(rs.getString("status"));
        item.setNotes(rs.getString("notes"));
        return item;
    }
}
