package com.eventsphere.controller;

import com.eventsphere.model.User;
import com.eventsphere.service.AuthService;
import com.eventsphere.util.SessionManager;
import com.eventsphere.view.DatabaseSetupDialog;
import com.eventsphere.view.IconUtil;
import com.eventsphere.view.NotificationToast;
import com.eventsphere.view.SceneManager;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.util.List;

/**
 * Main application layout controller with sidebar navigation, role-based menu visibility,
 * top bar user context, and smooth animated module transitions.
 */
public class MainShellController {

    public interface ShellAware {
        void setShellController(MainShellController shell);
    }

    @FXML private StackPane rootStack;
    @FXML private StackPane sidebarLogoBox;
    @FXML private StackPane contentArea;
    @FXML private Label pageTitleLabel;
    @FXML private Label pageSubtitleLabel;
    @FXML private Label userInitialsLabel;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleBadge;

    @FXML private Button navDashboard;
    @FXML private Button navEvents;
    @FXML private Button navGuests;
    @FXML private Button navVenues;
    @FXML private Button navVendors;
    @FXML private Button navBudgets;
    @FXML private Button navScheduling;
    @FXML private Button navPackages;
    @FXML private Button navReports;
    @FXML private Button navUsers;
    @FXML private Button logoutBtn;
    @FXML private Button dbConfigBtn;
    @FXML private Button quickEventsBtn;

    private final AuthService authService = new AuthService();
    private List<Button> navButtons;

    @FXML
    public void initialize() {
        navButtons = List.of(navDashboard, navEvents, navGuests, navVenues, navVendors,
                navBudgets, navScheduling, navPackages, navReports, navUsers);

        setupSidebarIcons();
        populateCurrentUser();
        openDashboard();
    }

    private void setupSidebarIcons() {
        sidebarLogoBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.SPARKLES, 19, Color.WHITE));
        navDashboard.setGraphic(IconUtil.createIcon(IconUtil.DASHBOARD, 17, "nav-icon"));
        navEvents.setGraphic(IconUtil.createIcon(IconUtil.EVENTS, 17, "nav-icon"));
        navGuests.setGraphic(IconUtil.createIcon(IconUtil.GUESTS, 17, "nav-icon"));
        navVenues.setGraphic(IconUtil.createIcon(IconUtil.VENUES, 17, "nav-icon"));
        navVendors.setGraphic(IconUtil.createIcon(IconUtil.VENDORS, 17, "nav-icon"));
        navBudgets.setGraphic(IconUtil.createIcon(IconUtil.BUDGET, 17, "nav-icon"));
        navScheduling.setGraphic(IconUtil.createIcon(IconUtil.SCHEDULE, 17, "nav-icon"));
        navPackages.setGraphic(IconUtil.createIcon(IconUtil.PACKAGES, 17, "nav-icon"));
        navReports.setGraphic(IconUtil.createIcon(IconUtil.REPORTS, 17, "nav-icon"));
        navUsers.setGraphic(IconUtil.createIcon(IconUtil.USERS, 17, "nav-icon"));
        logoutBtn.setGraphic(IconUtil.createIcon(IconUtil.LOGOUT, 17, "nav-icon"));
        quickEventsBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
    }

    private void populateCurrentUser() {
        User user = SessionManager.getCurrentUser();
        if (user != null) {
            userNameLabel.setText(user.getFullName());
            userRoleBadge.setText(user.getRole());
            userInitialsLabel.setText(extractInitials(user.getFullName()));
            boolean isAdmin = SessionManager.isAdmin();
            navUsers.setVisible(isAdmin);
            navUsers.setManaged(isAdmin);
            dbConfigBtn.setVisible(isAdmin);
            dbConfigBtn.setManaged(isAdmin);
        }
    }

    @FXML
    public void openDashboard() {
        loadModule("/fxml/dashboard.fxml", "Dashboard",
                "Real-time event metrics, calendar schedule, and recent activity", navDashboard);
    }

    @FXML
    public void openEvents() {
        loadModule("/fxml/events.fxml", "Event Management",
                "Create, schedule, filter, and coordinate events without venue conflicts", navEvents);
    }

    @FXML
    public void openGuests() {
        loadModule("/fxml/guests.fxml", "Guest & RSVP Management",
                "Maintain guest profiles, assign invitations, and track RSVP confirmations", navGuests);
    }

    @FXML
    public void openVenues() {
        loadModule("/fxml/venues.fxml", "Venue Management",
                "Manage venue capacity, pricing, availability status, and conflict checks", navVenues);
    }

    @FXML
    public void openVendors() {
        loadModule("/fxml/vendors.fxml", "Vendor Coordination",
                "Manage service providers and assign vendors cleanly to event schedules", navVendors);
    }

    @FXML
    public void openBudgets() {
        loadModule("/fxml/budgets.fxml", "Budget & Expense Tracking",
                "Allocate event budgets, log expenses, and monitor real-time utilization", navBudgets);
    }

    @FXML
    public void openScheduling() {
        loadModule("/fxml/scheduling.fxml", "Scheduling & Resource Allocation",
                "Manage event timelines, equipment allocation, and conflict detection", navScheduling);
    }

    @FXML
    public void openPackages() {
        loadModule("/fxml/packages.fxml", "Service Packages",
                "Configure Basic, Premium, and Custom packages influencing budgets & resources", navPackages);
    }

    @FXML
    public void openReports() {
        loadModule("/fxml/reports.fxml", "Reports & Activity Logs",
                "Generate operational reports, audit history, and export CSV or PDF files", navReports);
    }

    @FXML
    public void openUsers() {
        if (!SessionManager.isAdmin()) {
            showError("Access Denied", "Only Administrators can access User Account management.");
            return;
        }
        loadModule("/fxml/users.fxml", "User Account Administration",
                "Manage Administrator and Event Organizer accounts and permissions", navUsers);
    }

    @FXML
    private void handleDatabaseSetup() {
        if (DatabaseSetupDialog.show(SceneManager.getPrimaryStage())) {
            showSuccess("Database Updated", "SQLite configuration saved and verified.");
        }
    }

    @FXML
    private void handleLogout() {
        authService.logout();
        SceneManager.showLogin();
    }

    private void loadModule(String fxmlPath, String title, String subtitle, Button activeButton) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                throw new IllegalStateException("Module FXML missing: " + fxmlPath);
            }
            FXMLLoader loader = new FXMLLoader(url);
            Node view = loader.load();
            Object controller = loader.getController();
            if (controller instanceof ShellAware aware) {
                aware.setShellController(this);
            }

            pageTitleLabel.setText(title);
            pageSubtitleLabel.setText(subtitle);
            setActiveNav(activeButton);

            contentArea.getChildren().setAll(view);
            FadeTransition fade = new FadeTransition(Duration.millis(210), view);
            fade.setFromValue(0.35);
            fade.setToValue(1.0);

            TranslateTransition slide = new TranslateTransition(Duration.millis(210), view);
            slide.setFromY(8);
            slide.setToY(0);

            new ParallelTransition(fade, slide).play();
        } catch (IOException e) {
            showError("Navigation Error", "Unable to load screen: " + e.getMessage());
        }
    }

    private void setActiveNav(Button activeButton) {
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("nav-button-active");
        }
        if (activeButton != null && !activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }

    public void showSuccess(String title, String message) {
        NotificationToast.show(rootStack, NotificationToast.Type.SUCCESS, title, message);
    }

    public void showError(String title, String message) {
        NotificationToast.show(rootStack, NotificationToast.Type.ERROR, title, message);
    }

    public void showInfo(String title, String message) {
        NotificationToast.show(rootStack, NotificationToast.Type.INFO, title, message);
    }

    private String extractInitials(String name) {
        if (name == null || name.isBlank()) {
            return "U";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
}
