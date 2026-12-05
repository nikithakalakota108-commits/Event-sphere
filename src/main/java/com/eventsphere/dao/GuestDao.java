package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.EventGuest;
import com.eventsphere.model.Guest;
import com.eventsphere.util.SqlTypeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Guests and Event-Guest invitation/RSVP tracking.
 */
public class GuestDao {

    public List<Guest> findAll() throws SQLException {
        return search(null);
    }

    public List<Guest> search(String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT guest_id, full_name, email, phone_number, organization, notes FROM guests WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (full_name LIKE ? OR email LIKE ? OR phone_number LIKE ? OR organization LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY full_name ASC");

        List<Guest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapGuest(rs));
                }
            }
        }
        return list;
    }

    public Optional<Guest> findByEmail(String email) throws SQLException {
        String sql = "SELECT guest_id, full_name, email, phone_number, organization, notes FROM guests WHERE email = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapGuest(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Guest create(Guest guest) throws SQLException {
        String sql = "INSERT INTO guests (full_name, email, phone_number, organization, notes) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, guest.getFullName());
            ps.setString(2, guest.getEmail());
            ps.setString(3, guest.getPhoneNumber());
            ps.setString(4, guest.getOrganization());
            ps.setString(5, guest.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    guest.setGuestId(keys.getInt(1));
                }
            }
        }
        return guest;
    }

    public void update(Guest guest) throws SQLException {
        String sql = "UPDATE guests SET full_name = ?, email = ?, phone_number = ?, organization = ?, notes = ? WHERE guest_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, guest.getFullName());
            ps.setString(2, guest.getEmail());
            ps.setString(3, guest.getPhoneNumber());
            ps.setString(4, guest.getOrganization());
            ps.setString(5, guest.getNotes());
            ps.setInt(6, guest.getGuestId());
            ps.executeUpdate();
        }
    }

    public void delete(int guestId) throws SQLException {
        String sql = "DELETE FROM guests WHERE guest_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, guestId);
            ps.executeUpdate();
        }
    }

    public List<EventGuest> findAssignments(Integer eventId, String keyword, String rsvpFilter) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT eg.event_guest_id, eg.event_id, e.event_name, eg.guest_id, g.full_name AS guest_name, " +
                "g.email AS guest_email, g.phone_number AS guest_phone, eg.invitation_status, eg.rsvp_status, " +
                "eg.invited_at, eg.responded_at " +
                "FROM event_guests eg " +
                "JOIN events e ON eg.event_id = e.event_id " +
                "JOIN guests g ON eg.guest_id = g.guest_id " +
                "WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (eventId != null && eventId > 0) {
            sql.append(" AND eg.event_id = ?");
            params.add(eventId);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (g.full_name LIKE ? OR g.email LIKE ? OR e.event_name LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (rsvpFilter != null && !rsvpFilter.isBlank() && !"All".equalsIgnoreCase(rsvpFilter)) {
            sql.append(" AND eg.rsvp_status = ?");
            params.add(rsvpFilter);
        }
        sql.append(" ORDER BY e.start_date ASC, g.full_name ASC");

        List<EventGuest> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapEventGuest(rs));
                }
            }
        }
        return list;
    }

    public void assignGuestToEvent(int eventId, int guestId, String invitationStatus, String rsvpStatus) throws SQLException {
        String sql = "INSERT INTO event_guests (event_id, guest_id, invitation_status, rsvp_status, invited_at, responded_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?) " +
                     "ON CONFLICT(event_id, guest_id) DO UPDATE SET " +
                     "invitation_status = excluded.invitation_status, " +
                     "rsvp_status = excluded.rsvp_status, " +
                     "invited_at = excluded.invited_at, " +
                     "responded_at = excluded.responded_at";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setInt(2, guestId);
            ps.setString(3, invitationStatus);
            ps.setString(4, rsvpStatus);
            String now = SqlTypeUtil.nowTimestamp();
            if ("Pending".equals(invitationStatus)) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, now);
            }
            if ("Pending".equals(rsvpStatus)) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, now);
            }
            ps.executeUpdate();
        }
    }

    public void updateAssignmentStatus(int eventGuestId, String invitationStatus, String rsvpStatus) throws SQLException {
        String sql = "UPDATE event_guests SET invitation_status = ?, rsvp_status = ?, " +
                     "invited_at = CASE WHEN ? <> 'Pending' AND invited_at IS NULL THEN datetime('now', 'localtime') ELSE invited_at END, " +
                     "responded_at = CASE WHEN ? <> 'Pending' THEN datetime('now', 'localtime') ELSE NULL END " +
                     "WHERE event_guest_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, invitationStatus);
            ps.setString(2, rsvpStatus);
            ps.setString(3, invitationStatus);
            ps.setString(4, rsvpStatus);
            ps.setInt(5, eventGuestId);
            ps.executeUpdate();
        }
    }

    public void removeAssignment(int eventGuestId) throws SQLException {
        String sql = "DELETE FROM event_guests WHERE event_guest_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventGuestId);
            ps.executeUpdate();
        }
    }

    private Guest mapGuest(ResultSet rs) throws SQLException {
        Guest g = new Guest();
        g.setGuestId(rs.getInt("guest_id"));
        g.setFullName(rs.getString("full_name"));
        g.setEmail(rs.getString("email"));
        g.setPhoneNumber(rs.getString("phone_number"));
        g.setOrganization(rs.getString("organization"));
        g.setNotes(rs.getString("notes"));
        return g;
    }

    private EventGuest mapEventGuest(ResultSet rs) throws SQLException {
        EventGuest eg = new EventGuest();
        eg.setEventGuestId(rs.getInt("event_guest_id"));
        eg.setEventId(rs.getInt("event_id"));
        eg.setEventName(rs.getString("event_name"));
        eg.setGuestId(rs.getInt("guest_id"));
        eg.setGuestName(rs.getString("guest_name"));
        eg.setGuestEmail(rs.getString("guest_email"));
        eg.setGuestPhone(rs.getString("guest_phone"));
        eg.setInvitationStatus(rs.getString("invitation_status"));
        eg.setRsvpStatus(rs.getString("rsvp_status"));
        eg.setInvitedAt(SqlTypeUtil.getLocalDateTime(rs, "invited_at"));
        eg.setRespondedAt(SqlTypeUtil.getLocalDateTime(rs, "responded_at"));
        return eg;
    }
}
