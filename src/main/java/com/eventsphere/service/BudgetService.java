package com.eventsphere.service;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.dao.BudgetDao;
import com.eventsphere.model.Budget;
import com.eventsphere.model.Expense;
import com.eventsphere.validation.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Business service for Budget allocation, expense tracking, and utilization analysis.
 */
public class BudgetService {

    private final BudgetDao budgetDao = new BudgetDao();
    private final ActivityLogService logService = new ActivityLogService();

    public List<Budget> getAllBudgets() throws SQLException {
        return budgetDao.findAllBudgets();
    }

    public Optional<Budget> getBudgetForEvent(int eventId) throws SQLException {
        return budgetDao.findByEventId(eventId);
    }

    public void saveBudget(int eventId, BigDecimal allocatedAmount, BigDecimal packageCost, String notes) throws SQLException {
        if (eventId <= 0) {
            throw new IllegalArgumentException("Please select an event.");
        }
        if (allocatedAmount == null || allocatedAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Allocated budget cannot be negative.");
        }
        BigDecimal safePkgCost = packageCost == null ? BigDecimal.ZERO : packageCost;

        DatabaseConnection.executeInTransaction(conn -> {
            budgetDao.upsertBudget(conn, eventId, allocatedAmount, safePkgCost, notes);
            logService.log(conn, "UPDATE_BUDGET", "Budgets",
                    "Set budget for event #" + eventId + " to $" + allocatedAmount);
            return null;
        });
    }

    public List<Expense> getExpenses(Integer eventId) throws SQLException {
        return budgetDao.findExpensesByEvent(eventId);
    }

    public Expense addExpense(Expense expense) throws SQLException {
        validateExpense(expense);
        Optional<Budget> b = budgetDao.findByEventId(expense.getEventId());
        b.ifPresent(budget -> {
            if (budget.getBudgetId() > 0) {
                expense.setBudgetId(budget.getBudgetId());
            }
        });
        Expense created = budgetDao.createExpense(expense);
        logService.log("ADD_EXPENSE", "Budgets",
                "Added expense '" + created.getTitle() + "' ($" + created.getAmount() + ") for event #" + created.getEventId());
        return created;
    }

    public void updateExpense(Expense expense) throws SQLException {
        validateExpense(expense);
        budgetDao.updateExpense(expense);
        logService.log("UPDATE_EXPENSE", "Budgets",
                "Updated expense '" + expense.getTitle() + "' ($" + expense.getAmount() + ")");
    }

    public void deleteExpense(int expenseId, String title) throws SQLException {
        budgetDao.deleteExpense(expenseId);
        logService.log("DELETE_EXPENSE", "Budgets", "Deleted expense '" + title + "'");
    }

    private void validateExpense(Expense expense) {
        if (expense.getEventId() <= 0) {
            throw new IllegalArgumentException("Please select an event for this expense.");
        }
        ValidationUtil.requireNonBlank(expense.getTitle(), "Expense Title");
        ValidationUtil.requireNonBlank(expense.getCategory(), "Category");
        if (expense.getAmount() == null || expense.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Expense amount must be greater than zero.");
        }
        if (expense.getExpenseDate() == null) {
            throw new IllegalArgumentException("Expense date is required.");
        }
    }
}
