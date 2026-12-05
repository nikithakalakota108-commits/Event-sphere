package com.eventsphere.controller;

import com.eventsphere.model.Budget;
import com.eventsphere.model.Event;
import com.eventsphere.model.Expense;
import com.eventsphere.service.BudgetService;
import com.eventsphere.service.EventService;
import com.eventsphere.validation.ValidationUtil;
import com.eventsphere.view.DialogHelper;
import com.eventsphere.view.IconUtil;
import com.eventsphere.view.SceneManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller for Budget Management: event budget configuration, expense CRUD,
 * remaining balance & utilization calculations, and JavaFX budget charts.
 */
public class BudgetController implements MainShellController.ShellAware {

    @FXML private Button setBudgetBtn;
    @FXML private Button editExpBtn;
    @FXML private Button delExpBtn;
    @FXML private Button addExpBtn;

    @FXML private ComboBox<Event> eventSelectorCombo;
    @FXML private Label totalBudgetLbl;
    @FXML private Label totalExpensesLbl;
    @FXML private Label remainingBudgetLbl;
    @FXML private Label remainingMetaLbl;
    @FXML private Label utilizationPctLbl;
    @FXML private Label packageCostMetaLbl;
    @FXML private ProgressBar utilizationBar;

    @FXML private PieChart expensePieChart;
    @FXML private BarChart<String, Number> budgetBarChart;

    @FXML private Label expenseCountLabel;
    @FXML private TableView<Expense> expensesTable;
    @FXML private TableColumn<Expense, String> exIdCol;
    @FXML private TableColumn<Expense, String> exEventCol;
    @FXML private TableColumn<Expense, String> exTitleCol;
    @FXML private TableColumn<Expense, String> exCatCol;
    @FXML private TableColumn<Expense, String> exAmountCol;
    @FXML private TableColumn<Expense, String> exDateCol;
    @FXML private TableColumn<Expense, String> exNotesCol;

    private final BudgetService budgetService = new BudgetService();
    private final EventService eventService = new EventService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        setBudgetBtn.setGraphic(IconUtil.createIcon(IconUtil.BUDGET, 14, "btn-icon"));
        editExpBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        delExpBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addExpBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));

        exIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getExpenseId())));
        exEventCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        exTitleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        exCatCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        exAmountCol.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getAmount())));
        exDateCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getExpenseDate())));
        exNotesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getNotes() == null ? "" : c.getValue().getNotes()));
        expensesTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Expenses Recorded", "Click '+ Add Expense' to track event expenditures."));

        loadEventsIntoSelector();
        eventSelectorCombo.valueProperty().addListener((o, a, b) -> refreshBudgetData());
        refreshBudgetData();
    }

    private void loadEventsIntoSelector() {
        try {
            Event all = new Event();
            all.setEventId(0);
            all.setEventName("All Events (Portfolio Summary)");
            List<Event> list = new java.util.ArrayList<>();
            list.add(all);
            list.addAll(eventService.getAllEvents());
            eventSelectorCombo.setItems(FXCollections.observableArrayList(list));
            eventSelectorCombo.getSelectionModel().selectFirst();
        } catch (Exception ex) {
            notifyError("Event Load Error", ex.getMessage());
        }
    }

    private void refreshBudgetData() {
        try {
            Event selected = eventSelectorCombo.getValue();
            Integer eventId = (selected != null && selected.getEventId() > 0) ? selected.getEventId() : null;

            List<Budget> allBudgets = budgetService.getAllBudgets();
            List<Expense> expenses = budgetService.getExpenses(eventId);

            BigDecimal totalAlloc = BigDecimal.ZERO;
            BigDecimal totalSpent = BigDecimal.ZERO;
            BigDecimal pkgCost = BigDecimal.ZERO;

            if (eventId == null) {
                for (Budget b : allBudgets) {
                    totalAlloc = totalAlloc.add(b.getAllocatedAmount());
                    totalSpent = totalSpent.add(b.getTotalExpenses());
                    pkgCost = pkgCost.add(b.getPackageCost());
                }
            } else {
                Budget b = budgetService.getBudgetForEvent(eventId).orElse(new Budget());
                totalAlloc = b.getAllocatedAmount();
                totalSpent = b.getTotalExpenses();
                pkgCost = b.getPackageCost();
            }

            BigDecimal remaining = totalAlloc.subtract(totalSpent);
            double ratio = totalAlloc.compareTo(BigDecimal.ZERO) > 0
                    ? totalSpent.doubleValue() / totalAlloc.doubleValue()
                    : 0.0;

            totalBudgetLbl.setText(formatMoney(totalAlloc));
            totalExpensesLbl.setText(formatMoney(totalSpent));
            remainingBudgetLbl.setText(formatMoney(remaining));
            remainingMetaLbl.setText(remaining.compareTo(BigDecimal.ZERO) < 0 ? "Over budget!" : "Available balance");
            utilizationPctLbl.setText(String.format("%.1f%%", ratio * 100));
            utilizationBar.setProgress(Math.min(1.0, Math.max(0.0, ratio)));
            utilizationBar.getStyleClass().remove("progress-bar-danger");
            if (ratio > 1.0) {
                utilizationBar.getStyleClass().add("progress-bar-danger");
            }
            packageCostMetaLbl.setText("Package allocation: " + formatMoney(pkgCost));

            expensesTable.setItems(FXCollections.observableArrayList(expenses));
            expenseCountLabel.setText(expenses.size() + " expenses");

            updateCharts(expenses, allBudgets);
        } catch (Exception ex) {
            notifyError("Budget Refresh Error", ex.getMessage());
        }
    }

    private void updateCharts(List<Expense> expenses, List<Budget> allBudgets) {
        Map<String, Double> catTotals = new LinkedHashMap<>();
        for (Expense ex : expenses) {
            catTotals.merge(ex.getCategory(), ex.getAmount().doubleValue(), Double::sum);
        }
        expensePieChart.getData().clear();
        catTotals.forEach((cat, val) ->
                expensePieChart.getData().add(new PieChart.Data(cat + " ($" + String.format("%,.0f", val) + ")", val)));

        budgetBarChart.getData().clear();
        XYChart.Series<String, Number> allocSeries = new XYChart.Series<>();
        allocSeries.setName("Allocated");
        XYChart.Series<String, Number> spentSeries = new XYChart.Series<>();
        spentSeries.setName("Expenses");

        for (Budget b : allBudgets) {
            String label = b.getEventName().length() > 16
                    ? b.getEventName().substring(0, 14) + ".."
                    : b.getEventName();
            allocSeries.getData().add(new XYChart.Data<>(label, b.getAllocatedAmount()));
            spentSeries.getData().add(new XYChart.Data<>(label, b.getTotalExpenses()));
        }
        budgetBarChart.getData().add(allocSeries);
        budgetBarChart.getData().add(spentSeries);
    }

    @FXML
    private void handleSetBudget() {
        try {
            List<Event> events = eventService.getAllEvents();
            if (events.isEmpty()) {
                notifyError("No Events", "Create an event before setting a budget.");
                return;
            }
            Event current = eventSelectorCombo.getValue();
            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle("Set Event Budget");
            dialog.setHeaderText("Configure total budget allocation for an event");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType saveType = new ButtonType("Save Budget", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

            ComboBox<Event> evCombo = new ComboBox<>(FXCollections.observableArrayList(events));
            if (current != null && current.getEventId() > 0) {
                events.stream().filter(e -> e.getEventId() == current.getEventId()).findFirst().ifPresent(evCombo::setValue);
            } else {
                evCombo.getSelectionModel().selectFirst();
            }

            Budget initial = budgetService.getBudgetForEvent(evCombo.getValue().getEventId()).orElse(new Budget());
            TextField allocField = new TextField(initial.getAllocatedAmount().toPlainString());
            TextField pkgField = new TextField(initial.getPackageCost().toPlainString());
            TextField notesField = new TextField(initial.getNotes() == null ? "" : initial.getNotes());

            evCombo.valueProperty().addListener((o, a, b) -> {
                if (b != null) {
                    try {
                        Budget bd = budgetService.getBudgetForEvent(b.getEventId()).orElse(new Budget());
                        allocField.setText(bd.getAllocatedAmount().toPlainString());
                        pkgField.setText(bd.getPackageCost().toPlainString());
                        notesField.setText(bd.getNotes() == null ? "" : bd.getNotes());
                    } catch (Exception ignored) {
                    }
                }
            });

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event *:"), evCombo);
            grid.addRow(1, new Label("Allocated Budget ($) *:"), allocField);
            grid.addRow(2, new Label("Package Cost ($):"), pkgField);
            grid.addRow(3, new Label("Notes:"), notesField);
            dialog.getDialogPane().setContent(new VBox(grid));

            Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    BigDecimal alloc = ValidationUtil.parseNonNegativeAmount(allocField.getText(), "Allocated Budget");
                    BigDecimal pkg = ValidationUtil.parseNonNegativeAmount(pkgField.getText(), "Package Cost");
                    budgetService.saveBudget(evCombo.getValue().getEventId(), alloc, pkg, notesField.getText().trim());
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Budget Error", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == saveType);
            if (dialog.showAndWait().orElse(false)) {
                refreshBudgetData();
                notifySuccess("Budget Updated", "Event budget saved to database.");
            }
        } catch (Exception ex) {
            notifyError("Budget Dialog Error", ex.getMessage());
        }
    }

    @FXML
    private void handleAddExpense() {
        showExpenseFormDialog(null);
    }

    @FXML
    private void handleEditExpense() {
        Expense selected = expensesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Expense Selected", "Select an expense row to edit.");
            return;
        }
        showExpenseFormDialog(selected);
    }

    @FXML
    private void handleDeleteExpense() {
        Expense selected = expensesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Expense Selected", "Select an expense row to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Expense", selected.getTitle())) {
            try {
                budgetService.deleteExpense(selected.getExpenseId(), selected.getTitle());
                refreshBudgetData();
                notifySuccess("Expense Deleted", "Expense removed and budget recalculated.");
            } catch (Exception ex) {
                notifyError("Delete Expense Failed", ex.getMessage());
            }
        }
    }

    private void showExpenseFormDialog(Expense existing) {
        try {
            List<Event> events = eventService.getAllEvents();
            if (events.isEmpty()) {
                notifyError("No Events", "Create an event before logging expenses.");
                return;
            }
            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle(existing == null ? "Add Expense" : "Edit Expense");
            dialog.setHeaderText(existing == null ? "Record a new event expense" : "Update '" + existing.getTitle() + "'");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType saveType = new ButtonType("Save Expense", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

            ComboBox<Event> evCombo = new ComboBox<>(FXCollections.observableArrayList(events));
            if (existing != null) {
                events.stream().filter(e -> e.getEventId() == existing.getEventId()).findFirst().ifPresent(evCombo::setValue);
            } else {
                Event scope = eventSelectorCombo.getValue();
                if (scope != null && scope.getEventId() > 0) {
                    events.stream().filter(e -> e.getEventId() == scope.getEventId()).findFirst().ifPresent(evCombo::setValue);
                } else {
                    evCombo.getSelectionModel().selectFirst();
                }
            }

            TextField titleField = new TextField(existing != null ? existing.getTitle() : "");
            ComboBox<String> catCombo = new ComboBox<>(FXCollections.observableArrayList(
                    "Venue", "Catering", "Audio and Lighting", "Decoration", "Photography", "Transportation", "Equipment", "Marketing", "Other"));
            catCombo.setValue(existing != null ? existing.getCategory() : "Venue");
            TextField amountField = new TextField(existing != null ? existing.getAmount().toPlainString() : "500.00");
            DatePicker datePicker = new DatePicker(existing != null ? existing.getExpenseDate() : LocalDate.now());
            TextField notesField = new TextField(existing != null && existing.getNotes() != null ? existing.getNotes() : "");

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event *:"), evCombo);
            grid.addRow(1, new Label("Expense Title *:"), titleField);
            grid.addRow(2, new Label("Category *:"), catCombo);
            grid.addRow(3, new Label("Amount ($) *:"), amountField);
            grid.addRow(4, new Label("Date *:"), datePicker);
            grid.addRow(5, new Label("Notes:"), notesField);
            VBox box = new VBox(grid);
            box.setPrefWidth(450);
            dialog.getDialogPane().setContent(box);

            Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    Expense exObj = existing != null ? existing : new Expense();
                    exObj.setEventId(evCombo.getValue().getEventId());
                    exObj.setTitle(titleField.getText().trim());
                    exObj.setCategory(catCombo.getValue());
                    exObj.setAmount(ValidationUtil.parseNonNegativeAmount(amountField.getText(), "Amount"));
                    exObj.setExpenseDate(datePicker.getValue());
                    exObj.setNotes(notesField.getText().trim());
                    if (existing == null) {
                        budgetService.addExpense(exObj);
                    } else {
                        budgetService.updateExpense(exObj);
                    }
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Expense Validation Error", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == saveType);
            if (dialog.showAndWait().orElse(false)) {
                refreshBudgetData();
                notifySuccess("Expense Saved", "Expense recorded and budget updated.");
            }
        } catch (Exception ex) {
            notifyError("Expense Dialog Error", ex.getMessage());
        }
    }

    private String formatMoney(BigDecimal val) {
        return String.format("$%,.2f", val == null ? BigDecimal.ZERO : val);
    }

    private void notifySuccess(String title, String msg) {
        if (shell != null) {
            shell.showSuccess(title, msg);
        }
    }

    private void notifyError(String title, String msg) {
        if (shell != null) {
            shell.showError(title, msg);
        }
    }
}
