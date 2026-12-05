package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents budget allocation and calculated spend summary for an event.
 */
public class Budget {
    private int budgetId;
    private int eventId;
    private String eventName;
    private BigDecimal allocatedAmount;
    private BigDecimal packageCost;
    private BigDecimal totalExpenses;
    private String notes;

    public Budget() {
    }

    public int getBudgetId() {
        return budgetId;
    }

    public void setBudgetId(int budgetId) {
        this.budgetId = budgetId;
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

    public BigDecimal getAllocatedAmount() {
        return allocatedAmount == null ? BigDecimal.ZERO : allocatedAmount;
    }

    public void setAllocatedAmount(BigDecimal allocatedAmount) {
        this.allocatedAmount = allocatedAmount;
    }

    public BigDecimal getPackageCost() {
        return packageCost == null ? BigDecimal.ZERO : packageCost;
    }

    public void setPackageCost(BigDecimal packageCost) {
        this.packageCost = packageCost;
    }

    public BigDecimal getTotalExpenses() {
        return totalExpenses == null ? BigDecimal.ZERO : totalExpenses;
    }

    public void setTotalExpenses(BigDecimal totalExpenses) {
        this.totalExpenses = totalExpenses;
    }

    public BigDecimal getRemainingBudget() {
        return getAllocatedAmount().subtract(getTotalExpenses());
    }

    public double getUtilizationRatio() {
        if (getAllocatedAmount().compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        return getTotalExpenses().doubleValue() / getAllocatedAmount().doubleValue();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
