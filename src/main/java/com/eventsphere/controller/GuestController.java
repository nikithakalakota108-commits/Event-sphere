package com.eventsphere.controller;

import com.eventsphere.model.Event;
import com.eventsphere.model.EventGuest;
import com.eventsphere.model.Guest;
import com.eventsphere.service.EventService;
import com.eventsphere.service.GuestService;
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
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for Guest Directory CRUD, Event Guest assignment, and Invitation/RSVP tracking.
 */
public class GuestController implements MainShellController.ShellAware {

    @FXML private Label statTotalInvites;
    @FXML private Label statConfirmed;
    @FXML private Label statPending;
    @FXML private Label statTotalGuests;

    @FXML private Button updateStatusBtn;
    @FXML private Button removeAssignBtn;
    @FXML private Button assignGuestBtn;
    @FXML private Button editGuestBtn;
    @FXML private Button deleteGuestBtn;
    @FXML private Button addGuestBtn;

    @FXML private TextField assignSearchField;
    @FXML private ComboBox<Event> eventFilterCombo;
    @FXML private ComboBox<String> rsvpFilterCombo;
    @FXML private Label assignCountLabel;

    @FXML private TableView<EventGuest> assignmentsTable;
    @FXML private TableColumn<EventGuest, String> aEventCol;
    @FXML private TableColumn<EventGuest, String> aGuestCol;
    @FXML private TableColumn<EventGuest, String> aEmailCol;
    @FXML private TableColumn<EventGuest, String> aPhoneCol;
    @FXML private TableColumn<EventGuest, String> aInviteCol;
    @FXML private TableColumn<EventGuest, String> aRsvpCol;

    @FXML private TextField guestSearchField;
    @FXML private Label guestCountLabel;

    @FXML private TableView<Guest> guestsTable;
    @FXML private TableColumn<Guest, String> gIdCol;
    @FXML private TableColumn<Guest, String> gNameCol;
    @FXML private TableColumn<Guest, String> gEmailCol;
    @FXML private TableColumn<Guest, String> gPhoneCol;
    @FXML private TableColumn<Guest, String> gOrgCol;
    @FXML private TableColumn<Guest, String> gNotesCol;

    private final GuestService guestService = new GuestService();
    private final EventService eventService = new EventService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        setupButtonIcons();
        setupTables();
        setupFilters();
        loadGuests();
        loadAssignments();
    }

    private void setupButtonIcons() {
        updateStatusBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        removeAssignBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        assignGuestBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
        editGuestBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        deleteGuestBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addGuestBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
    }

    private void setupTables() {
        aEventCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        aGuestCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGuestName()));
        applyBoldCell(aGuestCol);
        aEmailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGuestEmail()));
        aPhoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getGuestPhone()));
        aInviteCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInvitationStatus()));
        aInviteCol.setCellFactory(StatusBadgeCell.forColumn());
        aRsvpCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRsvpStatus()));
        aRsvpCol.setCellFactory(StatusBadgeCell.forColumn());
        assignmentsTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Invitations Found", "Click 'Assign Guest' to invite guests to an event."));

        gIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getGuestId())));
        gNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        applyBoldCell(gNameCol);
        gEmailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        gPhoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhoneNumber()));
        gOrgCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getOrganization() == null ? "-" : c.getValue().getOrganization()));
        gNotesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getNotes() == null ? "" : c.getValue().getNotes()));
        guestsTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Guests Registered", "Click 'Add Guest' to create a guest profile."));
    }

    private <T> void applyBoldCell(TableColumn<T, String> col) {
        col.setCellFactory(column -> new TableCell<>() {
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
    }

    private void setupFilters() {
        rsvpFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Pending", "Confirmed", "Declined", "Maybe"));
        rsvpFilterCombo.getSelectionModel().selectFirst();

        try {
            Event allEvent = new Event();
            allEvent.setEventId(0);
            allEvent.setEventName("All Events");
            List<Event> events = new java.util.ArrayList<>();
            events.add(allEvent);
            events.addAll(eventService.getAllEvents());
            eventFilterCombo.setItems(FXCollections.observableArrayList(events));
            eventFilterCombo.getSelectionModel().selectFirst();
        } catch (Exception ex) {
            notifyError("Event Filter Error", ex.getMessage());
        }

        assignSearchField.textProperty().addListener((o, a, b) -> loadAssignments());
        eventFilterCombo.valueProperty().addListener((o, a, b) -> loadAssignments());
        rsvpFilterCombo.valueProperty().addListener((o, a, b) -> loadAssignments());
        guestSearchField.textProperty().addListener((o, a, b) -> loadGuests());
    }

    private void loadGuests() {
        try {
            List<Guest> list = guestService.searchGuests(guestSearchField.getText());
            guestsTable.setItems(FXCollections.observableArrayList(list));
            guestCountLabel.setText(list.size() + " guests");
            statTotalGuests.setText(String.valueOf(guestService.getAllGuests().size()));
        } catch (Exception ex) {
            notifyError("Load Guests Failed", ex.getMessage());
        }
    }

    private void loadAssignments() {
        try {
            Event ev = eventFilterCombo.getValue();
            Integer eventId = (ev != null && ev.getEventId() > 0) ? ev.getEventId() : null;
            List<EventGuest> list = guestService.getAssignments(
                    eventId, assignSearchField.getText(), rsvpFilterCombo.getValue());
            assignmentsTable.setItems(FXCollections.observableArrayList(list));
            assignCountLabel.setText(list.size() + " records");

            List<EventGuest> all = guestService.getAssignments(null, null, null);
            long confirmed = all.stream().filter(a -> "Confirmed".equalsIgnoreCase(a.getRsvpStatus())).count();
            long pending = all.stream().filter(a -> "Pending".equalsIgnoreCase(a.getRsvpStatus())
                    || "Maybe".equalsIgnoreCase(a.getRsvpStatus())).count();
            statTotalInvites.setText(String.valueOf(all.size()));
            statConfirmed.setText(String.valueOf(confirmed));
            statPending.setText(String.valueOf(pending));
        } catch (Exception ex) {
            notifyError("Load Invitations Failed", ex.getMessage());
        }
    }

    @FXML
    private void handleAddGuest() {
        showGuestFormDialog(null);
    }

    @FXML
    private void handleEditGuest() {
        Guest selected = guestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Guest Selected", "Select a guest from the directory to edit.");
            return;
        }
        showGuestFormDialog(selected);
    }

    @FXML
    private void handleDeleteGuest() {
        Guest selected = guestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Guest Selected", "Select a guest from the directory to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Guest", selected.getFullName())) {
            try {
                guestService.deleteGuest(selected.getGuestId(), selected.getFullName());
                loadGuests();
                loadAssignments();
                notifySuccess("Guest Deleted", "Guest removed successfully.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    @FXML
    private void handleAssignGuest() {
        try {
            List<Event> events = eventService.getAllEvents();
            List<Guest> guests = guestService.getAllGuests();
            if (events.isEmpty() || guests.isEmpty()) {
                notifyError("Missing Records", "Ensure at least one Event and one Guest exist first.");
                return;
            }

            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle("Assign Guest to Event");
            dialog.setHeaderText("Link a guest to an event and set invitation / RSVP status.");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType assignType = new ButtonType("Save Assignment", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(assignType, ButtonType.CANCEL);

            ComboBox<Event> eventCombo = new ComboBox<>(FXCollections.observableArrayList(events));
            eventCombo.getSelectionModel().selectFirst();
            ComboBox<Guest> guestCombo = new ComboBox<>(FXCollections.observableArrayList(guests));
            guestCombo.getSelectionModel().selectFirst();
            ComboBox<String> invCombo = new ComboBox<>(FXCollections.observableArrayList("Pending", "Sent", "Delivered", "Failed"));
            invCombo.setValue("Sent");
            ComboBox<String> rsvpCombo = new ComboBox<>(FXCollections.observableArrayList("Pending", "Confirmed", "Declined", "Maybe"));
            rsvpCombo.setValue("Pending");

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event *:"), eventCombo);
            grid.addRow(1, new Label("Guest *:"), guestCombo);
            grid.addRow(2, new Label("Invitation Status:"), invCombo);
            grid.addRow(3, new Label("RSVP Status:"), rsvpCombo);
            dialog.getDialogPane().setContent(new VBox(grid));

            Button saveBtn = (Button) dialog.getDialogPane().lookupButton(assignType);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    guestService.assignGuestToEvent(
                            eventCombo.getValue().getEventId(),
                            guestCombo.getValue().getGuestId(),
                            invCombo.getValue(),
                            rsvpCombo.getValue()
                    );
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Assignment Error", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == assignType);
            if (dialog.showAndWait().orElse(false)) {
                loadAssignments();
                notifySuccess("Guest Assigned", "Invitation record saved to database.");
            }
        } catch (Exception ex) {
            notifyError("Assign Error", ex.getMessage());
        }
    }

    @FXML
    private void handleUpdateAssignment() {
        EventGuest selected = assignmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Record Selected", "Select an invitation row to update RSVP/invitation status.");
            return;
        }
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle("Update Invitation & RSVP");
        dialog.setHeaderText(selected.getGuestName() + " — " + selected.getEventName());
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType updateType = new ButtonType("Update", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateType, ButtonType.CANCEL);

        ComboBox<String> invCombo = new ComboBox<>(FXCollections.observableArrayList("Pending", "Sent", "Delivered", "Failed"));
        invCombo.setValue(selected.getInvitationStatus());
        ComboBox<String> rsvpCombo = new ComboBox<>(FXCollections.observableArrayList("Pending", "Confirmed", "Declined", "Maybe"));
        rsvpCombo.setValue(selected.getRsvpStatus());

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Invitation Status:"), invCombo);
        grid.addRow(1, new Label("RSVP Status:"), rsvpCombo);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == updateType) {
                try {
                    guestService.updateAssignmentStatus(selected.getEventGuestId(), invCombo.getValue(), rsvpCombo.getValue());
                    return true;
                } catch (Exception ex) {
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Update Failed", ex.getMessage());
                }
            }
            return false;
        });

        if (dialog.showAndWait().orElse(false)) {
            loadAssignments();
            notifySuccess("Status Updated", "Guest RSVP and invitation status updated.");
        }
    }

    @FXML
    private void handleRemoveAssignment() {
        EventGuest selected = assignmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Record Selected", "Select an invitation row to remove.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Event Invitation", selected.getGuestName())) {
            try {
                guestService.removeAssignment(selected.getEventGuestId());
                loadAssignments();
                notifySuccess("Removed", "Guest removed from event.");
            } catch (Exception ex) {
                notifyError("Remove Failed", ex.getMessage());
            }
        }
    }

    private void showGuestFormDialog(Guest existing) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle(existing == null ? "Add Guest" : "Edit Guest");
        dialog.setHeaderText(existing == null ? "Register a new guest profile" : "Update guest details");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveType = new ButtonType("Save Guest", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(existing != null ? existing.getFullName() : "");
        TextField emailField = new TextField(existing != null ? existing.getEmail() : "");
        TextField phoneField = new TextField(existing != null ? existing.getPhoneNumber() : "");
        TextField orgField = new TextField(existing != null && existing.getOrganization() != null ? existing.getOrganization() : "");
        TextField notesField = new TextField(existing != null && existing.getNotes() != null ? existing.getNotes() : "");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Full Name *:"), nameField);
        grid.addRow(1, new Label("Email *:"), emailField);
        grid.addRow(2, new Label("Phone Number *:"), phoneField);
        grid.addRow(3, new Label("Organization:"), orgField);
        grid.addRow(4, new Label("Notes:"), notesField);
        VBox box = new VBox(grid);
        box.setPrefWidth(440);
        dialog.getDialogPane().setContent(box);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            try {
                Guest g = existing != null ? existing : new Guest();
                g.setFullName(nameField.getText().trim());
                g.setEmail(emailField.getText().trim());
                g.setPhoneNumber(phoneField.getText().trim());
                g.setOrganization(orgField.getText().trim());
                g.setNotes(notesField.getText().trim());
                if (existing == null) {
                    guestService.createGuest(g);
                } else {
                    guestService.updateGuest(g);
                }
            } catch (Exception ex) {
                evt.consume();
                DialogHelper.showError(SceneManager.getPrimaryStage(), "Guest Validation Error", ex.getMessage());
            }
        });

        dialog.setResultConverter(btn -> btn == saveType);
        if (dialog.showAndWait().orElse(false)) {
            loadGuests();
            loadAssignments();
            notifySuccess("Guest Saved", "Guest profile stored in database.");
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
