package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents a resource allocated to a specific event.
 */
public class EventResource {
    private int eventResourceId;
    private int eventId;
    private String eventName;
    private int resourceId;
    private String resourceName;
    private String resourceType;
    private int quantityAllocated;
    private BigDecimal unitCost;
    private String notes;

    public EventResource() {
    }

    public int getEventResourceId() {
        return eventResourceId;
    }

    public void setEventResourceId(int eventResourceId) {
        this.eventResourceId = eventResourceId;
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

    public int getResourceId() {
        return resourceId;
    }

    public void setResourceId(int resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public int getQuantityAllocated() {
        return quantityAllocated;
    }

    public void setQuantityAllocated(int quantityAllocated) {
        this.quantityAllocated = quantityAllocated;
    }

    public BigDecimal getUnitCost() {
        return unitCost == null ? BigDecimal.ZERO : unitCost;
    }

    public void setUnitCost(BigDecimal unitCost) {
        this.unitCost = unitCost;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
