package com.eventsphere.service;

import com.eventsphere.dao.GuestDao;
import com.eventsphere.model.EventGuest;
import com.eventsphere.model.Guest;
import com.eventsphere.validation.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Business service for Guest directory, event invitations, and RSVP confirmations.
 */
public class GuestService {

    private final GuestDao guestDao = new GuestDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<Guest> getAllGuests() throws SQLException {
        return guestDao.findAll();
    }

    public List<Guest> searchGuests(String keyword) throws SQLException {
        return guestDao.search(keyword);
    }

    public Guest createGuest(Guest guest) throws SQLException {
        validateGuest(guest);
        Optional<Guest> existing = guestDao.findByEmail(guest.getEmail().trim().toLowerCase());
        if (existing.isPresent()) {
            throw new IllegalArgumentException("A guest with email '" + guest.getEmail() + "' already exists.");
        }
        guest.setEmail(guest.getEmail().trim().toLowerCase());
        Guest created = guestDao.create(guest);
        logService.log("CREATE_GUEST", "Guests", "Added guest: " + created.getFullName());
        return created;
    }

    public void updateGuest(Guest guest) throws SQLException {
        validateGuest(guest);
        guest.setEmail(guest.getEmail().trim().toLowerCase());
        Optional<Guest> existing = guestDao.findByEmail(guest.getEmail());
        if (existing.isPresent() && existing.get().getGuestId() != guest.getGuestId()) {
            throw new IllegalArgumentException("Another guest already uses email '" + guest.getEmail() + "'.");
        }
        guestDao.update(guest);
        logService.log("UPDATE_GUEST", "Guests", "Updated guest: " + guest.getFullName());
    }

    public void deleteGuest(int guestId, String guestName) throws SQLException {
        guestDao.delete(guestId);
        logService.log("DELETE_GUEST", "Guests", "Deleted guest: " + guestName);
    }

    public List<EventGuest> getAssignments(Integer eventId, String keyword, String rsvpFilter) throws SQLException {
        return guestDao.findAssignments(eventId, keyword, rsvpFilter);
    }

    public void assignGuestToEvent(int eventId, int guestId, String invitationStatus, String rsvpStatus) throws SQLException {
        if (eventId <= 0 || guestId <= 0) {
            throw new IllegalArgumentException("Please select both an event and a guest.");
        }
        String inv = (invitationStatus == null || invitationStatus.isBlank()) ? "Pending" : invitationStatus;
        String rsvp = (rsvpStatus == null || rsvpStatus.isBlank()) ? "Pending" : rsvpStatus;
        guestDao.assignGuestToEvent(eventId, guestId, inv, rsvp);
        logService.log("ASSIGN_GUEST", "Guests",
                "Assigned guest #" + guestId + " to event #" + eventId + " (Invitation=" + inv + ", RSVP=" + rsvp + ")");
    }

    public void updateAssignmentStatus(int eventGuestId, String invitationStatus, String rsvpStatus) throws SQLException {
        guestDao.updateAssignmentStatus(eventGuestId, invitationStatus, rsvpStatus);
        logService.log("UPDATE_RSVP", "Guests",
                "Updated invitation #" + eventGuestId + " -> Invitation=" + invitationStatus + ", RSVP=" + rsvpStatus);
    }

    public void removeAssignment(int eventGuestId) throws SQLException {
        guestDao.removeAssignment(eventGuestId);
        logService.log("REMOVE_GUEST_EVENT", "Guests", "Removed guest assignment #" + eventGuestId);
    }

    private void validateGuest(Guest guest) {
        ValidationUtil.requireNonBlank(guest.getFullName(), "Full Name");
        ValidationUtil.validateEmail(guest.getEmail());
        ValidationUtil.validatePhone(guest.getPhoneNumber());
    }
}
