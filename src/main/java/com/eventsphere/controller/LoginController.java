package com.eventsphere.controller;

import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.config.DatabaseInitializer;
import com.eventsphere.service.AuthService;
import com.eventsphere.view.DatabaseSetupDialog;
import com.eventsphere.view.IconUtil;
import com.eventsphere.view.SceneManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

/**
 * Controller for the Authentication / Login screen.
 */
public class LoginController {

    @FXML private StackPane heroLogoBox;
    @FXML private TextField identifierField;
    @FXML private PasswordField passwordField;
    @FXML private TextField visiblePasswordField;
    @FXML private Button togglePasswordBtn;
    @FXML private Label errorBanner;
    @FXML private Label dbStatusLabel;
    @FXML private Button loginButton;

    private final AuthService authService = new AuthService();
    private boolean passwordVisible = false;

    @FXML
    public void initialize() {
        heroLogoBox.getChildren().setAll(IconUtil.createColoredIcon(IconUtil.SPARKLES, 22, Color.WHITE));
        togglePasswordBtn.setGraphic(IconUtil.createColoredIcon(IconUtil.EYE, 15, Color.web("#64748B")));
        loginButton.setGraphic(IconUtil.createColoredIcon(IconUtil.CHECK_CIRCLE, 16, Color.WHITE));

        visiblePasswordField.textProperty().bindBidirectional(passwordField.textProperty());
        refreshDatabaseStatus();
    }

    @FXML
    private void handleTogglePassword() {
        passwordVisible = !passwordVisible;
        visiblePasswordField.setVisible(passwordVisible);
        visiblePasswordField.setManaged(passwordVisible);
        passwordField.setVisible(!passwordVisible);
        passwordField.setManaged(!passwordVisible);
        togglePasswordBtn.setText(passwordVisible ? "Hide" : "Show");
        togglePasswordBtn.setGraphic(IconUtil.createColoredIcon(
                passwordVisible ? IconUtil.EYE_OFF : IconUtil.EYE, 15, Color.web("#64748B")));
    }

    @FXML
    private void fillAdminCredentials() {
        identifierField.setText("admin");
        passwordField.setText("Admin@123");
        clearError();
    }

    @FXML
    private void fillOrganizerCredentials() {
        identifierField.setText("organizer");
        passwordField.setText("Organizer@123");
        clearError();
    }

    @FXML
    private void handleLogin() {
        clearError();
        if (!DatabaseConnection.testConnection() || !DatabaseInitializer.isSchemaReady()) {
            showError("Database is not initialized. Click 'Database Setup' above to initialize SQLite.");
            return;
        }
        try {
            authService.login(identifierField.getText(), passwordField.getText());
            SceneManager.showMainShell();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showError(ex.getMessage());
        } catch (Exception ex) {
            showError("Authentication failed: " + ex.getMessage());
        }
    }

    @FXML
    private void handleDatabaseSetup() {
        boolean initialized = DatabaseSetupDialog.show(SceneManager.getPrimaryStage());
        refreshDatabaseStatus();
        if (initialized) {
            clearError();
        }
    }

    private void refreshDatabaseStatus() {
        boolean connected = DatabaseConnection.testConnection() && DatabaseInitializer.isSchemaReady();
        dbStatusLabel.getStyleClass().removeAll("db-status-pill-ok", "db-status-pill-warn");
        if (connected) {
            dbStatusLabel.setText("● SQLite Connected");
            dbStatusLabel.getStyleClass().add("db-status-pill-ok");
        } else {
            dbStatusLabel.setText("Database Setup Required");
            dbStatusLabel.getStyleClass().add("db-status-pill-warn");
        }
    }

    private void showError(String message) {
        errorBanner.setText(message);
        errorBanner.setVisible(true);
        errorBanner.setManaged(true);
    }

    private void clearError() {
        errorBanner.setText("");
        errorBanner.setVisible(false);
        errorBanner.setManaged(false);
    }
}
