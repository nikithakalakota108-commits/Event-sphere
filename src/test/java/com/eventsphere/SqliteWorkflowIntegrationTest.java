package com.eventsphere;

import com.eventsphere.config.AppConfig;
import com.eventsphere.config.DatabaseInitializer;
import com.eventsphere.model.Budget;
import com.eventsphere.model.DashboardStats;
import com.eventsphere.model.Event;
import com.eventsphere.model.Expense;
import com.eventsphere.model.Guest;
import com.eventsphere.model.ServicePackage;
import com.eventsphere.model.User;
import com.eventsphere.model.Vendor;
import com.eventsphere.model.Venue;
import com.eventsphere.service.AuthService;
import com.eventsphere.service.BudgetService;
import com.eventsphere.service.EventService;
import com.eventsphere.service.GuestService;
import com.eventsphere.service.PackageService;
import com.eventsphere.service.ReportService;
import com.eventsphere.service.SchedulingService;
import com.eventsphere.service.VendorService;
import com.eventsphere.service.VenueService;
import com.eventsphere.util.SessionManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration test executing real SQLite JDBC transactions across all EventSphere services.
 */
class SqliteWorkflowIntegrationTest {

    @TempDir
    static Path tempDir;

    @BeforeAll
    static void setupDb() throws Exception {
        AppConfig.setOverrideDbPath(tempDir.resolve("test_eventsphere.db").toString());
        DatabaseInitializer.initializeDatabase(true);
    }

    @AfterAll
    static void tearDown() {
        SessionManager.logout();
        AppConfig.setOverrideDbPath(null);
    }

    @Test
    void fullEndToEndWorkflowWithConflictChecksAndReports() throws Exception {
        AuthService authService = new AuthService();
        User admin = authService.login("admin", "Admin@123");
        assertEquals("Administrator", admin.getRole());

        EventService eventService = new EventService();
        VenueService venueService = new VenueService();
        VendorService vendorService = new VendorService();
        GuestService guestService = new GuestService();
        BudgetService budgetService = new BudgetService();
        PackageService packageService = new PackageService();
        SchedulingService schedulingService = new SchedulingService();
        ReportService reportService = new ReportService();

        DashboardStats initialStats = eventService.getDashboardStats();
        assertTrue(initialStats.getTotalEvents() >= 4);
        assertTrue(initialStats.getTotalGuests() >= 6);
        assertTrue(initialStats.getTotalVendors() >= 6);

        Venue venue = venueService.getAllVenues().stream()
                .filter(v -> "Available".equals(v.getAvailabilityStatus()))
                .findFirst()
                .orElseThrow();

        // Create Event 1
        LocalDate eventDay = LocalDate.now().plusDays(40);
        Event ev1 = new Event();
        ev1.setEventName("Integration Tech Expo");
        ev1.setEventType("Conference");
        ev1.setStartDate(eventDay);
        ev1.setEndDate(eventDay);
        ev1.setStartTime(LocalTime.of(9, 0));
        ev1.setEndTime(LocalTime.of(16, 0));
        ev1.setVenueId(venue.getVenueId());
        ev1.setExpectedGuests(Math.min(40, venue.getCapacity()));
        ev1.setBudget(new BigDecimal("5000.00"));
        ev1.setStatus("Planned");
        Event createdEv1 = eventService.createEvent(ev1);
        assertTrue(createdEv1.getEventId() > 0);

        // Overlapping Event at same venue must be blocked
        Event overlappingEv = new Event();
        overlappingEv.setEventName("Double Booked Seminar");
        overlappingEv.setEventType("Seminar");
        overlappingEv.setStartDate(eventDay);
        overlappingEv.setEndDate(eventDay);
        overlappingEv.setStartTime(LocalTime.of(14, 0));
        overlappingEv.setEndTime(LocalTime.of(18, 0));
        overlappingEv.setVenueId(venue.getVenueId());
        overlappingEv.setExpectedGuests(20);
        overlappingEv.setBudget(new BigDecimal("1000.00"));
        overlappingEv.setStatus("Planned");
        assertThrows(IllegalStateException.class, () -> eventService.createEvent(overlappingEv));

        // Guest creation & assignment
        Guest g = new Guest();
        g.setFullName("Test Guest User");
        g.setEmail("test.guest@eventsphere.local");
        g.setPhoneNumber("+1-555-9999");
        Guest createdGuest = guestService.createGuest(g);
        guestService.assignGuestToEvent(createdEv1.getEventId(), createdGuest.getGuestId(), "Delivered", "Confirmed");
        assertFalse(guestService.getAssignments(createdEv1.getEventId(), null, "Confirmed").isEmpty());

        // Vendor assignment & overlap check
        Vendor vendor = vendorService.getAllVendors().get(0);
        vendorService.assignVendorToEvent(createdEv1, vendor, "Primary service", vendor.getPrice(), "Confirmed");
        assertEquals(1, vendorService.getAssignmentsForEvent(createdEv1.getEventId()).size());

        // Budget & Expense calculation
        Expense exp = new Expense();
        exp.setEventId(createdEv1.getEventId());
        exp.setTitle("Audio Setup");
        exp.setCategory("Audio and Lighting");
        exp.setAmount(new BigDecimal("1200.00"));
        exp.setExpenseDate(LocalDate.now());
        budgetService.addExpense(exp);

        Budget budget = budgetService.getBudgetForEvent(createdEv1.getEventId()).orElseThrow();
        assertEquals(0, new BigDecimal("1200.00").compareTo(budget.getTotalExpenses()));
        assertEquals(0, new BigDecimal("3800.00").compareTo(budget.getRemainingBudget()));

        // Apply Premium Package -> adjusts budget & allocates default resources
        ServicePackage premier = packageService.getAllPackages().stream()
                .filter(p -> "Premium Package".equals(p.getCategory()))
                .findFirst()
                .orElseThrow();
        packageService.applyPackageToEvent(createdEv1.getEventId(), premier.getPackageId(),
                "4K Live Stream", new BigDecimal("450.00"));
        assertFalse(schedulingService.getResourceAllocations(createdEv1.getEventId()).isEmpty());

        // Generate all report types
        for (String reportType : List.of("Event Summary Report", "Guest Report", "Vendor Report",
                "Budget Report", "Event Execution Report", "Activity History")) {
            ReportService.ReportTable table = reportService.generateReport(reportType);
            assertFalse(table.getHeaders().isEmpty());
        }
    }
}
