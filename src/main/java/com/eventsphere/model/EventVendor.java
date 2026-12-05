package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents the assignment of a Vendor to an Event.
 */
public class EventVendor {
    private int eventVendorId;
    private int eventId;
    private String eventName;
    private int vendorId;
    private String vendorName;
    private String vendorCategory;
    private String serviceNotes;
    private BigDecimal agreedPrice;
    private String assignmentStatus;

    public EventVendor() {
    }

    public int getEventVendorId() {
        return eventVendorId;
    }

    public void setEventVendorId(int eventVendorId) {
        this.eventVendorId = eventVendorId;
    }

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public String getEventName() {
        return eventName;
    }

    public void setEventName(String eventName) {
        this.eventName = eventName;
    }

    public int getVendorId() {
        return vendorId;
    }

    public void setVendorId(int vendorId) {
        this.vendorId = vendorId;
    }

    public String getVendorName() {
        return vendorName;
    }

    public void setVendorName(String vendorName) {
        this.vendorName = vendorName;
    }

    public String getVendorCategory() {
        return vendorCategory;
    }

    public void setVendorCategory(String vendorCategory) {
        this.vendorCategory = vendorCategory;
    }

    public String getServiceNotes() {
        return serviceNotes;
    }

    public void setServiceNotes(String serviceNotes) {
        this.serviceNotes = serviceNotes;
    }

    public BigDecimal getAgreedPrice() {
        return agreedPrice;
    }

    public void setAgreedPrice(BigDecimal agreedPrice) {
        this.agreedPrice = agreedPrice;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public void setAssignmentStatus(String assignmentStatus) {
        this.assignmentStatus = assignmentStatus;
    }
}
