package com.eventsphere;

import com.eventsphere.config.AppConfig;
import com.eventsphere.config.DatabaseConnection;
import com.eventsphere.config.DatabaseInitializer;
import com.eventsphere.view.SceneManager;
import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Main JavaFX application entry point for EventSphere.
 */
public class Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        if (AppConfig.isAutoInit()) {
            try {
                if (DatabaseConnection.testConnection() && !DatabaseInitializer.isSchemaReady()) {
                    DatabaseInitializer.initializeDatabase(true);
                }
            } catch (Exception ex) {
                System.err.println("Auto database initialization skipped: " + ex.getMessage());
            }
        }

        primaryStage.setMinWidth(1040);
        primaryStage.setMinHeight(680);
        SceneManager.init(primaryStage);
        SceneManager.showLogin();
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
