package com.eventsphere.view;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Floating non-blocking toast notification component rendered inside the root StackPane.
 */
public final class NotificationToast {

    public enum Type {
        SUCCESS, ERROR, INFO
    }

    private NotificationToast() {
    }

    public static void show(StackPane host, Type type, String title, String message) {
        if (host == null) {
            return;
        }
        Label titleLbl = new Label(title);
        titleLbl.getStyleClass().add("toast-title");

        Label msgLbl = new Label(message == null ? "" : message);
        msgLbl.getStyleClass().add("toast-message");
        msgLbl.setWrapText(true);

        VBox box = new VBox(3, titleLbl, msgLbl);
        box.getStyleClass().add("toast-container");
        switch (type) {
            case SUCCESS -> box.getStyleClass().add("toast-success");
            case ERROR -> box.getStyleClass().add("toast-error");
            case INFO -> box.getStyleClass().add("toast-info");
        }
        box.setMaxHeight(VBox.USE_PREF_SIZE);

        StackPane.setAlignment(box, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(box, new Insets(0, 24, 24, 0));

        host.getChildren().add(box);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(200), box);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);

        PauseTransition hold = new PauseTransition(Duration.seconds(type == Type.ERROR ? 4.5 : 3.0));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(260), box);
        fadeOut.setFromValue(1);
        fadeOut.setToValue(0);

        SequentialTransition seq = new SequentialTransition(fadeIn, hold, fadeOut);
        seq.setOnFinished(e -> host.getChildren().remove(box));
        seq.play();
    }
}
