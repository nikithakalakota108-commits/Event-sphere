package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents a service vendor supporting events.
 */
public class Vendor {
    private int vendorId;
    private String vendorName;
    private String contactInfo;
    private String category;
    private String serviceDescription;
    private BigDecimal price;
    private String availability;

    public Vendor() {
    }

    public Vendor(int vendorId, String vendorName, String contactInfo, String category, String serviceDescription, BigDecimal price, String availability) {
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.contactInfo = contactInfo;
        this.category = category;
        this.serviceDescription = serviceDescription;
        this.price = price;
        this.availability = availability;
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

    public String getContactInfo() {
        return contactInfo;
    }

    public void setContactInfo(String contactInfo) {
        this.contactInfo = contactInfo;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getServiceDescription() {
        return serviceDescription;
    }

    public void setServiceDescription(String serviceDescription) {
        this.serviceDescription = serviceDescription;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getAvailability() {
        return availability;
    }

    public void setAvailability(String availability) {
        this.availability = availability;
    }

    @Override
    public String toString() {
        return vendorName + " [" + category + "]";
    }
}
