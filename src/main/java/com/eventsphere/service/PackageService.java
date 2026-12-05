package com.eventsphere.service;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.dao.BudgetDao;
import com.eventsphere.dao.EventDao;
import com.eventsphere.dao.ResourceDao;
import com.eventsphere.dao.ServicePackageDao;
import com.eventsphere.model.Budget;
import com.eventsphere.model.Event;
import com.eventsphere.model.Resource;
import com.eventsphere.model.ServicePackage;
import com.eventsphere.validation.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Business service for Service Packages (Basic, Premium, Custom) and their impact on event budgets & resources.
 */
public class PackageService {

    private final ServicePackageDao packageDao = new ServicePackageDao();
    private final EventDao eventDao = new EventDao();
    private final BudgetDao budgetDao = new BudgetDao();
    private final ResourceDao resourceDao = new ResourceDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<ServicePackage> getAllPackages() throws SQLException {
        return packageDao.findAll();
    }

    public ServicePackage createPackage(ServicePackage pkg) throws SQLException {
        validatePackage(pkg);
        ServicePackage created = packageDao.create(pkg);
        logService.log("CREATE_PACKAGE", "Packages", "Created package: " + created.getPackageName());
        return created;
    }

    public void updatePackage(ServicePackage pkg) throws SQLException {
        validatePackage(pkg);
        packageDao.update(pkg);
        logService.log("UPDATE_PACKAGE", "Packages", "Updated package: " + pkg.getPackageName());
    }

    public void deletePackage(int packageId, String name) throws SQLException {
        packageDao.delete(packageId);
        logService.log("DELETE_PACKAGE", "Packages", "Deleted package: " + name);
    }

    /**
     * Applies a service package and optional custom service configuration to an event,
     * adjusting the event's budget/package cost and allocating default package resources atomically.
     */
    public void applyPackageToEvent(int eventId, int packageId, String customServices, BigDecimal customAddonCost) throws SQLException {
        Event event = eventDao.findById(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Selected event not found."));
        ServicePackage pkg = packageDao.findById(packageId)
                .orElseThrow(() -> new IllegalArgumentException("Selected service package not found."));

        BigDecimal addon = customAddonCost == null ? BigDecimal.ZERO : customAddonCost;
        if (addon.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Custom add-on cost cannot be negative.");
        }

        BigDecimal totalPackageCost = pkg.getBasePrice().add(addon);
        Optional<Budget> existingBudget = budgetDao.findByEventId(eventId);
        BigDecimal currentAllocated = existingBudget.map(Budget::getAllocatedAmount).orElse(event.getBudget());
        BigDecimal previousPkgCost = existingBudget.map(Budget::getPackageCost).orElse(BigDecimal.ZERO);

        // Adjust allocated budget by delta if current budget is smaller or replace package allocation delta
        BigDecimal delta = totalPackageCost.subtract(previousPkgCost);
        BigDecimal updatedBudget = currentAllocated.add(delta).max(totalPackageCost);

        DatabaseConnection.executeInTransaction(conn -> {
            eventDao.updatePackageAndBudget(conn, eventId, packageId, customServices, updatedBudget);
            budgetDao.upsertBudget(conn, eventId, updatedBudget, totalPackageCost,
                    "Package applied: " + pkg.getPackageName());

            if (pkg.getDefaultResources() != null && !pkg.getDefaultResources().isBlank()) {
                for (String token : pkg.getDefaultResources().split(",")) {
                    String[] pair = token.trim().split(":");
                    if (pair.length == 2) {
                        String resName = pair[0].trim();
                        try {
                            int qty = Integer.parseInt(pair[1].trim());
                            Optional<Resource> res = resourceDao.findByName(resName);
                            if (res.isPresent() && qty > 0) {
                                int safeQty = Math.min(qty, res.get().getTotalQuantity());
                                resourceDao.allocateToEvent(conn, eventId, res.get().getResourceId(), safeQty,
                                        "Included in " + pkg.getPackageName());
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }

            logService.log(conn, "APPLY_PACKAGE", "Packages",
                    "Applied package '" + pkg.getPackageName() + "' ($" + totalPackageCost + ") to event '"
                    + event.getEventName() + "', updated budget to $" + updatedBudget);
            return null;
        });
    }

    private void validatePackage(ServicePackage pkg) {
        ValidationUtil.requireNonBlank(pkg.getPackageName(), "Package Name");
        ValidationUtil.requireNonBlank(pkg.getCategory(), "Package Category");
        ValidationUtil.requireNonBlank(pkg.getIncludedServices(), "Included Services");
        if (pkg.getBasePrice() == null || pkg.getBasePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Base price cannot be negative.");
        }
    }
}
