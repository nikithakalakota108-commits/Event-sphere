package com.eventsphere.view;

import javafx.animation.FadeTransition;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;

/**
 * Manages top-level JavaFX stage navigation between Login and Main Application Shell.
 */
public final class SceneManager {

    private static Stage primaryStage;

    private SceneManager() {
    }

    public static void init(Stage stage) {
        primaryStage = stage;
        if (stage.getIcons().isEmpty()) {
            stage.getIcons().add(IconUtil.createStageIcon());
        }
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void showLogin() {
        loadScene("/fxml/login.fxml", "/css/login.css", "EventSphere — Sign In", 1100, 690);
    }

    public static void showMainShell() {
        loadScene("/fxml/main_shell.fxml", null, "EventSphere — Intelligent Event Planning & Coordination", 1360, 840);
    }

    private static void loadScene(String fxmlPath, String extraCss, String title, double width, double height) {
        try {
            URL fxmlUrl = SceneManager.class.getResource(fxmlPath);
            if (fxmlUrl == null) {
                throw new IllegalStateException("FXML not found: " + fxmlPath);
            }
            Parent root = FXMLLoader.load(fxmlUrl);
            Scene scene = new Scene(root, width, height);

            addStylesheet(scene, "/css/theme.css");
            addStylesheet(scene, "/css/components.css");
            if (extraCss != null) {
                addStylesheet(scene, extraCss);
            }

            primaryStage.setTitle(title);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();

            FadeTransition fade = new FadeTransition(Duration.millis(220), root);
            fade.setFromValue(0.85);
            fade.setToValue(1.0);
            fade.play();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load scene " + fxmlPath + ": " + e.getMessage(), e);
        }
    }

    private static void addStylesheet(Scene scene, String resourcePath) {
        URL url = SceneManager.class.getResource(resourcePath);
        if (url != null) {
            scene.getStylesheets().add(url.toExternalForm());
        }
    }
}
