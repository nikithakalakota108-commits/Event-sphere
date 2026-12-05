package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.Venue;
import com.eventsphere.util.SqlTypeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Venue inventory and schedule availability checks.
 */
public class VenueDao {

    public List<Venue> findAll() throws SQLException {
        return search(null, null);
    }

    public List<Venue> search(String keyword, String status) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT venue_id, venue_name, location, capacity, price, availability_status, description " +
                "FROM venues WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (venue_name LIKE ? OR location LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank() && !"All".equalsIgnoreCase(status)) {
            sql.append(" AND availability_status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY venue_name ASC");

        List<Venue> list = new ArrayList<>();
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

    public Optional<Venue> findById(int venueId) throws SQLException {
        String sql = "SELECT venue_id, venue_name, location, capacity, price, availability_status, description " +
                     "FROM venues WHERE venue_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<Venue> findAvailableForWindow(LocalDate startDate, LocalDate endDate,
                                              LocalTime startTime, LocalTime endTime,
                                              Integer excludeEventId) throws SQLException {
        String sql = "SELECT v.venue_id, v.venue_name, v.location, v.capacity, v.price, v.availability_status, v.description " +
                     "FROM venues v " +
                     "WHERE v.availability_status <> 'Maintenance' " +
                     "AND NOT EXISTS ( " +
                     "  SELECT 1 FROM events e " +
                     "  WHERE e.venue_id = v.venue_id " +
                     "    AND e.status <> 'Cancelled' " +
                     "    AND (? IS NULL OR e.event_id <> ?) " +
                     "    AND (e.start_date || ' ' || e.start_time) < (? || ' ' || ?) " +
                     "    AND (? || ' ' || ?) < (e.end_date || ' ' || e.end_time) " +
                     ") ORDER BY v.venue_name ASC";
        List<Venue> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (excludeEventId == null) {
                ps.setNull(1, Types.INTEGER);
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(1, excludeEventId);
                ps.setInt(2, excludeEventId);
            }
            ps.setString(3, SqlTypeUtil.formatDate(endDate));
            ps.setString(4, SqlTypeUtil.formatTime(endTime));
            ps.setString(5, SqlTypeUtil.formatDate(startDate));
            ps.setString(6, SqlTypeUtil.formatTime(startTime));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public boolean hasOverlappingEvent(int venueId, LocalDate startDate, LocalDate endDate,
                                       LocalTime startTime, LocalTime endTime,
                                       Integer excludeEventId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM events " +
                     "WHERE venue_id = ? " +
                     "  AND status <> 'Cancelled' " +
                     "  AND (? IS NULL OR event_id <> ?) " +
                     "  AND (start_date || ' ' || start_time) < (? || ' ' || ?) " +
                     "  AND (? || ' ' || ?) < (end_date || ' ' || end_time)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            if (excludeEventId == null) {
                ps.setNull(2, Types.INTEGER);
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(2, excludeEventId);
                ps.setInt(3, excludeEventId);
            }
            ps.setString(4, SqlTypeUtil.formatDate(endDate));
            ps.setString(5, SqlTypeUtil.formatTime(endTime));
            ps.setString(6, SqlTypeUtil.formatDate(startDate));
            ps.setString(7, SqlTypeUtil.formatTime(startTime));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public Venue create(Venue venue) throws SQLException {
        String sql = "INSERT INTO venues (venue_name, location, capacity, price, availability_status, description) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, venue.getVenueName());
            ps.setString(2, venue.getLocation());
            ps.setInt(3, venue.getCapacity());
            ps.setDouble(4, venue.getPrice().doubleValue());
            ps.setString(5, venue.getAvailabilityStatus());
            ps.setString(6, venue.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    venue.setVenueId(keys.getInt(1));
                }
            }
        }
        return venue;
    }

    public void update(Venue venue) throws SQLException {
        String sql = "UPDATE venues SET venue_name = ?, location = ?, capacity = ?, price = ?, " +
                     "availability_status = ?, description = ? WHERE venue_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, venue.getVenueName());
            ps.setString(2, venue.getLocation());
            ps.setInt(3, venue.getCapacity());
            ps.setDouble(4, venue.getPrice().doubleValue());
            ps.setString(5, venue.getAvailabilityStatus());
            ps.setString(6, venue.getDescription());
            ps.setInt(7, venue.getVenueId());
            ps.executeUpdate();
        }
    }

    public void delete(int venueId) throws SQLException {
        String sql = "DELETE FROM venues WHERE venue_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            ps.executeUpdate();
        }
    }

    private Venue mapRow(ResultSet rs) throws SQLException {
        Venue v = new Venue();
        v.setVenueId(rs.getInt("venue_id"));
        v.setVenueName(rs.getString("venue_name"));
        v.setLocation(rs.getString("location"));
        v.setCapacity(rs.getInt("capacity"));
        v.setPrice(SqlTypeUtil.getBigDecimal(rs, "price"));
        v.setAvailabilityStatus(rs.getString("availability_status"));
        v.setDescription(rs.getString("description"));
        return v;
    }
}
