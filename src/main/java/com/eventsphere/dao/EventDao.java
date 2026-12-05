package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.DashboardStats;
import com.eventsphere.model.Event;
import com.eventsphere.util.SqlTypeUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data Access Object for Event CRUD, filtering, dashboard statistics, and transactional creation.
 */
public class EventDao {

    private static final String BASE_SELECT =
            "SELECT e.event_id, e.event_name, e.event_type, e.description, e.start_date, e.end_date, " +
            "e.start_time, e.end_time, e.venue_id, v.venue_name, e.expected_guests, e.budget, e.status, " +
            "e.organizer_id, u.full_name AS organizer_name, e.package_id, sp.package_name, e.custom_services " +
            "FROM events e " +
            "LEFT JOIN venues v ON e.venue_id = v.venue_id " +
            "LEFT JOIN users u ON e.organizer_id = u.user_id " +
            "LEFT JOIN service_packages sp ON e.package_id = sp.package_id ";

    public List<Event> findAll() throws SQLException {
        return searchAndFilter(null, null, null);
    }

    public List<Event> searchAndFilter(String keyword, String status, String eventType) throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (e.event_name LIKE ? OR e.description LIKE ? OR v.venue_name LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank() && !"All".equalsIgnoreCase(status)) {
            sql.append(" AND e.status = ?");
            params.add(status);
        }
        if (eventType != null && !eventType.isBlank() && !"All".equalsIgnoreCase(eventType)) {
            sql.append(" AND e.event_type = ?");
            params.add(eventType);
        }
        sql.append(" ORDER BY e.start_date ASC, e.start_time ASC");

        List<Event> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Event> findUpcoming(int limit) throws SQLException {
        String sql = BASE_SELECT +
                     "WHERE e.end_date >= date('now', 'localtime') AND e.status IN ('Planned', 'In Progress') " +
                     "ORDER BY e.start_date ASC, e.start_time ASC LIMIT ?";
        List<Event> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Event> findRecent(int limit) throws SQLException {
        String sql = BASE_SELECT + "ORDER BY e.created_at DESC, e.event_id DESC LIMIT ?";
        List<Event> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Optional<Event> findById(int eventId) throws SQLException {
        String sql = BASE_SELECT + "WHERE e.event_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Event create(Connection conn, Event event) throws SQLException {
        String sql = "INSERT INTO events (event_name, event_type, description, start_date, end_date, start_time, end_time, " +
                     "venue_id, expected_guests, budget, status, organizer_id, package_id, custom_services) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindEventParams(ps, event);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    event.setEventId(keys.getInt(1));
                }
            }
        }
        return event;
    }

    public void update(Connection conn, Event event) throws SQLException {
        String sql = "UPDATE events SET event_name = ?, event_type = ?, description = ?, start_date = ?, end_date = ?, " +
                     "start_time = ?, end_time = ?, venue_id = ?, expected_guests = ?, budget = ?, status = ?, " +
                     "organizer_id = ?, package_id = ?, custom_services = ?, updated_at = ? WHERE event_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindEventParams(ps, event);
            ps.setString(15, SqlTypeUtil.nowTimestamp());
            ps.setInt(16, event.getEventId());
            ps.executeUpdate();
        }
    }

    public void updatePackageAndBudget(Connection conn, int eventId, Integer packageId,
                                       String customServices, BigDecimal newBudget) throws SQLException {
        String sql = "UPDATE events SET package_id = ?, custom_services = ?, budget = ?, updated_at = ? WHERE event_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (packageId != null) {
                ps.setInt(1, packageId);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, customServices);
            ps.setDouble(3, newBudget.doubleValue());
            ps.setString(4, SqlTypeUtil.nowTimestamp());
            ps.setInt(5, eventId);
            ps.executeUpdate();
        }
    }

    public void delete(Connection conn, int eventId) throws SQLException {
        String sql = "DELETE FROM events WHERE event_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.executeUpdate();
        }
    }

    public DashboardStats fetchDashboardStats() throws SQLException {
        DashboardStats stats = new DashboardStats();
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) AS total, " +
                    "COALESCE(SUM(CASE WHEN end_date >= date('now', 'localtime') AND status IN ('Planned','In Progress') THEN 1 ELSE 0 END), 0) AS upcoming, " +
                    "COALESCE(SUM(CASE WHEN status = 'Completed' THEN 1 ELSE 0 END), 0) AS completed, " +
                    "COALESCE(SUM(budget), 0) AS total_budget " +
                    "FROM events");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalEvents(rs.getInt("total"));
                    stats.setUpcomingEvents(rs.getInt("upcoming"));
                    stats.setCompletedEvents(rs.getInt("completed"));
                    stats.setTotalBudget(SqlTypeUtil.getBigDecimal(rs, "total_budget"));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM guests");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalGuests(rs.getInt(1));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM vendors");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalVendors(rs.getInt(1));
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT COALESCE(SUM(amount), 0) AS total_exp FROM expenses");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stats.setTotalExpenses(SqlTypeUtil.getBigDecimal(rs, "total_exp"));
                }
            }

            Map<String, Integer> dist = new LinkedHashMap<>();
            try (PreparedStatement ps = conn.prepareStatement("SELECT status, COUNT(*) AS cnt FROM events GROUP BY status");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    dist.put(rs.getString("status"), rs.getInt("cnt"));
                }
            }
            stats.setStatusDistribution(dist);
        }
        return stats;
    }

    private void bindEventParams(PreparedStatement ps, Event event) throws SQLException {
        ps.setString(1, event.getEventName());
        ps.setString(2, event.getEventType());
        ps.setString(3, event.getDescription());
        ps.setString(4, SqlTypeUtil.formatDate(event.getStartDate()));
        ps.setString(5, SqlTypeUtil.formatDate(event.getEndDate()));
        ps.setString(6, SqlTypeUtil.formatTime(event.getStartTime()));
        ps.setString(7, SqlTypeUtil.formatTime(event.getEndTime()));
        if (event.getVenueId() != null) {
            ps.setInt(8, event.getVenueId());
        } else {
            ps.setNull(8, Types.INTEGER);
        }
        ps.setInt(9, event.getExpectedGuests());
        ps.setDouble(10, event.getBudget().doubleValue());
        ps.setString(11, event.getStatus());
        if (event.getOrganizerId() != null) {
            ps.setInt(12, event.getOrganizerId());
        } else {
            ps.setNull(12, Types.INTEGER);
        }
        if (event.getPackageId() != null) {
            ps.setInt(13, event.getPackageId());
        } else {
            ps.setNull(13, Types.INTEGER);
        }
        ps.setString(14, event.getCustomServices());
    }

    private Event mapRow(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.setEventId(rs.getInt("event_id"));
        e.setEventName(rs.getString("event_name"));
        e.setEventType(rs.getString("event_type"));
        e.setDescription(rs.getString("description"));
        e.setStartDate(SqlTypeUtil.getLocalDate(rs, "start_date"));
        e.setEndDate(SqlTypeUtil.getLocalDate(rs, "end_date"));
        e.setStartTime(SqlTypeUtil.getLocalTime(rs, "start_time"));
        e.setEndTime(SqlTypeUtil.getLocalTime(rs, "end_time"));
        int vid = rs.getInt("venue_id");
        e.setVenueId(rs.wasNull() ? null : vid);
        e.setVenueName(rs.getString("venue_name"));
        e.setExpectedGuests(rs.getInt("expected_guests"));
        e.setBudget(SqlTypeUtil.getBigDecimal(rs, "budget"));
        e.setStatus(rs.getString("status"));
        int oid = rs.getInt("organizer_id");
        e.setOrganizerId(rs.wasNull() ? null : oid);
        e.setOrganizerName(rs.getString("organizer_name"));
        int pid = rs.getInt("package_id");
        e.setPackageId(rs.wasNull() ? null : pid);
        e.setPackageName(rs.getString("package_name"));
        e.setCustomServices(rs.getString("custom_services"));
        return e;
    }
}
