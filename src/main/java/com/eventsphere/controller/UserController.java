package com.eventsphere.controller;

import com.eventsphere.model.User;
import com.eventsphere.service.AuthService;
import com.eventsphere.view.DialogHelper;
import com.eventsphere.view.IconUtil;
import com.eventsphere.view.SceneManager;
import com.eventsphere.view.StatusBadgeCell;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Administrator-only controller for managing user accounts and roles.
 */
public class UserController implements MainShellController.ShellAware {

    @FXML private Button toggleUserBtn;
    @FXML private Button delUserBtn;
    @FXML private Button addUserBtn;

    @FXML private Label userCountLabel;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> uIdCol;
    @FXML private TableColumn<User, String> uNameCol;
    @FXML private TableColumn<User, String> uUsernameCol;
    @FXML private TableColumn<User, String> uEmailCol;
    @FXML private TableColumn<User, String> uRoleCol;
    @FXML private TableColumn<User, String> uStatusCol;

    private final AuthService authService = new AuthService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        toggleUserBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        delUserBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addUserBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));

        uIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getUserId())));
        uNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        uUsernameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        uEmailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        uRoleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole()));
        uRoleCol.setCellFactory(StatusBadgeCell.forColumn());
        uStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActive() ? "Available" : "Unavailable"));
        uStatusCol.setCellFactory(StatusBadgeCell.forColumn());

        loadUsers();
    }

    private void loadUsers() {
        try {
            List<User> users = authService.getAllUsers();
            usersTable.setItems(FXCollections.observableArrayList(users));
            userCountLabel.setText(users.size() + " users");
        } catch (Exception ex) {
            notifyError("Load Users Failed", ex.getMessage());
        }
    }

    @FXML
    private void handleCreateUser() {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle("Create User Account");
        dialog.setHeaderText("Add a new Administrator or Event Organizer");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType createType = new ButtonType("Create Account", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createType, ButtonType.CANCEL);

        TextField nameField = new TextField();
        TextField userField = new TextField();
        TextField emailField = new TextField();
        PasswordField passField = new PasswordField();
        ComboBox<String> roleCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Event Organizer", "Administrator"));
        roleCombo.getSelectionModel().selectFirst();

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Full Name *:"), nameField);
        grid.addRow(1, new Label("Username *:"), userField);
        grid.addRow(2, new Label("Email *:"), emailField);
        grid.addRow(3, new Label("Password (6+ chars) *:"), passField);
        grid.addRow(4, new Label("Role *:"), roleCombo);
        dialog.getDialogPane().setContent(new VBox(grid));

        Button createBtn = (Button) dialog.getDialogPane().lookupButton(createType);
        createBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            try {
                authService.registerUser(
                        nameField.getText(),
                        userField.getText(),
                        emailField.getText(),
                        passField.getText(),
                        roleCombo.getValue());
            } catch (Exception ex) {
                evt.consume();
                DialogHelper.showError(SceneManager.getPrimaryStage(), "User Creation Error", ex.getMessage());
            }
        });

        dialog.setResultConverter(btn -> btn == createType);
        if (dialog.showAndWait().orElse(false)) {
            loadUsers();
            notifySuccess("Account Created", "New user account saved with hashed password.");
        }
    }

    @FXML
    private void handleToggleUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No User Selected", "Select a user account to modify.");
            return;
        }
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle("Edit User Permissions");
        dialog.setHeaderText("Update role and status for '" + selected.getUsername() + "'");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        ComboBox<String> roleCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Administrator", "Event Organizer"));
        roleCombo.setValue(selected.getRole());
        CheckBox activeCheck = new CheckBox("Account Active");
        activeCheck.setSelected(selected.isActive());

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Role:"), roleCombo);
        grid.addRow(1, new Label("Status:"), activeCheck);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveType) {
                try {
                    authService.updateUserRoleAndStatus(selected.getUserId(), roleCombo.getValue(), activeCheck.isSelected());
                    return true;
                } catch (Exception ex) {
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Update Failed", ex.getMessage());
                }
            }
            return false;
        });

        if (dialog.showAndWait().orElse(false)) {
            loadUsers();
            notifySuccess("Permissions Updated", "User role and activation status saved.");
        }
    }

    @FXML
    private void handleDeleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No User Selected", "Select a user account to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "User Account", selected.getUsername())) {
            try {
                authService.deleteUser(selected.getUserId());
                loadUsers();
                notifySuccess("User Deleted", "User account removed.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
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
