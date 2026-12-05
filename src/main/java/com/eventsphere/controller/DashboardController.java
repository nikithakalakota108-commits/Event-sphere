package com.eventsphere.controller;

import com.eventsphere.model.ActivityLog;
import com.eventsphere.model.DashboardStats;
import com.eventsphere.model.Event;
import com.eventsphere.service.ActivityLogService;
import com.eventsphere.service.EventService;
import com.eventsphere.view.DialogHelper;
import com.eventsphere.view.IconUtil;
import com.eventsphere.view.StatusBadgeCell;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Controller for the primary Dashboard displaying live MySQL statistics, charts,
 * upcoming event calendar, recent events, and recent activity logs.
 */
public class DashboardController implements MainShellController.ShellAware {

    @FXML private Button refreshBtn;
    @FXML private Button createEventBtn;

    @FXML private Label totalEventsLbl;
    @FXML private Label upcomingEventsLbl;
    @FXML private Label completedEventsLbl;
    @FXML private Label totalGuestsLbl;
    @FXML private Label totalVendorsLbl;
    @FXML private Label totalBudgetLbl;
    @FXML private Label totalExpensesMetaLbl;

    @FXML private StackPane iconEventsBox;
    @FXML private StackPane iconUpcomingBox;
    @FXML private StackPane iconCompletedBox;
    @FXML private StackPane iconGuestsBox;
    @FXML private StackPane iconVendorsBox;
    @FXML private StackPane iconBudgetBox;

    @FXML private PieChart statusPieChart;
    @FXML private DatePicker calendarFilterDate;

    @FXML private TableView<Event> upcomingTable;
    @FXML private TableColumn<Event, String> upNameCol;
    @FXML private TableColumn<Event, String> upDateCol;
    @FXML private TableColumn<Event, String> upVenueCol;
    @FXML private TableColumn<Event, String> upStatusCol;

    @FXML private TableView<Event> recentEventsTable;
    @FXML private TableColumn<Event, String> recNameCol;
    @FXML private TableColumn<Event, String> recTypeCol;
    @FXML private TableColumn<Event, String> recBudgetCol;
    @FXML private TableColumn<Event, String> recStatusCol;

    @FXML private TableView<ActivityLog> activityTable;
    @FXML private TableColumn<ActivityLog, String> actUserCol;
    @FXML private TableColumn<ActivityLog, String> actModuleCol;
    @FXML private TableColumn<ActivityLog, String> actDetailsCol;
    @FXML private TableColumn<ActivityLog, String> actTimeCol;

    private final EventService eventService = new EventService();
    private final ActivityLogService logService = new ActivityLogService();
    private MainShellController shell;
    private List<Event> allUpcoming = List.of();

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        refreshBtn.setGraphic(IconUtil.createIcon(IconUtil.REFRESH, 14, "btn-icon"));
        createEventBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
        setupKpiIcons();
        setupTables();
        calendarFilterDate.valueProperty().addListener((obs, oldV, newV) -> applyCalendarDateFilter(newV));
        refreshDashboard();
    }

    private void setupKpiIcons() {
        Color purple = Color.web("#6D28D9");
        iconEventsBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.EVENTS, 18, purple));
        iconUpcomingBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.SCHEDULE, 18, purple));
        iconCompletedBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.PACKAGES, 18, purple));
        iconGuestsBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.GUESTS, 18, purple));
        iconVendorsBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.VENDORS, 18, purple));
        iconBudgetBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.BUDGET, 18, purple));
    }

    private void setupTables() {
        upNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        upDateCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getStartDate())));
        upVenueCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getVenueName() == null ? "Unassigned" : c.getValue().getVenueName()));
        upStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        upStatusCol.setCellFactory(StatusBadgeCell.forColumn());
        upcomingTable.setPlaceholder(DialogHelper.createEmptyState("No Upcoming Events", "Create a new event to see it on your calendar."));

        recNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        recTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventType()));
        recBudgetCol.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getBudget())));
        recStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        recStatusCol.setCellFactory(StatusBadgeCell.forColumn());
        recentEventsTable.setPlaceholder(DialogHelper.createEmptyState("No Events Recorded", "Events created in Event Management appear here."));

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd HH:mm");
        actUserCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        actModuleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getModule()));
        actDetailsCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDetails()));
        actTimeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCreatedAt() == null ? "" : c.getValue().getCreatedAt().format(fmt)));
        activityTable.setPlaceholder(DialogHelper.createEmptyState("No Activity Yet", "Actions performed in EventSphere are audited here."));
    }

    @FXML
    public void refreshDashboard() {
        try {
            DashboardStats stats = eventService.getDashboardStats();
            totalEventsLbl.setText(String.valueOf(stats.getTotalEvents()));
            upcomingEventsLbl.setText(String.valueOf(stats.getUpcomingEvents()));
            completedEventsLbl.setText(String.valueOf(stats.getCompletedEvents()));
            totalGuestsLbl.setText(String.valueOf(stats.getTotalGuests()));
            totalVendorsLbl.setText(String.valueOf(stats.getTotalVendors()));
            totalBudgetLbl.setText(formatMoney(stats.getTotalBudget()));
            totalExpensesMetaLbl.setText("Tracked expenses: " + formatMoney(stats.getTotalExpenses()));

            statusPieChart.getData().clear();
            for (Map.Entry<String, Integer> entry : stats.getStatusDistribution().entrySet()) {
                statusPieChart.getData().add(new PieChart.Data(entry.getKey() + " (" + entry.getValue() + ")", entry.getValue()));
            }

            allUpcoming = eventService.getUpcomingEvents(50);
            applyCalendarDateFilter(calendarFilterDate.getValue());

            recentEventsTable.setItems(FXCollections.observableArrayList(eventService.getRecentEvents(8)));
            activityTable.setItems(FXCollections.observableArrayList(logService.getRecentLogs(10)));
        } catch (Exception ex) {
            if (shell != null) {
                shell.showError("Dashboard Load Failed", ex.getMessage());
            }
        }
    }

    private void applyCalendarDateFilter(LocalDate date) {
        if (date == null) {
            upcomingTable.setItems(FXCollections.observableArrayList(allUpcoming));
            return;
        }
        List<Event> filtered = allUpcoming.stream()
                .filter(e -> !date.isBefore(e.getStartDate()) && !date.isAfter(e.getEndDate()))
                .toList();
        upcomingTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void clearCalendarDate() {
        calendarFilterDate.setValue(null);
    }

    @FXML
    private void goToEvents() {
        if (shell != null) {
            shell.openEvents();
        }
    }

    @FXML
    private void goToReports() {
        if (shell != null) {
            shell.openReports();
        }
    }

    private String formatMoney(BigDecimal val) {
        return String.format("$%,.2f", val == null ? BigDecimal.ZERO : val);
    }
}
