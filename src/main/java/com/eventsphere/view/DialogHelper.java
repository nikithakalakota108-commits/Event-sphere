package com.eventsphere.view;

import com.eventsphere.model.Budget;
import com.eventsphere.model.Event;
import com.eventsphere.model.EventGuest;
import com.eventsphere.model.EventVendor;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Shared styled dialogs, rich Event Details modal, and reusable table/list empty states.
 */
public final class DialogHelper {

    private DialogHelper() {
    }

    public static boolean confirmDelete(Window owner, String itemType, String itemName) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle("Confirm Deletion");
        alert.setHeaderText("Delete " + itemType + "?");
        alert.setContentText("Are you sure you want to permanently delete '" + itemName + "'? This action cannot be undone.");
        applyTheme(alert.getDialogPane());
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static void showError(Window owner, String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        applyTheme(alert.getDialogPane());
        alert.showAndWait();
    }

    public static void showInfo(Window owner, String title, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(message);
        applyTheme(alert.getDialogPane());
        alert.showAndWait();
    }

    public static void showEventDetails(Window owner, Event event, Budget budget,
                                        List<EventGuest> guests, List<EventVendor> vendors) {
        Dialog<Void> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle("Event Overview — " + event.getEventName());
        applyTheme(dialog.getDialogPane());
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Label title = new Label(event.getEventName());
        title.getStyleClass().add("details-hero-title");
        title.setWrapText(true);

        Label statusBadge = new Label(event.getStatus());
        statusBadge.getStyleClass().addAll("badge", StatusBadgeCell.resolveBadgeStyle(event.getStatus()));

        Label typeBadge = new Label(event.getEventType());
        typeBadge.getStyleClass().addAll("badge", "badge-purple");

        Label sub = new Label(event.getStartDate() + " (" + event.getStartTime() + ")  →  "
                + event.getEndDate() + " (" + event.getEndTime() + ")");
        sub.getStyleClass().add("details-hero-meta");

        HBox badgeRow = new HBox(8, typeBadge, statusBadge);
        badgeRow.setAlignment(Pos.CENTER_LEFT);

        VBox hero = new VBox(8, badgeRow, title, sub);
        hero.getStyleClass().add("details-hero");

        GridPane metaGrid = new GridPane();
        metaGrid.setHgap(24);
        metaGrid.setVgap(10);
        metaGrid.getStyleClass().add("card");

        metaGrid.addRow(0,
                buildMetaCell("Venue", event.getVenueName() == null ? "Unassigned" : event.getVenueName()),
                buildMetaCell("Organizer", event.getOrganizerName() == null ? "System" : event.getOrganizerName()));
        metaGrid.addRow(1,
                buildMetaCell("Service Package", event.getPackageName() == null ? "None" : event.getPackageName()),
                buildMetaCell("Expected / Invited Guests", event.getExpectedGuests() + " expected • " + guests.size() + " invited"));

        BigDecimal allocated = budget != null ? budget.getAllocatedAmount()
                : (event.getBudget() == null ? BigDecimal.ZERO : event.getBudget());
        BigDecimal spent = budget != null ? budget.getTotalExpenses() : BigDecimal.ZERO;
        double ratio = allocated.compareTo(BigDecimal.ZERO) > 0
                ? spent.doubleValue() / allocated.doubleValue()
                : 0.0;

        Label budgetHdr = new Label("Budget Utilization");
        budgetHdr.getStyleClass().add("field-label");
        Label budgetFigures = new Label(String.format("$%,.2f spent of $%,.2f (%.1f%%)", spent, allocated, ratio * 100));
        budgetFigures.getStyleClass().add("kpi-meta");
        HBox budgetTop = new HBox(budgetHdr, new Region(), budgetFigures);
        HBox.setHgrow(budgetTop.getChildren().get(1), Priority.ALWAYS);
        ProgressBar bar = new ProgressBar(Math.min(1.0, Math.max(0.0, ratio)));
        bar.setMaxWidth(Double.MAX_VALUE);
        if (ratio > 1.0) {
            bar.getStyleClass().add("progress-bar-danger");
        }
        VBox budgetCard = new VBox(8, budgetTop, bar);
        budgetCard.getStyleClass().add("card");

        String vendorSummary = vendors.isEmpty()
                ? "No vendors assigned yet."
                : String.join("  •  ", vendors.stream().map(v -> v.getVendorName() + " (" + v.getVendorCategory() + ")").toList());
        Label vendorsLbl = new Label(vendorSummary);
        vendorsLbl.setWrapText(true);
        vendorsLbl.getStyleClass().add("muted-text");
        VBox vendorCard = new VBox(5, boldLabel("Assigned Vendors (" + vendors.size() + ")"), vendorsLbl);
        vendorCard.getStyleClass().add("card");

        Label descLbl = new Label(event.getDescription() == null || event.getDescription().isBlank()
                ? "No description provided." : event.getDescription());
        descLbl.setWrapText(true);
        descLbl.getStyleClass().add("muted-text");
        VBox descCard = new VBox(5, boldLabel("Description & Custom Services"), descLbl);
        if (event.getCustomServices() != null && !event.getCustomServices().isBlank()) {
            Label cs = new Label("Custom Services: " + event.getCustomServices());
            cs.setWrapText(true);
            cs.getStyleClass().add("kpi-meta");
            descCard.getChildren().add(cs);
        }
        descCard.getStyleClass().add("card");

        VBox root = new VBox(12, hero, metaGrid, budgetCard, vendorCard, descCard);
        root.setPadding(new Insets(12));
        root.setPrefWidth(600);
        dialog.getDialogPane().setContent(root);
        dialog.showAndWait();
    }

    private static VBox buildMetaCell(String label, String value) {
        Label k = new Label(label);
        k.getStyleClass().add("kpi-label");
        Label v = new Label(value);
        v.getStyleClass().add("field-label");
        v.setWrapText(true);
        return new VBox(2, k, v);
    }

    private static Label boldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("field-label");
        return l;
    }

    public static VBox createEmptyState(String title, String subtitle) {
        Label t = new Label(title);
        t.getStyleClass().add("empty-state-title");
        Label s = new Label(subtitle);
        s.getStyleClass().add("empty-state-text");
        s.setWrapText(true);
        VBox box = new VBox(8, IconUtil.createColoredIcon(IconUtil.SPARKLES, 24, Color.web("#A78BFA")), t, s);
        box.getStyleClass().add("empty-state");
        box.setAlignment(Pos.CENTER);
        return box;
    }

    public static void applyTheme(DialogPane pane) {
        var themeUrl = DialogHelper.class.getResource("/css/theme.css");
        var compUrl = DialogHelper.class.getResource("/css/components.css");
        if (themeUrl != null) {
            pane.getStylesheets().add(themeUrl.toExternalForm());
        }
        if (compUrl != null) {
            pane.getStylesheets().add(compUrl.toExternalForm());
        }
    }
}
