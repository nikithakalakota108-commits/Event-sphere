package com.eventsphere.view;

import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.Callback;

/**
 * Reusable TableCell renderer that formats status strings as rounded pill badges.
 */
public final class StatusBadgeCell {

    private StatusBadgeCell() {
    }

    public static <T> Callback<TableColumn<T, String>, TableCell<T, String>> forColumn() {
        return column -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null || status.isBlank()) {
                    setGraphic(null);
                    setText(null);
                } else {
                    badge.setText(status);
                    badge.getStyleClass().setAll("badge", resolveBadgeStyle(status));
                    setGraphic(badge);
                    setText(null);
                }
            }
        };
    }

    public static String resolveBadgeStyle(String status) {
        return switch (status.trim().toLowerCase()) {
            case "completed", "confirmed", "available", "delivered" -> "badge-green";
            case "in progress", "assigned", "sent", "scheduled" -> "badge-blue";
            case "planned", "administrator", "premium package" -> "badge-purple";
            case "pending", "maybe", "busy", "delayed", "basic package" -> "badge-amber";
            case "cancelled", "declined", "unavailable", "maintenance", "failed" -> "badge-red";
            default -> "badge-slate";
        };
    }
}
