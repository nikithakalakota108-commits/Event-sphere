package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.EventResource;
import com.eventsphere.model.Resource;
import com.eventsphere.util.SqlTypeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Equipment/Staff Resources and Event Resource Allocations.
 */
public class ResourceDao {

    public List<Resource> findAll() throws SQLException {
        String sql = "SELECT resource_id, resource_name, resource_type, total_quantity, unit_cost, description " +
                     "FROM resources ORDER BY resource_name ASC";
        List<Resource> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResource(rs));
            }
        }
        return list;
    }

    public Optional<Resource> findByName(String resourceName) throws SQLException {
        String sql = "SELECT resource_id, resource_name, resource_type, total_quantity, unit_cost, description " +
                     "FROM resources WHERE resource_name = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resourceName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapResource(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Resource create(Resource resource) throws SQLException {
        String sql = "INSERT INTO resources (resource_name, resource_type, total_quantity, unit_cost, description) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, resource.getResourceName());
            ps.setString(2, resource.getResourceType());
            ps.setInt(3, resource.getTotalQuantity());
            ps.setDouble(4, resource.getUnitCost().doubleValue());
            ps.setString(5, resource.getDescription());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    resource.setResourceId(keys.getInt(1));
                }
            }
        }
        return resource;
    }

    public void update(Resource resource) throws SQLException {
        String sql = "UPDATE resources SET resource_name = ?, resource_type = ?, total_quantity = ?, " +
                     "unit_cost = ?, description = ? WHERE resource_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, resource.getResourceName());
            ps.setString(2, resource.getResourceType());
            ps.setInt(3, resource.getTotalQuantity());
            ps.setDouble(4, resource.getUnitCost().doubleValue());
            ps.setString(5, resource.getDescription());
            ps.setInt(6, resource.getResourceId());
            ps.executeUpdate();
        }
    }

    public void delete(int resourceId) throws SQLException {
        String sql = "DELETE FROM resources WHERE resource_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, resourceId);
            ps.executeUpdate();
        }
    }

    public List<EventResource> findAllocations(Integer eventId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT er.event_resource_id, er.event_id, e.event_name, er.resource_id, r.resource_name, " +
                "r.resource_type, er.quantity_allocated, r.unit_cost, er.notes " +
                "FROM event_resources er " +
                "JOIN events e ON er.event_id = e.event_id " +
                "JOIN resources r ON er.resource_id = r.resource_id WHERE 1=1");
        if (eventId != null && eventId > 0) {
            sql.append(" AND er.event_id = ?");
        }
        sql.append(" ORDER BY e.start_date ASC, r.resource_name ASC");

        List<EventResource> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (eventId != null && eventId > 0) {
                ps.setInt(1, eventId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapAllocation(rs));
                }
            }
        }
        return list;
    }

    public int getAllocatedQuantityForOverlappingEvents(int resourceId, int targetEventId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(er.quantity_allocated), 0) " +
                     "FROM event_resources er " +
                     "JOIN events e1 ON er.event_id = e1.event_id " +
                     "JOIN events e2 ON e2.event_id = ? " +
                     "WHERE er.resource_id = ? " +
                     "  AND er.event_id <> ? " +
                     "  AND e1.status <> 'Cancelled' " +
                     "  AND (e1.start_date || ' ' || e1.start_time) < (e2.end_date || ' ' || e2.end_time) " +
                     "  AND (e2.start_date || ' ' || e2.start_time) < (e1.end_date || ' ' || e1.end_time)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, targetEventId);
            ps.setInt(2, resourceId);
            ps.setInt(3, targetEventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public void allocateToEvent(Connection conn, int eventId, int resourceId, int quantity, String notes) throws SQLException {
        String sql = "INSERT INTO event_resources (event_id, resource_id, quantity_allocated, notes) VALUES (?, ?, ?, ?) " +
                     "ON CONFLICT(event_id, resource_id) DO UPDATE SET " +
                     "quantity_allocated = excluded.quantity_allocated, notes = excluded.notes";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setInt(2, resourceId);
            ps.setInt(3, quantity);
            ps.setString(4, notes);
            ps.executeUpdate();
        }
    }

    public void removeAllocation(int eventResourceId) throws SQLException {
        String sql = "DELETE FROM event_resources WHERE event_resource_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventResourceId);
            ps.executeUpdate();
        }
    }

    private Resource mapResource(ResultSet rs) throws SQLException {
        Resource r = new Resource();
        r.setResourceId(rs.getInt("resource_id"));
        r.setResourceName(rs.getString("resource_name"));
        r.setResourceType(rs.getString("resource_type"));
        r.setTotalQuantity(rs.getInt("total_quantity"));
        r.setUnitCost(SqlTypeUtil.getBigDecimal(rs, "unit_cost"));
        r.setDescription(rs.getString("description"));
        return r;
    }

    private EventResource mapAllocation(ResultSet rs) throws SQLException {
        EventResource er = new EventResource();
        er.setEventResourceId(rs.getInt("event_resource_id"));
        er.setEventId(rs.getInt("event_id"));
        er.setEventName(rs.getString("event_name"));
        er.setResourceId(rs.getInt("resource_id"));
        er.setResourceName(rs.getString("resource_name"));
        er.setResourceType(rs.getString("resource_type"));
        er.setQuantityAllocated(rs.getInt("quantity_allocated"));
        er.setUnitCost(SqlTypeUtil.getBigDecimal(rs, "unit_cost"));
        er.setNotes(rs.getString("notes"));
        return er;
    }
}
