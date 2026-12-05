package com.eventsphere.controller;

import com.eventsphere.model.Venue;
import com.eventsphere.service.VenueService;
import com.eventsphere.validation.ValidationUtil;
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
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Controller for Venue Management CRUD, search, and live date/time availability checking.
 */
public class VenueController implements MainShellController.ShellAware {

    @FXML private Label statTotalVenues;
    @FXML private Label statAvailVenues;
    @FXML private Label statTotalCap;
    @FXML private Button checkAvailBtn;
    @FXML private Button editVenueBtn;
    @FXML private Button deleteVenueBtn;
    @FXML private Button addVenueBtn;

    @FXML private DatePicker checkStartDate;
    @FXML private DatePicker checkEndDate;
    @FXML private TextField checkStartTime;
    @FXML private TextField checkEndTime;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Label tableHeaderLabel;
    @FXML private Label countLabel;

    @FXML private TableView<Venue> venuesTable;
    @FXML private TableColumn<Venue, String> idCol;
    @FXML private TableColumn<Venue, String> nameCol;
    @FXML private TableColumn<Venue, String> locCol;
    @FXML private TableColumn<Venue, String> capCol;
    @FXML private TableColumn<Venue, String> priceCol;
    @FXML private TableColumn<Venue, String> statusCol;
    @FXML private TableColumn<Venue, String> descCol;

    private final VenueService venueService = new VenueService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        checkAvailBtn.setGraphic(IconUtil.createIcon(IconUtil.SEARCH, 14, "btn-icon"));
        editVenueBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        deleteVenueBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addVenueBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));

        checkStartDate.setValue(LocalDate.now().plusDays(1));
        checkEndDate.setValue(LocalDate.now().plusDays(1));
        checkStartTime.setText("09:00");
        checkEndTime.setText("17:00");

        statusFilterCombo.setItems(FXCollections.observableArrayList("All", "Available", "Booked", "Maintenance"));
        statusFilterCombo.getSelectionModel().selectFirst();

        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getVenueId())));
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVenueName()));
        nameCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("cell-primary");
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add("cell-primary");
                }
            }
        });
        locCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLocation()));
        capCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getCapacity())));
        priceCol.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("$%,.2f", c.getValue().getPrice() == null ? BigDecimal.ZERO : c.getValue().getPrice())));
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAvailabilityStatus()));
        statusCol.setCellFactory(StatusBadgeCell.forColumn());
        descCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescription() == null ? "" : c.getValue().getDescription()));

        venuesTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Venues Found", "No venues match your current search or availability window."));

        searchField.textProperty().addListener((o, a, b) -> loadVenues());
        statusFilterCombo.valueProperty().addListener((o, a, b) -> loadVenues());

        loadVenues();
    }

    private void loadVenues() {
        try {
            tableHeaderLabel.setText("Registered Venues");
            List<Venue> list = venueService.searchVenues(searchField.getText(), statusFilterCombo.getValue());
            venuesTable.setItems(FXCollections.observableArrayList(list));
            countLabel.setText(list.size() + " venues");

            List<Venue> all = venueService.getAllVenues();
            long avail = all.stream().filter(v -> "Available".equalsIgnoreCase(v.getAvailabilityStatus())).count();
            int cap = all.stream().mapToInt(Venue::getCapacity).sum();
            statTotalVenues.setText(String.valueOf(all.size()));
            statAvailVenues.setText(String.valueOf(avail));
            statTotalCap.setText(String.format("%,d seats", cap));
        } catch (Exception ex) {
            notifyError("Load Venues Failed", ex.getMessage());
        }
    }

    @FXML
    private void handleCheckAvailability() {
        try {
            LocalTime st = ValidationUtil.parseTime(checkStartTime.getText(), "Start Time");
            LocalTime et = ValidationUtil.parseTime(checkEndTime.getText(), "End Time");
            List<Venue> available = venueService.findAvailableVenues(
                    checkStartDate.getValue(), checkEndDate.getValue(), st, et, null);
            tableHeaderLabel.setText("Available Venues for " + checkStartDate.getValue() + " (" + st + "-" + et + ")");
            venuesTable.setItems(FXCollections.observableArrayList(available));
            countLabel.setText(available.size() + " available");
            if (shell != null) {
                shell.showInfo("Availability Checked", available.size() + " venue(s) available for that time window.");
            }
        } catch (Exception ex) {
            notifyError("Availability Check Error", ex.getMessage());
        }
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        statusFilterCombo.getSelectionModel().selectFirst();
        loadVenues();
    }

    @FXML
    private void handleAddVenue() {
        showVenueFormDialog(null);
    }

    @FXML
    private void handleEditVenue() {
        Venue selected = venuesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Venue Selected", "Select a venue to edit.");
            return;
        }
        showVenueFormDialog(selected);
    }

    @FXML
    private void handleDeleteVenue() {
        Venue selected = venuesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Venue Selected", "Select a venue to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Venue", selected.getVenueName())) {
            try {
                venueService.deleteVenue(selected.getVenueId(), selected.getVenueName());
                loadVenues();
                notifySuccess("Venue Deleted", "'" + selected.getVenueName() + "' deleted.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    private void showVenueFormDialog(Venue existing) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle(existing == null ? "Add New Venue" : "Edit Venue");
        dialog.setHeaderText(existing == null ? "Register a new event venue" : "Modify '" + existing.getVenueName() + "'");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveType = new ButtonType("Save Venue", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(existing != null ? existing.getVenueName() : "");
        TextField locField = new TextField(existing != null ? existing.getLocation() : "");
        TextField capField = new TextField(existing != null ? String.valueOf(existing.getCapacity()) : "150");
        TextField priceField = new TextField(existing != null ? existing.getPrice().toPlainString() : "1500.00");
        ComboBox<String> statusCombo = new ComboBox<>(FXCollections.observableArrayList("Available", "Booked", "Maintenance"));
        statusCombo.setValue(existing != null ? existing.getAvailabilityStatus() : "Available");
        TextArea descArea = new TextArea(existing != null && existing.getDescription() != null ? existing.getDescription() : "");
        descArea.setPrefRowCount(3);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Venue Name *:"), nameField);
        grid.addRow(1, new Label("Location *:"), locField);
        grid.addRow(2, new Label("Capacity *:"), capField);
        grid.addRow(3, new Label("Price ($) *:"), priceField);
        grid.addRow(4, new Label("Availability Status *:"), statusCombo);
        grid.addRow(5, new Label("Description:"), descArea);
        VBox box = new VBox(grid);
        box.setPrefWidth(460);
        dialog.getDialogPane().setContent(box);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            try {
                Venue v = existing != null ? existing : new Venue();
                v.setVenueName(nameField.getText().trim());
                v.setLocation(locField.getText().trim());
                v.setCapacity(ValidationUtil.parsePositiveInt(capField.getText(), "Capacity"));
                v.setPrice(ValidationUtil.parseNonNegativeAmount(priceField.getText(), "Price"));
                v.setAvailabilityStatus(statusCombo.getValue());
                v.setDescription(descArea.getText().trim());
                if (existing == null) {
                    venueService.createVenue(v);
                } else {
                    venueService.updateVenue(v);
                }
            } catch (Exception ex) {
                evt.consume();
                DialogHelper.showError(SceneManager.getPrimaryStage(), "Venue Validation Error", ex.getMessage());
            }
        });

        dialog.setResultConverter(btn -> btn == saveType);
        if (dialog.showAndWait().orElse(false)) {
            loadVenues();
            notifySuccess("Venue Saved", "Venue information updated in database.");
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
