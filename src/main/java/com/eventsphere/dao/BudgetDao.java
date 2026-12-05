package com.eventsphere.dao;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.model.Budget;
import com.eventsphere.model.Expense;
import com.eventsphere.util.SqlTypeUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for Event Budgets and Expenses.
 */
public class BudgetDao {

    public List<Budget> findAllBudgets() throws SQLException {
        String sql = "SELECT COALESCE(b.budget_id, 0) AS budget_id, e.event_id, e.event_name, " +
                     "COALESCE(b.allocated_amount, e.budget) AS allocated_amount, " +
                     "COALESCE(b.package_cost, 0) AS package_cost, b.notes, " +
                     "COALESCE((SELECT SUM(ex.amount) FROM expenses ex WHERE ex.event_id = e.event_id), 0) AS total_expenses " +
                     "FROM events e " +
                     "LEFT JOIN budgets b ON b.event_id = e.event_id " +
                     "ORDER BY e.start_date ASC";
        List<Budget> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapBudget(rs));
            }
        }
        return list;
    }

    public Optional<Budget> findByEventId(int eventId) throws SQLException {
        String sql = "SELECT COALESCE(b.budget_id, 0) AS budget_id, e.event_id, e.event_name, " +
                     "COALESCE(b.allocated_amount, e.budget) AS allocated_amount, " +
                     "COALESCE(b.package_cost, 0) AS package_cost, b.notes, " +
                     "COALESCE((SELECT SUM(ex.amount) FROM expenses ex WHERE ex.event_id = e.event_id), 0) AS total_expenses " +
                     "FROM events e " +
                     "LEFT JOIN budgets b ON b.event_id = e.event_id " +
                     "WHERE e.event_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBudget(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void upsertBudget(Connection conn, int eventId, BigDecimal allocatedAmount, BigDecimal packageCost, String notes) throws SQLException {
        String sql = "INSERT INTO budgets (event_id, allocated_amount, package_cost, notes, updated_at) VALUES (?, ?, ?, ?, ?) " +
                     "ON CONFLICT(event_id) DO UPDATE SET " +
                     "allocated_amount = excluded.allocated_amount, " +
                     "package_cost = excluded.package_cost, " +
                     "notes = excluded.notes, " +
                     "updated_at = excluded.updated_at";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setDouble(2, allocatedAmount.doubleValue());
            ps.setDouble(3, packageCost.doubleValue());
            ps.setString(4, notes);
            ps.setString(5, SqlTypeUtil.nowTimestamp());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conn.prepareStatement("UPDATE events SET budget = ? WHERE event_id = ?")) {
            ps.setDouble(1, allocatedAmount.doubleValue());
            ps.setInt(2, eventId);
            ps.executeUpdate();
        }
    }

    public List<Expense> findExpensesByEvent(Integer eventId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT ex.expense_id, ex.event_id, e.event_name, ex.budget_id, ex.title, ex.category, " +
                "ex.amount, ex.expense_date, ex.notes " +
                "FROM expenses ex JOIN events e ON ex.event_id = e.event_id WHERE 1=1");
        if (eventId != null && eventId > 0) {
            sql.append(" AND ex.event_id = ?");
        }
        sql.append(" ORDER BY ex.expense_date DESC, ex.expense_id DESC");

        List<Expense> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (eventId != null && eventId > 0) {
                ps.setInt(1, eventId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapExpense(rs));
                }
            }
        }
        return list;
    }

    public Expense createExpense(Expense expense) throws SQLException {
        String sql = "INSERT INTO expenses (event_id, budget_id, title, category, amount, expense_date, notes) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, expense.getEventId());
            if (expense.getBudgetId() != null && expense.getBudgetId() > 0) {
                ps.setInt(2, expense.getBudgetId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, expense.getTitle());
            ps.setString(4, expense.getCategory());
            ps.setDouble(5, expense.getAmount().doubleValue());
            ps.setString(6, SqlTypeUtil.formatDate(expense.getExpenseDate()));
            ps.setString(7, expense.getNotes());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    expense.setExpenseId(keys.getInt(1));
                }
            }
        }
        return expense;
    }

    public void updateExpense(Expense expense) throws SQLException {
        String sql = "UPDATE expenses SET event_id = ?, title = ?, category = ?, amount = ?, expense_date = ?, notes = ? " +
                     "WHERE expense_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expense.getEventId());
            ps.setString(2, expense.getTitle());
            ps.setString(3, expense.getCategory());
            ps.setDouble(4, expense.getAmount().doubleValue());
            ps.setString(5, SqlTypeUtil.formatDate(expense.getExpenseDate()));
            ps.setString(6, expense.getNotes());
            ps.setInt(7, expense.getExpenseId());
            ps.executeUpdate();
        }
    }

    public void deleteExpense(int expenseId) throws SQLException {
        String sql = "DELETE FROM expenses WHERE expense_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, expenseId);
            ps.executeUpdate();
        }
    }

    private Budget mapBudget(ResultSet rs) throws SQLException {
        Budget b = new Budget();
        b.setBudgetId(rs.getInt("budget_id"));
        b.setEventId(rs.getInt("event_id"));
        b.setEventName(rs.getString("event_name"));
        b.setAllocatedAmount(SqlTypeUtil.getBigDecimal(rs, "allocated_amount"));
        b.setPackageCost(SqlTypeUtil.getBigDecimal(rs, "package_cost"));
        b.setTotalExpenses(SqlTypeUtil.getBigDecimal(rs, "total_expenses"));
        b.setNotes(rs.getString("notes"));
        return b;
    }

    private Expense mapExpense(ResultSet rs) throws SQLException {
        Expense ex = new Expense();
        ex.setExpenseId(rs.getInt("expense_id"));
        ex.setEventId(rs.getInt("event_id"));
        ex.setEventName(rs.getString("event_name"));
        int bid = rs.getInt("budget_id");
        ex.setBudgetId(rs.wasNull() ? null : bid);
        ex.setTitle(rs.getString("title"));
        ex.setCategory(rs.getString("category"));
        ex.setAmount(SqlTypeUtil.getBigDecimal(rs, "amount"));
        ex.setExpenseDate(SqlTypeUtil.getLocalDate(rs, "expense_date"));
        ex.setNotes(rs.getString("notes"));
        return ex;
    }
}
