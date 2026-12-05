package com.eventsphere.service;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.dao.BudgetDao;
import com.eventsphere.dao.EventDao;
import com.eventsphere.dao.ResourceDao;
import com.eventsphere.dao.ServicePackageDao;
import com.eventsphere.dao.VenueDao;
import com.eventsphere.model.DashboardStats;
import com.eventsphere.model.Event;
import com.eventsphere.model.Resource;
import com.eventsphere.model.ServicePackage;
import com.eventsphere.model.Venue;
import com.eventsphere.util.SessionManager;
import com.eventsphere.validation.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Business service for Event lifecycle, scheduling conflict checks, and transactional persistence.
 */
public class EventService {

    private final EventDao eventDao = new EventDao();
    private final VenueDao venueDao = new VenueDao();
    private final BudgetDao budgetDao = new BudgetDao();
    private final ServicePackageDao packageDao = new ServicePackageDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<Event> getAllEvents() throws SQLException {
        return eventDao.findAll();
    }

    public List<Event> searchEvents(String keyword, String status, String eventType) throws SQLException {
        return eventDao.searchAndFilter(keyword, status, eventType);
    }

    public List<Event> getUpcomingEvents(int limit) throws SQLException {
        return eventDao.findUpcoming(limit);
    }

    public List<Event> getRecentEvents(int limit) throws SQLException {
        return eventDao.findRecent(limit);
    }

    public Optional<Event> getEventById(int eventId) throws SQLException {
        return eventDao.findById(eventId);
    }

    public DashboardStats getDashboardStats() throws SQLException {
        return eventDao.fetchDashboardStats();
    }

    public Event createEvent(Event event) throws SQLException {
        validateEvent(event, null);
        if (event.getOrganizerId() == null) {
            event.setOrganizerId(SessionManager.getCurrentUserId());
        }

        ServicePackage selectedPkg = resolvePackage(event.getPackageId());
        BigDecimal pkgCost = selectedPkg != null ? selectedPkg.getBasePrice() : BigDecimal.ZERO;
        if (event.getBudget() == null || event.getBudget().compareTo(pkgCost) < 0) {
            if (event.getBudget() == null) {
                event.setBudget(pkgCost);
            }
        }

        return DatabaseConnection.executeInTransaction(conn -> {
            Event created = eventDao.create(conn, event);
            budgetDao.upsertBudget(conn, created.getEventId(), created.getBudget(), pkgCost,
                    "Initialized from Event creation");
            if (selectedPkg != null) {
                applyDefaultPackageResources(conn, created.getEventId(), selectedPkg);
            }
            logService.log(conn, "CREATE_EVENT", "Events",
                    "Created event '" + created.getEventName() + "' (" + created.getStartDate() + ")");
            return created;
        });
    }

    public void updateEvent(Event event) throws SQLException {
        validateEvent(event, event.getEventId());
        ServicePackage selectedPkg = resolvePackage(event.getPackageId());
        BigDecimal pkgCost = selectedPkg != null ? selectedPkg.getBasePrice() : BigDecimal.ZERO;

        DatabaseConnection.executeInTransaction(conn -> {
            eventDao.update(conn, event);
            budgetDao.upsertBudget(conn, event.getEventId(), event.getBudget(), pkgCost,
                    "Synchronized from Event update");
            logService.log(conn, "UPDATE_EVENT", "Events",
                    "Updated event '" + event.getEventName() + "' (Status=" + event.getStatus() + ")");
            return null;
        });
    }

    public void deleteEvent(int eventId, String eventName) throws SQLException {
        DatabaseConnection.executeInTransaction(conn -> {
            eventDao.delete(conn, eventId);
            logService.log(conn, "DELETE_EVENT", "Events", "Deleted event '" + eventName + "' (#" + eventId + ")");
            return null;
        });
    }

    private void validateEvent(Event event, Integer excludeEventId) throws SQLException {
        ValidationUtil.requireNonBlank(event.getEventName(), "Event Name");
        ValidationUtil.requireNonBlank(event.getEventType(), "Event Type");
        ValidationUtil.validateScheduleWindow(event.getStartDate(), event.getEndDate(), event.getStartTime(), event.getEndTime());

        if (event.getExpectedGuests() < 0) {
            throw new IllegalArgumentException("Expected guests cannot be negative.");
        }
        if (event.getBudget() == null || event.getBudget().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Budget cannot be negative.");
        }
        ValidationUtil.requireNonBlank(event.getStatus(), "Status");

        if (event.getVenueId() != null) {
            Optional<Venue> venueOpt = venueDao.findById(event.getVenueId());
            if (venueOpt.isEmpty()) {
                throw new IllegalArgumentException("Selected venue was not found.");
            }
            Venue venue = venueOpt.get();
            if ("Maintenance".equalsIgnoreCase(venue.getAvailabilityStatus())) {
                throw new IllegalStateException("Venue '" + venue.getVenueName() + "' is currently under Maintenance.");
            }
            if (event.getExpectedGuests() > venue.getCapacity()) {
                throw new IllegalArgumentException(
                        "Expected guests (" + event.getExpectedGuests() + ") exceeds venue '"
                        + venue.getVenueName() + "' capacity (" + venue.getCapacity() + ").");
            }
            if (!"Cancelled".equalsIgnoreCase(event.getStatus())) {
                boolean overlap = venueDao.hasOverlappingEvent(
                        venue.getVenueId(),
                        event.getStartDate(),
                        event.getEndDate(),
                        event.getStartTime(),
                        event.getEndTime(),
                        excludeEventId
                );
                if (overlap) {
                    throw new IllegalStateException(
                            "Venue conflict: '" + venue.getVenueName() + "' is already booked for an overlapping schedule.");
                }
            }
        }
    }

    private ServicePackage resolvePackage(Integer packageId) throws SQLException {
        if (packageId == null || packageId <= 0) {
            return null;
        }
        return packageDao.findById(packageId).orElse(null);
    }

    private void applyDefaultPackageResources(Connection conn, int eventId, ServicePackage pkg) throws SQLException {
        if (pkg.getDefaultResources() == null || pkg.getDefaultResources().isBlank()) {
            return;
        }
        String[] entries = pkg.getDefaultResources().split(",");
        for (String entry : entries) {
            String[] parts = entry.trim().split(":");
            if (parts.length == 2) {
                String resName = parts[0].trim();
                try {
                    int qty = Integer.parseInt(parts[1].trim());
                    Optional<Resource> resOpt = resourceDao.findByName(resName);
                    if (resOpt.isPresent() && qty > 0) {
                        int safeQty = Math.min(qty, resOpt.get().getTotalQuantity());
                        resourceDao.allocateToEvent(conn, eventId, resOpt.get().getResourceId(), safeQty,
                                "Auto-allocated from " + pkg.getPackageName());
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
    }
}
