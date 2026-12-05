package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.EventVendor;
import com.eventsphere.model.Vendor;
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
 * Data Access Object for Vendor profiles and event-vendor assignments.
 */
public class VendorDao {

    public List<Vendor> findAll() throws SQLException {
        return search(null, null);
    }

    public List<Vendor> search(String keyword, String category) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT vendor_id, vendor_name, contact_info, category, service_description, price, availability " +
                "FROM vendors WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (vendor_name LIKE ? OR contact_info LIKE ? OR service_description LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (category != null && !category.isBlank() && !"All".equalsIgnoreCase(category)) {
            sql.append(" AND category = ?");
            params.add(category);
        }
        sql.append(" ORDER BY vendor_name ASC");

        List<Vendor> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapVendor(rs));
                }
            }
        }
        return list;
    }

    public Optional<Vendor> findById(int vendorId) throws SQLException {
        String sql = "SELECT vendor_id, vendor_name, contact_info, category, service_description, price, availability " +
                     "FROM vendors WHERE vendor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapVendor(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Vendor create(Vendor vendor) throws SQLException {
        String sql = "INSERT INTO vendors (vendor_name, contact_info, category, service_description, price, availability) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, vendor.getVendorName());
            ps.setString(2, vendor.getContactInfo());
            ps.setString(3, vendor.getCategory());
            ps.setString(4, vendor.getServiceDescription());
            ps.setDouble(5, vendor.getPrice().doubleValue());
            ps.setString(6, vendor.getAvailability());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    vendor.setVendorId(keys.getInt(1));
                }
            }
        }
        return vendor;
    }

    public void update(Vendor vendor) throws SQLException {
        String sql = "UPDATE vendors SET vendor_name = ?, contact_info = ?, category = ?, service_description = ?, " +
                     "price = ?, availability = ? WHERE vendor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vendor.getVendorName());
            ps.setString(2, vendor.getContactInfo());
            ps.setString(3, vendor.getCategory());
            ps.setString(4, vendor.getServiceDescription());
            ps.setDouble(5, vendor.getPrice().doubleValue());
            ps.setString(6, vendor.getAvailability());
            ps.setInt(7, vendor.getVendorId());
            ps.executeUpdate();
        }
    }

    public void delete(int vendorId) throws SQLException {
        String sql = "DELETE FROM vendors WHERE vendor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.executeUpdate();
        }
    }

    public boolean hasOverlappingAssignment(int vendorId, LocalDate startDate, LocalDate endDate,
                                            LocalTime startTime, LocalTime endTime,
                                            Integer excludeEventId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM event_vendors ev " +
                     "JOIN events e ON ev.event_id = e.event_id " +
                     "WHERE ev.vendor_id = ? " +
                     "  AND ev.assignment_status <> 'Cancelled' " +
                     "  AND e.status <> 'Cancelled' " +
                     "  AND (? IS NULL OR e.event_id <> ?) " +
                     "  AND (e.start_date || ' ' || e.start_time) < (? || ' ' || ?) " +
                     "  AND (? || ' ' || ?) < (e.end_date || ' ' || e.end_time)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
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

    public List<EventVendor> findAllAssignments() throws SQLException {
        String sql = "SELECT ev.event_vendor_id, ev.event_id, e.event_name, ev.vendor_id, v.vendor_name, " +
                     "v.category, ev.service_notes, ev.agreed_price, ev.assignment_status " +
                     "FROM event_vendors ev " +
                     "JOIN events e ON ev.event_id = e.event_id " +
                     "JOIN vendors v ON ev.vendor_id = v.vendor_id " +
                     "ORDER BY e.start_date ASC, v.vendor_name ASC";
        List<EventVendor> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapAssignment(rs));
            }
        }
        return list;
    }

    public List<EventVendor> findByEventId(int eventId) throws SQLException {
        String sql = "SELECT ev.event_vendor_id, ev.event_id, e.event_name, ev.vendor_id, v.vendor_name, " +
                     "v.category, ev.service_notes, ev.agreed_price, ev.assignment_status " +
                     "FROM event_vendors ev " +
                     "JOIN events e ON ev.event_id = e.event_id " +
                     "JOIN vendors v ON ev.vendor_id = v.vendor_id " +
                     "WHERE ev.event_id = ? ORDER BY v.vendor_name ASC";
        List<EventVendor> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAssignment(rs));
                }
            }
        }
        return list;
    }

    public void assignToEvent(EventVendor assignment) throws SQLException {
        String sql = "INSERT INTO event_vendors (event_id, vendor_id, service_notes, agreed_price, assignment_status) " +
                     "VALUES (?, ?, ?, ?, ?) " +
                     "ON CONFLICT(event_id, vendor_id) DO UPDATE SET " +
                     "service_notes = excluded.service_notes, " +
                     "agreed_price = excluded.agreed_price, " +
                     "assignment_status = excluded.assignment_status";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, assignment.getEventId());
            ps.setInt(2, assignment.getVendorId());
            ps.setString(3, assignment.getServiceNotes());
            ps.setDouble(4, assignment.getAgreedPrice().doubleValue());
            ps.setString(5, assignment.getAssignmentStatus());
            ps.executeUpdate();
        }
    }

    public void removeAssignment(int eventVendorId) throws SQLException {
        String sql = "DELETE FROM event_vendors WHERE event_vendor_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventVendorId);
            ps.executeUpdate();
        }
    }

    private Vendor mapVendor(ResultSet rs) throws SQLException {
        Vendor v = new Vendor();
        v.setVendorId(rs.getInt("vendor_id"));
        v.setVendorName(rs.getString("vendor_name"));
        v.setContactInfo(rs.getString("contact_info"));
        v.setCategory(rs.getString("category"));
        v.setServiceDescription(rs.getString("service_description"));
        v.setPrice(SqlTypeUtil.getBigDecimal(rs, "price"));
        v.setAvailability(rs.getString("availability"));
        return v;
    }

    private EventVendor mapAssignment(ResultSet rs) throws SQLException {
        EventVendor ev = new EventVendor();
        ev.setEventVendorId(rs.getInt("event_vendor_id"));
        ev.setEventId(rs.getInt("event_id"));
        ev.setEventName(rs.getString("event_name"));
        ev.setVendorId(rs.getInt("vendor_id"));
        ev.setVendorName(rs.getString("vendor_name"));
        ev.setVendorCategory(rs.getString("category"));
        ev.setServiceNotes(rs.getString("service_notes"));
        ev.setAgreedPrice(SqlTypeUtil.getBigDecimal(rs, "agreed_price"));
        ev.setAssignmentStatus(rs.getString("assignment_status"));
        return ev;
    }
}
