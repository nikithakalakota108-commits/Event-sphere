package com.eventsphere.controller;

import com.eventsphere.model.Budget;
import com.eventsphere.model.Event;
import com.eventsphere.model.EventGuest;
import com.eventsphere.model.EventVendor;
import com.eventsphere.model.ServicePackage;
import com.eventsphere.model.Venue;
import com.eventsphere.service.BudgetService;
import com.eventsphere.service.EventService;
import com.eventsphere.service.GuestService;
import com.eventsphere.service.PackageService;
import com.eventsphere.service.VendorService;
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
 * Controller for Event Management CRUD, searching, filtering, details inspection,
 * and conflict-safe event scheduling.
 */
public class EventController implements MainShellController.ShellAware {

    @FXML private Label statTotal;
    @FXML private Label statPlanned;
    @FXML private Label statInProgress;
    @FXML private Label statCompleted;

    @FXML private Button detailsBtn;
    @FXML private Button editBtn;
    @FXML private Button deleteBtn;
    @FXML private Button newBtn;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private Label countLabel;

    @FXML private TableView<Event> eventsTable;
    @FXML private TableColumn<Event, String> idCol;
    @FXML private TableColumn<Event, String> nameCol;
    @FXML private TableColumn<Event, String> typeCol;
    @FXML private TableColumn<Event, String> dateCol;
    @FXML private TableColumn<Event, String> timeCol;
    @FXML private TableColumn<Event, String> venueCol;
    @FXML private TableColumn<Event, String> guestsCol;
    @FXML private TableColumn<Event, String> budgetCol;
    @FXML private TableColumn<Event, String> statusCol;

    private final EventService eventService = new EventService();
    private final VenueService venueService = new VenueService();
    private final PackageService packageService = new PackageService();
    private final GuestService guestService = new GuestService();
    private final VendorService vendorService = new VendorService();
    private final BudgetService budgetService = new BudgetService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        detailsBtn.setGraphic(IconUtil.createIcon(IconUtil.INFO, 14, "btn-icon"));
        editBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        deleteBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        newBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));

        typeFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Conference", "Workshop", "Wedding", "College Event", "Corporate Meeting", "Seminar"));
        typeFilterCombo.getSelectionModel().selectFirst();

        statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Planned", "In Progress", "Completed", "Cancelled"));
        statusFilterCombo.getSelectionModel().selectFirst();

        idCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getEventId())));
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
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
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventType()));
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStartDate() + " -> " + c.getValue().getEndDate()));
        timeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStartTime() + " - " + c.getValue().getEndTime()));
        venueCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getVenueName() == null ? "Unassigned" : c.getValue().getVenueName()));
        guestsCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getExpectedGuests())));
        budgetCol.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("$%,.2f", c.getValue().getBudget() == null ? BigDecimal.ZERO : c.getValue().getBudget())));
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        statusCol.setCellFactory(StatusBadgeCell.forColumn());

        eventsTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Matching Events", "Adjust your search filters or click '+ New Event' to schedule one."));

        searchField.textProperty().addListener((o, a, b) -> loadEvents());
        typeFilterCombo.valueProperty().addListener((o, a, b) -> loadEvents());
        statusFilterCombo.valueProperty().addListener((o, a, b) -> loadEvents());

        loadEvents();
    }

    private void loadEvents() {
        try {
            List<Event> events = eventService.searchEvents(
                    searchField.getText(),
                    statusFilterCombo.getValue(),
                    typeFilterCombo.getValue());
            eventsTable.setItems(FXCollections.observableArrayList(events));
            countLabel.setText(events.size() + (events.size() == 1 ? " event" : " events"));

            List<Event> all = eventService.getAllEvents();
            statTotal.setText(String.valueOf(all.size()));
            statPlanned.setText(String.valueOf(all.stream().filter(e -> "Planned".equalsIgnoreCase(e.getStatus())).count()));
            statInProgress.setText(String.valueOf(all.stream().filter(e -> "In Progress".equalsIgnoreCase(e.getStatus())).count()));
            statCompleted.setText(String.valueOf(all.stream().filter(e -> "Completed".equalsIgnoreCase(e.getStatus())).count()));
        } catch (Exception ex) {
            notifyError("Load Events Failed", ex.getMessage());
        }
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        typeFilterCombo.getSelectionModel().selectFirst();
        statusFilterCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void handleNewEvent() {
        showEventFormDialog(null);
    }

    @FXML
    private void handleEditEvent() {
        Event selected = eventsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Event Selected", "Please select an event from the table to edit.");
            return;
        }
        showEventFormDialog(selected);
    }

    @FXML
    private void handleDeleteEvent() {
        Event selected = eventsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Event Selected", "Please select an event to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Event", selected.getEventName())) {
            try {
                eventService.deleteEvent(selected.getEventId(), selected.getEventName());
                loadEvents();
                notifySuccess("Event Deleted", "'" + selected.getEventName() + "' has been removed.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    @FXML
    private void handleViewDetails() {
        Event selected = eventsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Event Selected", "Select an event to inspect full details.");
            return;
        }
        try {
            List<EventGuest> guests = guestService.getAssignments(selected.getEventId(), null, null);
            List<EventVendor> vendors = vendorService.getAssignmentsForEvent(selected.getEventId());
            Budget budget = budgetService.getBudgetForEvent(selected.getEventId()).orElse(null);

            DialogHelper.showEventDetails(SceneManager.getPrimaryStage(), selected, budget, guests, vendors);
        } catch (Exception ex) {
            notifyError("Details Error", ex.getMessage());
        }
    }

    private void showEventFormDialog(Event existing) {
        try {
            List<Venue> venues = venueService.getAllVenues();
            List<ServicePackage> packages = packageService.getAllPackages();

            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle(existing == null ? "Create New Event" : "Edit Event");
            dialog.setHeaderText(existing == null
                    ? "Enter event details. Venue overlaps and invalid dates are automatically blocked."
                    : "Update event details for '" + existing.getEventName() + "'");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType saveType = new ButtonType("Save Event", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

            TextField nameField = new TextField(existing != null ? existing.getEventName() : "");
            ComboBox<String> typeCombo = new ComboBox<>(FXCollections.observableArrayList(
                    "Conference", "Workshop", "Wedding", "College Event", "Corporate Meeting", "Seminar"));
            typeCombo.setValue(existing != null ? existing.getEventType() : "Conference");

            DatePicker startDatePicker = new DatePicker(existing != null ? existing.getStartDate() : LocalDate.now().plusDays(1));
            DatePicker endDatePicker = new DatePicker(existing != null ? existing.getEndDate() : LocalDate.now().plusDays(1));
            TextField startTimeField = new TextField(existing != null ? existing.getStartTime().toString() : "09:00");
            TextField endTimeField = new TextField(existing != null ? existing.getEndTime().toString() : "17:00");

            ComboBox<Venue> venueCombo = new ComboBox<>(FXCollections.observableArrayList(venues));
            if (existing != null && existing.getVenueId() != null) {
                venues.stream().filter(v -> v.getVenueId() == existing.getVenueId()).findFirst().ifPresent(venueCombo::setValue);
            } else if (!venues.isEmpty()) {
                venueCombo.getSelectionModel().selectFirst();
            }

            ComboBox<ServicePackage> packageCombo = new ComboBox<>(FXCollections.observableArrayList(packages));
            packageCombo.setPromptText("Optional service package");
            if (existing != null && existing.getPackageId() != null) {
                packages.stream().filter(p -> p.getPackageId() == existing.getPackageId()).findFirst().ifPresent(packageCombo::setValue);
            }

            TextField guestsField = new TextField(existing != null ? String.valueOf(existing.getExpectedGuests()) : "100");
            TextField budgetField = new TextField(existing != null ? existing.getBudget().toPlainString() : "2500.00");
            ComboBox<String> statusCombo = new ComboBox<>(FXCollections.observableArrayList(
                    "Planned", "In Progress", "Completed", "Cancelled"));
            statusCombo.setValue(existing != null ? existing.getStatus() : "Planned");

            TextArea descArea = new TextArea(existing != null && existing.getDescription() != null ? existing.getDescription() : "");
            descArea.setPrefRowCount(3);
            TextField customServicesField = new TextField(existing != null && existing.getCustomServices() != null ? existing.getCustomServices() : "");

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event Name *:"), nameField);
            grid.addRow(1, new Label("Event Type *:"), typeCombo);
            grid.addRow(2, new Label("Start Date *:"), startDatePicker);
            grid.addRow(3, new Label("End Date *:"), endDatePicker);
            grid.addRow(4, new Label("Start Time (HH:mm) *:"), startTimeField);
            grid.addRow(5, new Label("End Time (HH:mm) *:"), endTimeField);
            grid.addRow(6, new Label("Venue:"), venueCombo);
            grid.addRow(7, new Label("Service Package:"), packageCombo);
            grid.addRow(8, new Label("Expected Guests *:"), guestsField);
            grid.addRow(9, new Label("Budget ($) *:"), budgetField);
            grid.addRow(10, new Label("Status *:"), statusCombo);
            grid.addRow(11, new Label("Custom Services:"), customServicesField);
            grid.addRow(12, new Label("Description:"), descArea);

            VBox container = new VBox(grid);
            container.setPrefWidth(520);
            dialog.getDialogPane().setContent(container);

            final javafx.scene.control.Button saveBtn =
                    (javafx.scene.control.Button) dialog.getDialogPane().lookupButton(saveType);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    Event target = existing != null ? existing : new Event();
                    target.setEventName(nameField.getText().trim());
                    target.setEventType(typeCombo.getValue());
                    target.setStartDate(startDatePicker.getValue());
                    target.setEndDate(endDatePicker.getValue());
                    LocalTime st = ValidationUtil.parseTime(startTimeField.getText(), "Start Time");
                    LocalTime et = ValidationUtil.parseTime(endTimeField.getText(), "End Time");
                    target.setStartTime(st);
                    target.setEndTime(et);
                    Venue selectedVenue = venueCombo.getValue();
                    target.setVenueId(selectedVenue != null ? selectedVenue.getVenueId() : null);
                    ServicePackage selectedPkg = packageCombo.getValue();
                    target.setPackageId(selectedPkg != null ? selectedPkg.getPackageId() : null);
                    target.setExpectedGuests(ValidationUtil.parsePositiveInt(guestsField.getText(), "Expected Guests"));
                    target.setBudget(ValidationUtil.parseNonNegativeAmount(budgetField.getText(), "Budget"));
                    target.setStatus(statusCombo.getValue());
                    target.setCustomServices(customServicesField.getText().trim());
                    target.setDescription(descArea.getText().trim());

                    if (existing == null) {
                        eventService.createEvent(target);
                    } else {
                        eventService.updateEvent(target);
                    }
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Validation / Schedule Error", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == saveType);
            if (dialog.showAndWait().orElse(false)) {
                loadEvents();
                notifySuccess("Event Saved", "Event schedule and budget saved to database.");
            }
        } catch (Exception ex) {
            notifyError("Dialog Error", ex.getMessage());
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
