package com.eventsphere.controller;

import com.eventsphere.model.Event;
import com.eventsphere.model.EventResource;
import com.eventsphere.model.Resource;
import com.eventsphere.model.ScheduleItem;
import com.eventsphere.model.Vendor;
import com.eventsphere.model.Venue;
import com.eventsphere.service.EventService;
import com.eventsphere.service.SchedulingService;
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
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Controller for Event Timeline Scheduling, PriorityQueue/TreeMap views,
 * Conflict Detection, and Equipment/Resource Allocation.
 */
public class SchedulingController implements MainShellController.ShellAware {

    @FXML private Button editSchedBtn;
    @FXML private Button delSchedBtn;
    @FXML private Button addSchedBtn;
    @FXML private Button removeAllocBtn;
    @FXML private Button allocResBtn;
    @FXML private Button editResBtn;
    @FXML private Button delResBtn;
    @FXML private Button addResBtn;

    @FXML private ComboBox<Event> scheduleEventFilter;
    @FXML private Label scheduleCountLabel;
    @FXML private TableView<ScheduleItem> scheduleTable;
    @FXML private TableColumn<ScheduleItem, String> sEventCol;
    @FXML private TableColumn<ScheduleItem, String> sTaskCol;
    @FXML private TableColumn<ScheduleItem, String> sDateCol;
    @FXML private TableColumn<ScheduleItem, String> sTimeCol;
    @FXML private TableColumn<ScheduleItem, String> sVenueCol;
    @FXML private TableColumn<ScheduleItem, String> sVendorCol;
    @FXML private TableColumn<ScheduleItem, String> sResourceCol;
    @FXML private TableColumn<ScheduleItem, String> sStatusCol;
    @FXML private ListView<String> priorityQueueList;

    @FXML private ComboBox<Event> allocEventFilter;
    @FXML private Label allocCountLabel;
    @FXML private TableView<EventResource> allocTable;
    @FXML private TableColumn<EventResource, String> alEventCol;
    @FXML private TableColumn<EventResource, String> alResourceCol;
    @FXML private TableColumn<EventResource, String> alTypeCol;
    @FXML private TableColumn<EventResource, String> alQtyCol;
    @FXML private TableColumn<EventResource, String> alCostCol;
    @FXML private TableColumn<EventResource, String> alNotesCol;

    @FXML private TableView<Resource> resourcesTable;
    @FXML private TableColumn<Resource, String> rIdCol;
    @FXML private TableColumn<Resource, String> rNameCol;
    @FXML private TableColumn<Resource, String> rTypeCol;
    @FXML private TableColumn<Resource, String> rQtyCol;
    @FXML private TableColumn<Resource, String> rCostCol;
    @FXML private TableColumn<Resource, String> rDescCol;

    private final SchedulingService schedulingService = new SchedulingService();
    private final EventService eventService = new EventService();
    private final VenueService venueService = new VenueService();
    private final VendorService vendorService = new VendorService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        editSchedBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        delSchedBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addSchedBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
        removeAllocBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        allocResBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
        editResBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        delResBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addResBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));

        setupTables();
        loadEventFilters();
        scheduleEventFilter.valueProperty().addListener((o, a, b) -> loadSchedules());
        allocEventFilter.valueProperty().addListener((o, a, b) -> loadAllocations());

        loadSchedules();
        loadAllocations();
        loadResources();
    }

    private void setupTables() {
        sEventCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        sTaskCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTaskTitle()));
        sDateCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getScheduleDate())));
        sTimeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getStartTime() + "-" + c.getValue().getEndTime()));
        sVenueCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getVenueName() == null ? "-" : c.getValue().getVenueName()));
        sVendorCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getVendorName() == null ? "-" : c.getValue().getVendorName()));
        sResourceCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getResourceName() == null ? "-" : c.getValue().getResourceName()));
        sStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        sStatusCol.setCellFactory(StatusBadgeCell.forColumn());
        scheduleTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Schedule Tasks", "Add timeline tasks to coordinate venues, vendors, and equipment."));

        alEventCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        alResourceCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getResourceName()));
        alTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getResourceType()));
        alQtyCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getQuantityAllocated())));
        alCostCol.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getUnitCost())));
        alNotesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getNotes() == null ? "" : c.getValue().getNotes()));
        allocTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Resource Allocations", "Allocate equipment or staff to events."));

        rIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getResourceId())));
        rNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getResourceName()));
        rTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getResourceType()));
        rQtyCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalQuantity())));
        rCostCol.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getUnitCost())));
        rDescCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDescription() == null ? "" : c.getValue().getDescription()));
    }

    private void loadEventFilters() {
        try {
            Event all = new Event();
            all.setEventId(0);
            all.setEventName("All Events");
            List<Event> list = new ArrayList<>();
            list.add(all);
            list.addAll(eventService.getAllEvents());
            scheduleEventFilter.setItems(FXCollections.observableArrayList(list));
            scheduleEventFilter.getSelectionModel().selectFirst();
            allocEventFilter.setItems(FXCollections.observableArrayList(list));
            allocEventFilter.getSelectionModel().selectFirst();
        } catch (Exception ex) {
            notifyError("Event Filter Error", ex.getMessage());
        }
    }

    private void loadSchedules() {
        try {
            Event ev = scheduleEventFilter.getValue();
            Integer eventId = (ev != null && ev.getEventId() > 0) ? ev.getEventId() : null;
            List<ScheduleItem> list = schedulingService.getSchedules(eventId);
            scheduleTable.setItems(FXCollections.observableArrayList(list));
            scheduleCountLabel.setText(list.size() + " tasks");

            // Populate PriorityQueue + TreeMap formatted execution list
            List<String> queueDisplay = new ArrayList<>();
            Map<LocalDate, List<ScheduleItem>> grouped = schedulingService.getTimelineGroupedByDate(eventId);
            for (Map.Entry<LocalDate, List<ScheduleItem>> day : grouped.entrySet()) {
                queueDisplay.add("📅  " + day.getKey() + " (" + day.getValue().size() + " tasks)");
                for (ScheduleItem item : day.getValue()) {
                    queueDisplay.add("   • " + item.getStartTime() + "-" + item.getEndTime()
                            + "  " + item.getTaskTitle() + " [" + item.getStatus() + "]");
                }
            }
            if (queueDisplay.isEmpty()) {
                queueDisplay.add("No scheduled tasks yet.");
            }
            priorityQueueList.setItems(FXCollections.observableArrayList(queueDisplay));
        } catch (Exception ex) {
            notifyError("Schedule Load Error", ex.getMessage());
        }
    }

    private void loadAllocations() {
        try {
            Event ev = allocEventFilter.getValue();
            Integer eventId = (ev != null && ev.getEventId() > 0) ? ev.getEventId() : null;
            List<EventResource> list = schedulingService.getResourceAllocations(eventId);
            allocTable.setItems(FXCollections.observableArrayList(list));
            allocCountLabel.setText(list.size() + " allocations");
        } catch (Exception ex) {
            notifyError("Allocations Load Error", ex.getMessage());
        }
    }

    private void loadResources() {
        try {
            resourcesTable.setItems(FXCollections.observableArrayList(schedulingService.getAllResources()));
        } catch (Exception ex) {
            notifyError("Resources Load Error", ex.getMessage());
        }
    }

    @FXML
    private void handleAddSchedule() {
        showScheduleFormDialog(null);
    }

    @FXML
    private void handleEditSchedule() {
        ScheduleItem selected = scheduleTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Task Selected", "Select a schedule task to edit.");
            return;
        }
        showScheduleFormDialog(selected);
    }

    @FXML
    private void handleDeleteSchedule() {
        ScheduleItem selected = scheduleTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Task Selected", "Select a schedule task to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Schedule Task", selected.getTaskTitle())) {
            try {
                schedulingService.deleteScheduleItem(selected.getScheduleId(), selected.getTaskTitle());
                loadSchedules();
                notifySuccess("Task Deleted", "Schedule entry removed.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    private void showScheduleFormDialog(ScheduleItem existing) {
        try {
            List<Event> events = eventService.getAllEvents();
            if (events.isEmpty()) {
                notifyError("No Events", "Create an event before adding timeline tasks.");
                return;
            }
            List<Venue> venues = venueService.getAllVenues();
            List<Vendor> vendors = vendorService.getAllVendors();
            List<Resource> resources = schedulingService.getAllResources();

            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle(existing == null ? "Add Timeline Task" : "Edit Timeline Task");
            dialog.setHeaderText("Venue, vendor, and resource schedule overlaps are automatically detected.");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType saveType = new ButtonType("Save Task", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

            ComboBox<Event> evCombo = new ComboBox<>(FXCollections.observableArrayList(events));
            if (existing != null) {
                events.stream().filter(e -> e.getEventId() == existing.getEventId()).findFirst().ifPresent(evCombo::setValue);
            } else {
                evCombo.getSelectionModel().selectFirst();
            }

            TextField titleField = new TextField(existing != null ? existing.getTaskTitle() : "");
            DatePicker datePicker = new DatePicker(existing != null ? existing.getScheduleDate()
                    : evCombo.getValue().getStartDate());
            TextField startField = new TextField(existing != null ? existing.getStartTime().toString() : "09:00");
            TextField endField = new TextField(existing != null ? existing.getEndTime().toString() : "11:00");

            ComboBox<Venue> venueCombo = new ComboBox<>();
            venueCombo.getItems().add(null);
            venueCombo.getItems().addAll(venues);
            if (existing != null && existing.getVenueId() != null) {
                venues.stream().filter(v -> v.getVenueId() == existing.getVenueId()).findFirst().ifPresent(venueCombo::setValue);
            }

            ComboBox<Vendor> vendorCombo = new ComboBox<>();
            vendorCombo.getItems().add(null);
            vendorCombo.getItems().addAll(vendors);
            if (existing != null && existing.getVendorId() != null) {
                vendors.stream().filter(v -> v.getVendorId() == existing.getVendorId()).findFirst().ifPresent(vendorCombo::setValue);
            }

            ComboBox<Resource> resCombo = new ComboBox<>();
            resCombo.getItems().add(null);
            resCombo.getItems().addAll(resources);
            if (existing != null && existing.getResourceId() != null) {
                resources.stream().filter(r -> r.getResourceId() == existing.getResourceId()).findFirst().ifPresent(resCombo::setValue);
            }

            ComboBox<String> statusCombo = new ComboBox<>(FXCollections.observableArrayList(
                    "Scheduled", "In Progress", "Completed", "Delayed"));
            statusCombo.setValue(existing != null ? existing.getStatus() : "Scheduled");
            TextField notesField = new TextField(existing != null && existing.getNotes() != null ? existing.getNotes() : "");

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event *:"), evCombo);
            grid.addRow(1, new Label("Task Title *:"), titleField);
            grid.addRow(2, new Label("Date *:"), datePicker);
            grid.addRow(3, new Label("Start Time (HH:mm) *:"), startField);
            grid.addRow(4, new Label("End Time (HH:mm) *:"), endField);
            grid.addRow(5, new Label("Venue (Optional):"), venueCombo);
            grid.addRow(6, new Label("Vendor (Optional):"), vendorCombo);
            grid.addRow(7, new Label("Resource (Optional):"), resCombo);
            grid.addRow(8, new Label("Status *:"), statusCombo);
            grid.addRow(9, new Label("Notes:"), notesField);
            VBox box = new VBox(grid);
            box.setPrefWidth(490);
            dialog.getDialogPane().setContent(box);

            Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    ScheduleItem item = existing != null ? existing : new ScheduleItem();
                    item.setEventId(evCombo.getValue().getEventId());
                    item.setTaskTitle(titleField.getText().trim());
                    item.setScheduleDate(datePicker.getValue());
                    item.setStartTime(ValidationUtil.parseTime(startField.getText(), "Start Time"));
                    item.setEndTime(ValidationUtil.parseTime(endField.getText(), "End Time"));
                    item.setVenueId(venueCombo.getValue() != null ? venueCombo.getValue().getVenueId() : null);
                    item.setVendorId(vendorCombo.getValue() != null ? vendorCombo.getValue().getVendorId() : null);
                    item.setResourceId(resCombo.getValue() != null ? resCombo.getValue().getResourceId() : null);
                    item.setStatus(statusCombo.getValue());
                    item.setNotes(notesField.getText().trim());
                    if (existing == null) {
                        schedulingService.createScheduleItem(item);
                    } else {
                        schedulingService.updateScheduleItem(item);
                    }
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Schedule Conflict / Validation", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == saveType);
            if (dialog.showAndWait().orElse(false)) {
                loadSchedules();
                notifySuccess("Schedule Saved", "Timeline task saved without conflicts.");
            }
        } catch (Exception ex) {
            notifyError("Schedule Dialog Error", ex.getMessage());
        }
    }

    @FXML
    private void handleAllocateResource() {
        try {
            List<Event> events = eventService.getAllEvents();
            List<Resource> resources = schedulingService.getAllResources();
            if (events.isEmpty() || resources.isEmpty()) {
                notifyError("Missing Data", "Ensure at least one Event and one Resource exist.");
                return;
            }
            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle("Allocate Resource to Event");
            dialog.setHeaderText("Checks available inventory across overlapping event schedules.");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType saveType = new ButtonType("Allocate", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

            ComboBox<Event> evCombo = new ComboBox<>(FXCollections.observableArrayList(events));
            evCombo.getSelectionModel().selectFirst();
            ComboBox<Resource> resCombo = new ComboBox<>(FXCollections.observableArrayList(resources));
            resCombo.getSelectionModel().selectFirst();
            TextField qtyField = new TextField("1");
            TextField notesField = new TextField();

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event *:"), evCombo);
            grid.addRow(1, new Label("Resource *:"), resCombo);
            grid.addRow(2, new Label("Quantity *:"), qtyField);
            grid.addRow(3, new Label("Notes:"), notesField);
            dialog.getDialogPane().setContent(new VBox(grid));

            Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
            saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    int qty = ValidationUtil.parsePositiveInt(qtyField.getText(), "Quantity");
                    schedulingService.allocateResource(
                            evCombo.getValue().getEventId(),
                            resCombo.getValue(),
                            qty,
                            notesField.getText().trim()
                    );
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Allocation Error", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == saveType);
            if (dialog.showAndWait().orElse(false)) {
                loadAllocations();
                notifySuccess("Resource Allocated", "Resource quantity reserved for event.");
            }
        } catch (Exception ex) {
            notifyError("Allocation Dialog Error", ex.getMessage());
        }
    }

    @FXML
    private void handleRemoveAllocation() {
        EventResource selected = allocTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Selection", "Select a resource allocation to remove.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Resource Allocation",
                selected.getResourceName() + " from " + selected.getEventName())) {
            try {
                schedulingService.removeResourceAllocation(selected.getEventResourceId());
                loadAllocations();
                notifySuccess("Removed", "Resource allocation released.");
            } catch (Exception ex) {
                notifyError("Remove Failed", ex.getMessage());
            }
        }
    }

    @FXML
    private void handleAddResource() {
        showResourceFormDialog(null);
    }

    @FXML
    private void handleEditResource() {
        Resource selected = resourcesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Resource Selected", "Select a resource to edit.");
            return;
        }
        showResourceFormDialog(selected);
    }

    @FXML
    private void handleDeleteResource() {
        Resource selected = resourcesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Resource Selected", "Select a resource to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Resource", selected.getResourceName())) {
            try {
                schedulingService.deleteResource(selected.getResourceId(), selected.getResourceName());
                loadResources();
                loadAllocations();
                notifySuccess("Resource Deleted", "Resource removed from catalog.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    private void showResourceFormDialog(Resource existing) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle(existing == null ? "Add Resource" : "Edit Resource");
        dialog.setHeaderText("Configure equipment, staff, or logistical resource");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveType = new ButtonType("Save Resource", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(existing != null ? existing.getResourceName() : "");
        ComboBox<String> typeCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Equipment", "Staff", "Furniture", "Technology", "Transport", "Other"));
        typeCombo.setValue(existing != null ? existing.getResourceType() : "Equipment");
        TextField qtyField = new TextField(existing != null ? String.valueOf(existing.getTotalQuantity()) : "10");
        TextField costField = new TextField(existing != null ? existing.getUnitCost().toPlainString() : "50.00");
        TextField descField = new TextField(existing != null && existing.getDescription() != null ? existing.getDescription() : "");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Resource Name *:"), nameField);
        grid.addRow(1, new Label("Type *:"), typeCombo);
        grid.addRow(2, new Label("Total Quantity *:"), qtyField);
        grid.addRow(3, new Label("Unit Cost ($) *:"), costField);
        grid.addRow(4, new Label("Description:"), descField);
        dialog.getDialogPane().setContent(new VBox(grid));

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            try {
                Resource r = existing != null ? existing : new Resource();
                r.setResourceName(nameField.getText().trim());
                r.setResourceType(typeCombo.getValue());
                r.setTotalQuantity(ValidationUtil.parsePositiveInt(qtyField.getText(), "Total Quantity"));
                r.setUnitCost(ValidationUtil.parseNonNegativeAmount(costField.getText(), "Unit Cost"));
                r.setDescription(descField.getText().trim());
                if (existing == null) {
                    schedulingService.createResource(r);
                } else {
                    schedulingService.updateResource(r);
                }
            } catch (Exception ex) {
                evt.consume();
                DialogHelper.showError(SceneManager.getPrimaryStage(), "Resource Error", ex.getMessage());
            }
        });

        dialog.setResultConverter(btn -> btn == saveType);
        if (dialog.showAndWait().orElse(false)) {
            loadResources();
            notifySuccess("Resource Saved", "Resource inventory updated.");
        }
    }

    private String formatMoney(BigDecimal val) {
        return String.format("$%,.2f", val == null ? BigDecimal.ZERO : val);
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
