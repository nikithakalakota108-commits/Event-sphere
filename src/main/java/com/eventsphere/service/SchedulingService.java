package com.eventsphere.service;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.dao.ResourceDao;
import com.eventsphere.dao.ScheduleDao;
import com.eventsphere.model.EventResource;
import com.eventsphere.model.Resource;
import com.eventsphere.model.ScheduleItem;
import com.eventsphere.validation.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.TreeMap;

/**
 * Business service for Event Scheduling and Resource Allocation.
 * Demonstrates Java data structures (TreeMap, PriorityQueue) for timeline ordering and conflict detection.
 */
public class SchedulingService {

    private final ScheduleDao scheduleDao = new ScheduleDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<ScheduleItem> getSchedules(Integer eventId) throws SQLException {
        return scheduleDao.findSchedules(eventId);
    }

    /**
     * Groups timeline items chronologically by date using a TreeMap and sorts each day's tasks by start time.
     */
    public Map<LocalDate, List<ScheduleItem>> getTimelineGroupedByDate(Integer eventId) throws SQLException {
        List<ScheduleItem> items = scheduleDao.findSchedules(eventId);
        Map<LocalDate, List<ScheduleItem>> timeline = new TreeMap<>();
        for (ScheduleItem item : items) {
            timeline.computeIfAbsent(item.getScheduleDate(), d -> new ArrayList<>()).add(item);
        }
        timeline.values().forEach(dayList -> dayList.sort(Comparator.comparing(ScheduleItem::getStartTime)));
        return timeline;
    }

    /**
     * Returns the next upcoming scheduled tasks prioritized by earliest date and start time via PriorityQueue.
     */
    public List<ScheduleItem> getUpcomingTasksQueue(Integer eventId, int limit) throws SQLException {
        List<ScheduleItem> all = scheduleDao.findSchedules(eventId);
        PriorityQueue<ScheduleItem> pq = new PriorityQueue<>(
                Comparator.comparing(ScheduleItem::getScheduleDate).thenComparing(ScheduleItem::getStartTime));
        for (ScheduleItem item : all) {
            if (!"Completed".equalsIgnoreCase(item.getStatus())) {
                pq.offer(item);
            }
        }
        List<ScheduleItem> ordered = new ArrayList<>();
        while (!pq.isEmpty() && ordered.size() < limit) {
            ordered.add(pq.poll());
        }
        return ordered;
    }

    /**
     * Detects venue, vendor, or resource time-slot collisions against existing schedules.
     */
    public List<String> detectConflicts(ScheduleItem candidate, List<ScheduleItem> existingItems) {
        List<String> conflicts = new ArrayList<>();
        for (ScheduleItem other : existingItems) {
            if (candidate.getScheduleId() > 0 && candidate.getScheduleId() == other.getScheduleId()) {
                continue;
            }
            if (!Objects.equals(candidate.getScheduleDate(), other.getScheduleDate())) {
                continue;
            }
            boolean overlaps = candidate.getStartTime().isBefore(other.getEndTime())
                    && other.getStartTime().isBefore(candidate.getEndTime());
            if (!overlaps) {
                continue;
            }

            if (candidate.getVenueId() != null && candidate.getVenueId() > 0
                    && Objects.equals(candidate.getVenueId(), other.getVenueId())) {
                conflicts.add("Venue conflict with task '" + other.getTaskTitle() + "' ("
                        + other.getStartTime() + "-" + other.getEndTime() + ")");
            }
            if (candidate.getVendorId() != null && candidate.getVendorId() > 0
                    && Objects.equals(candidate.getVendorId(), other.getVendorId())) {
                conflicts.add("Vendor conflict with task '" + other.getTaskTitle() + "' ("
                        + other.getStartTime() + "-" + other.getEndTime() + ")");
            }
            if (candidate.getResourceId() != null && candidate.getResourceId() > 0
                    && Objects.equals(candidate.getResourceId(), other.getResourceId())) {
                conflicts.add("Resource conflict with task '" + other.getTaskTitle() + "' ("
                        + other.getStartTime() + "-" + other.getEndTime() + ")");
            }
        }
        return conflicts;
    }

    public ScheduleItem createScheduleItem(ScheduleItem item) throws SQLException {
        validateScheduleItem(item);
        List<String> conflicts = detectConflicts(item, scheduleDao.findSchedules(null));
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException(String.join("; ", conflicts));
        }
        ScheduleItem created = scheduleDao.create(item);
        logService.log("CREATE_SCHEDULE", "Scheduling",
                "Scheduled task '" + created.getTaskTitle() + "' on " + created.getScheduleDate());
        return created;
    }

    public void updateScheduleItem(ScheduleItem item) throws SQLException {
        validateScheduleItem(item);
        List<String> conflicts = detectConflicts(item, scheduleDao.findSchedules(null));
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException(String.join("; ", conflicts));
        }
        scheduleDao.update(item);
        logService.log("UPDATE_SCHEDULE", "Scheduling", "Updated schedule task '" + item.getTaskTitle() + "'");
    }

    public void deleteScheduleItem(int scheduleId, String title) throws SQLException {
        scheduleDao.delete(scheduleId);
        logService.log("DELETE_SCHEDULE", "Scheduling", "Deleted schedule task '" + title + "'");
    }

    public List<Resource> getAllResources() throws SQLException {
        return resourceDao.findAll();
    }

    public Resource createResource(Resource resource) throws SQLException {
        validateResource(resource);
        Resource created = resourceDao.create(resource);
        logService.log("CREATE_RESOURCE", "Resources", "Added resource: " + created.getResourceName());
        return created;
    }

    public void updateResource(Resource resource) throws SQLException {
        validateResource(resource);
        resourceDao.update(resource);
        logService.log("UPDATE_RESOURCE", "Resources", "Updated resource: " + resource.getResourceName());
    }

    public void deleteResource(int resourceId, String name) throws SQLException {
        resourceDao.delete(resourceId);
        logService.log("DELETE_RESOURCE", "Resources", "Deleted resource: " + name);
    }

    public List<EventResource> getResourceAllocations(Integer eventId) throws SQLException {
        return resourceDao.findAllocations(eventId);
    }

    public void allocateResource(int eventId, Resource resource, int quantity, String notes) throws SQLException {
        if (eventId <= 0 || resource == null) {
            throw new IllegalArgumentException("Please select an event and a resource.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Allocation quantity must be greater than zero.");
        }
        int usedElsewhere = resourceDao.getAllocatedQuantityForOverlappingEvents(resource.getResourceId(), eventId);
        int available = resource.getTotalQuantity() - usedElsewhere;
        if (quantity > available) {
            throw new IllegalStateException(
                    "Insufficient inventory for '" + resource.getResourceName() + "': requested " + quantity
                    + ", but only " + Math.max(0, available) + " available during this event window.");
        }

        DatabaseConnection.executeInTransaction(conn -> {
            resourceDao.allocateToEvent(conn, eventId, resource.getResourceId(), quantity, notes);
            logService.log(conn, "ALLOCATE_RESOURCE", "Resources",
                    "Allocated " + quantity + "x '" + resource.getResourceName() + "' to event #" + eventId);
            return null;
        });
    }

    public void removeResourceAllocation(int eventResourceId) throws SQLException {
        resourceDao.removeAllocation(eventResourceId);
        logService.log("DEALLOCATE_RESOURCE", "Resources", "Removed resource allocation #" + eventResourceId);
    }

    private void validateScheduleItem(ScheduleItem item) {
        if (item.getEventId() <= 0) {
            throw new IllegalArgumentException("Please select an event.");
        }
        ValidationUtil.requireNonBlank(item.getTaskTitle(), "Task Title");
        ValidationUtil.validateScheduleWindow(item.getScheduleDate(), item.getScheduleDate(),
                item.getStartTime(), item.getEndTime());
        ValidationUtil.requireNonBlank(item.getStatus(), "Status");
    }

    private void validateResource(Resource resource) {
        ValidationUtil.requireNonBlank(resource.getResourceName(), "Resource Name");
        ValidationUtil.requireNonBlank(resource.getResourceType(), "Resource Type");
        if (resource.getTotalQuantity() <= 0) {
            throw new IllegalArgumentException("Total quantity must be at least 1.");
        }
        if (resource.getUnitCost() == null || resource.getUnitCost().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Unit cost cannot be negative.");
        }
    }
}
