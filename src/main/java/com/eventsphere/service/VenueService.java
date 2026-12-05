package com.eventsphere.service;

import com.eventsphere.dao.VenueDao;
import com.eventsphere.model.Venue;
import com.eventsphere.validation.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Business service for Venue management and schedule conflict validation.
 */
public class VenueService {

    private final VenueDao venueDao = new VenueDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<Venue> getAllVenues() throws SQLException {
        return venueDao.findAll();
    }

    public List<Venue> searchVenues(String keyword, String status) throws SQLException {
        return venueDao.search(keyword, status);
    }

    public List<Venue> findAvailableVenues(LocalDate startDate, LocalDate endDate,
                                           LocalTime startTime, LocalTime endTime,
                                           Integer excludeEventId) throws SQLException {
        ValidationUtil.validateScheduleWindow(startDate, endDate, startTime, endTime);
        return venueDao.findAvailableForWindow(startDate, endDate, startTime, endTime, excludeEventId);
    }

    public Venue createVenue(Venue venue) throws SQLException {
        validateVenue(venue);
        Venue created = venueDao.create(venue);
        logService.log("CREATE_VENUE", "Venues", "Added venue: " + created.getVenueName());
        return created;
    }

    public void updateVenue(Venue venue) throws SQLException {
        validateVenue(venue);
        venueDao.update(venue);
        logService.log("UPDATE_VENUE", "Venues", "Updated venue: " + venue.getVenueName());
    }

    public void deleteVenue(int venueId, String venueName) throws SQLException {
        venueDao.delete(venueId);
        logService.log("DELETE_VENUE", "Venues", "Deleted venue: " + venueName);
    }

    private void validateVenue(Venue venue) {
        ValidationUtil.requireNonBlank(venue.getVenueName(), "Venue Name");
        ValidationUtil.requireNonBlank(venue.getLocation(), "Location");
        if (venue.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }
        if (venue.getPrice() == null || venue.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Venue price cannot be negative.");
        }
        ValidationUtil.requireNonBlank(venue.getAvailabilityStatus(), "Availability Status");
    }
}
