package com.eventsphere.view;

import com.eventsphere.config.AppConfig;
import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.config.DatabaseInitializer;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;

/**
 * Interactive SQLite Database Configuration & Schema Initialization Dialog.
 * Persists database path to external config/db.properties and initializes schema/sample data safely.
 */
public final class DatabaseSetupDialog {

    private DatabaseSetupDialog() {
    }

    public static boolean show(Window owner) {
        Dialog<Boolean> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("SQLite Database Configuration & Setup");
        dialog.setHeaderText("Configure local SQLite database file (saved to config/db.properties)");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveInitType = new ButtonType("Save & Initialize Database", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveInitType, ButtonType.CANCEL);

        TextField pathField = new TextField(AppConfig.getDbPath());
        pathField.setPrefWidth(290);
        Button browseBtn = new Button("Browse...");
        browseBtn.getStyleClass().add("btn-secondary");
        browseBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select or Create SQLite Database File");
            chooser.setInitialFileName("eventsphere.db");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQLite Database (*.db)", "*.db"));
            File chosen = chooser.showSaveDialog(owner);
            if (chosen != null) {
                pathField.setText(chosen.getAbsolutePath());
            }
        });

        CheckBox sampleCheck = new CheckBox("Load sample demonstration records if empty");
        sampleCheck.setSelected(true);

        Label statusLabel = new Label("Ready to verify or initialize embedded SQLite database.");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("muted-text");

        Button testBtn = new Button("Test Connection");
        testBtn.getStyleClass().add("btn-secondary");
        testBtn.setOnAction(e -> {
            try {
                AppConfig.save(pathField.getText(), sampleCheck.isSelected());
                String res = DatabaseConnection.testConnectionDetailed();
                if ("OK".equals(res)) {
                    statusLabel.setText("Connected successfully to SQLite database: " + AppConfig.getDbPath());
                    statusLabel.setStyle("-fx-text-fill: #15803D; -fx-font-weight: bold;");
                } else {
                    statusLabel.setText("Connection issue: " + res);
                    statusLabel.setStyle("-fx-text-fill: #B45309;");
                }
            } catch (Exception ex) {
                statusLabel.setText("Error: " + ex.getMessage());
                statusLabel.setStyle("-fx-text-fill: #DC2626;");
            }
        });

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Database File:"), new HBox(8, pathField, browseBtn));

        VBox content = new VBox(12, grid, sampleCheck, new HBox(10, testBtn), statusLabel);
        content.setPrefWidth(480);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(btn -> {
            if (btn == saveInitType) {
                try {
                    AppConfig.save(pathField.getText(), sampleCheck.isSelected());
                    DatabaseInitializer.initializeDatabase(sampleCheck.isSelected());
                    return true;
                } catch (Exception ex) {
                    DialogHelper.showError(owner, "Database Initialization Failed", ex.getMessage());
                    return false;
                }
            }
            return false;
        });

        return dialog.showAndWait().orElse(false);
    }
}
