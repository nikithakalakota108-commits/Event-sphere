package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents a physical or virtual event venue.
 */
public class Venue {
    private int venueId;
    private String venueName;
    private String location;
    private int capacity;
    private BigDecimal price;
    private String availabilityStatus;
    private String description;

    public Venue() {
    }

    public Venue(int venueId, String venueName, String location, int capacity, BigDecimal price, String availabilityStatus, String description) {
        this.venueId = venueId;
        this.venueName = venueName;
        this.location = location;
        this.capacity = capacity;
        this.price = price;
        this.availabilityStatus = availabilityStatus;
        this.description = description;
    }

    public int getVenueId() {
        return venueId;
    }

    public void setVenueId(int venueId) {
        this.venueId = venueId;
    }

    public String getVenueName() {
        return venueName;
    }

    public void setVenueName(String venueName) {
        this.venueName = venueName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return venueName + " (Cap: " + capacity + ")";
    }
}
