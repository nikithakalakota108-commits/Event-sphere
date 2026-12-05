package com.eventsphere.model;

import java.math.BigDecimal;

/**
 * Represents a configurable service package (Basic, Premium, Custom).
 */
public class ServicePackage {
    private int packageId;
    private String packageName;
    private String category;
    private BigDecimal basePrice;
    private String includedServices;
    private String defaultResources;
    private String description;

    public ServicePackage() {
    }

    public int getPackageId() {
        return packageId;
    }

    public void setPackageId(int packageId) {
        this.packageId = packageId;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
    }

    public String getIncludedServices() {
        return includedServices;
    }

    public void setIncludedServices(String includedServices) {
        this.includedServices = includedServices;
    }

    public String getDefaultResources() {
        return defaultResources;
    }

    public void setDefaultResources(String defaultResources) {
        this.defaultResources = defaultResources;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public String toString() {
        return packageName + " (" + category + " - $" + basePrice + ")";
    }
}
