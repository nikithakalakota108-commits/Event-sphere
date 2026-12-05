package com.eventsphere.service;

import com.eventsphere.dao.VendorDao;
import com.eventsphere.model.Event;
import com.eventsphere.model.EventVendor;
import com.eventsphere.model.Vendor;
import com.eventsphere.validation.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/**
 * Business service for Vendor management and event-vendor assignment conflict checks.
 */
public class VendorService {

    private final VendorDao vendorDao = new VendorDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<Vendor> getAllVendors() throws SQLException {
        return vendorDao.findAll();
    }

    public List<Vendor> searchVendors(String keyword, String category) throws SQLException {
        return vendorDao.search(keyword, category);
    }

    public Vendor createVendor(Vendor vendor) throws SQLException {
        validateVendor(vendor);
        Vendor created = vendorDao.create(vendor);
        logService.log("CREATE_VENDOR", "Vendors", "Added vendor: " + created.getVendorName() + " (" + created.getCategory() + ")");
        return created;
    }

    public void updateVendor(Vendor vendor) throws SQLException {
        validateVendor(vendor);
        vendorDao.update(vendor);
        logService.log("UPDATE_VENDOR", "Vendors", "Updated vendor: " + vendor.getVendorName());
    }

    public void deleteVendor(int vendorId, String vendorName) throws SQLException {
        vendorDao.delete(vendorId);
        logService.log("DELETE_VENDOR", "Vendors", "Deleted vendor: " + vendorName);
    }

    public List<EventVendor> getAllAssignments() throws SQLException {
        return vendorDao.findAllAssignments();
    }

    public List<EventVendor> getAssignmentsForEvent(int eventId) throws SQLException {
        return vendorDao.findByEventId(eventId);
    }

    public void assignVendorToEvent(Event event, Vendor vendor, String notes, BigDecimal agreedPrice, String status) throws SQLException {
        if (event == null || vendor == null) {
            throw new IllegalArgumentException("Please select both an event and a vendor.");
        }
        if ("Unavailable".equalsIgnoreCase(vendor.getAvailability())) {
            throw new IllegalStateException("Vendor '" + vendor.getVendorName() + "' is currently marked Unavailable.");
        }
        if (agreedPrice == null || agreedPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Agreed price cannot be negative.");
        }

        boolean conflict = vendorDao.hasOverlappingAssignment(
                vendor.getVendorId(),
                event.getStartDate(),
                event.getEndDate(),
                event.getStartTime(),
                event.getEndTime(),
                event.getEventId()
        );
        if (conflict) {
            throw new IllegalStateException(
                    "Scheduling conflict: Vendor '" + vendor.getVendorName() + "' is already assigned to another overlapping event.");
        }

        EventVendor assignment = new EventVendor();
        assignment.setEventId(event.getEventId());
        assignment.setVendorId(vendor.getVendorId());
        assignment.setServiceNotes(notes == null ? "" : notes.trim());
        assignment.setAgreedPrice(agreedPrice);
        assignment.setAssignmentStatus(status == null || status.isBlank() ? "Assigned" : status);

        vendorDao.assignToEvent(assignment);
        logService.log("ASSIGN_VENDOR", "Vendors",
                "Assigned vendor '" + vendor.getVendorName() + "' to event '" + event.getEventName() + "'");
    }

    public void removeAssignment(int eventVendorId, String details) throws SQLException {
        vendorDao.removeAssignment(eventVendorId);
        logService.log("REMOVE_VENDOR_ASSIGNMENT", "Vendors", "Removed vendor assignment: " + details);
    }

    private void validateVendor(Vendor vendor) {
        ValidationUtil.requireNonBlank(vendor.getVendorName(), "Vendor Name");
        ValidationUtil.requireNonBlank(vendor.getContactInfo(), "Contact Information");
        ValidationUtil.requireNonBlank(vendor.getCategory(), "Category");
        if (vendor.getPrice() == null || vendor.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Vendor price cannot be negative.");
        }
        ValidationUtil.requireNonBlank(vendor.getAvailability(), "Availability");
    }
}
