package com.eventsphere;

import com.eventsphere.model.ScheduleItem;
import com.eventsphere.service.SchedulingService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SchedulingServiceTest {

    @Test
    void detectsVenueVendorAndResourceConflicts() {
        SchedulingService service = new SchedulingService();
        LocalDate day = LocalDate.of(2026, 6, 15);

        ScheduleItem existing = new ScheduleItem();
        existing.setScheduleId(10);
        existing.setTaskTitle("Keynote AV Setup");
        existing.setScheduleDate(day);
        existing.setStartTime(LocalTime.of(9, 0));
        existing.setEndTime(LocalTime.of(11, 0));
        existing.setVenueId(1);
        existing.setVendorId(2);
        existing.setResourceId(3);

        ScheduleItem overlapping = new ScheduleItem();
        overlapping.setScheduleId(0);
        overlapping.setTaskTitle("Breakout Session");
        overlapping.setScheduleDate(day);
        overlapping.setStartTime(LocalTime.of(10, 30));
        overlapping.setEndTime(LocalTime.of(12, 0));
        overlapping.setVenueId(1);
        overlapping.setVendorId(2);
        overlapping.setResourceId(3);

        List<String> conflicts = service.detectConflicts(overlapping, List.of(existing));
        assertEquals(3, conflicts.size());

        // Self-update should not conflict with itself
        overlapping.setScheduleId(10);
        assertTrue(service.detectConflicts(overlapping, List.of(existing)).isEmpty());

        // Non-overlapping slot should have zero conflicts
        ScheduleItem later = new ScheduleItem();
        later.setScheduleId(0);
        later.setTaskTitle("Evening Reception");
        later.setScheduleDate(day);
        later.setStartTime(LocalTime.of(11, 0));
        later.setEndTime(LocalTime.of(13, 0));
        later.setVenueId(1);
        later.setVendorId(2);
        later.setResourceId(3);
        assertTrue(service.detectConflicts(later, List.of(existing)).isEmpty());
    }
}
