package com.eventsphere.controller;

import com.eventsphere.model.Event;
import com.eventsphere.model.EventVendor;
import com.eventsphere.model.Vendor;
import com.eventsphere.service.EventService;
import com.eventsphere.service.VendorService;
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
import java.util.List;

/**
 * Controller for Vendor Management CRUD, category filtering, and conflict-checked Event assignment.
 */
public class VendorController implements MainShellController.ShellAware {

    @FXML private Label statTotalVendors;
    @FXML private Label statAvailableVendors;
    @FXML private Label statAssignments;
    @FXML private Label statContractValue;

    @FXML private Button editVendorBtn;
    @FXML private Button deleteVendorBtn;
    @FXML private Button addVendorBtn;
    @FXML private Button removeAssignBtn;
    @FXML private Button assignVendorBtn;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilterCombo;
    @FXML private Label vendorCountLabel;

    @FXML private TableView<Vendor> vendorsTable;
    @FXML private TableColumn<Vendor, String> vIdCol;
    @FXML private TableColumn<Vendor, String> vNameCol;
    @FXML private TableColumn<Vendor, String> vCatCol;
    @FXML private TableColumn<Vendor, String> vContactCol;
    @FXML private TableColumn<Vendor, String> vPriceCol;
    @FXML private TableColumn<Vendor, String> vAvailCol;
    @FXML private TableColumn<Vendor, String> vDescCol;

    @FXML private Label assignCountLabel;
    @FXML private TableView<EventVendor> assignmentsTable;
    @FXML private TableColumn<EventVendor, String> aEventCol;
    @FXML private TableColumn<EventVendor, String> aVendorCol;
    @FXML private TableColumn<EventVendor, String> aCatCol;
    @FXML private TableColumn<EventVendor, String> aPriceCol;
    @FXML private TableColumn<EventVendor, String> aStatusCol;
    @FXML private TableColumn<EventVendor, String> aNotesCol;

    private final VendorService vendorService = new VendorService();
    private final EventService eventService = new EventService();
    private MainShellController shell;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        editVendorBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        deleteVendorBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        addVendorBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
        removeAssignBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        assignVendorBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));

        categoryFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Catering", "Photography", "Decoration", "Transportation", "Audio and Lighting", "Other Services"));
        categoryFilterCombo.getSelectionModel().selectFirst();

        vIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getVendorId())));
        vNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVendorName()));
        applyStyledCell(vNameCol, "cell-primary");
        vCatCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        vContactCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getContactInfo()));
        vPriceCol.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getPrice())));
        applyStyledCell(vPriceCol, "cell-money");
        vAvailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAvailability()));
        vAvailCol.setCellFactory(StatusBadgeCell.forColumn());
        vDescCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getServiceDescription() == null ? "" : c.getValue().getServiceDescription()));
        vendorsTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Vendors Found", "Add a vendor or change the category filter."));

        aEventCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEventName()));
        aVendorCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVendorName()));
        applyStyledCell(aVendorCol, "cell-primary");
        aCatCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVendorCategory()));
        aPriceCol.setCellValueFactory(c -> new SimpleStringProperty(formatMoney(c.getValue().getAgreedPrice())));
        applyStyledCell(aPriceCol, "cell-money");
        aStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAssignmentStatus()));
        aStatusCol.setCellFactory(StatusBadgeCell.forColumn());
        aNotesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getServiceNotes() == null ? "" : c.getValue().getServiceNotes()));
        assignmentsTable.setPlaceholder(DialogHelper.createEmptyState(
                "No Vendor Assignments", "Assign vendors to events to track contracts and schedules."));

        searchField.textProperty().addListener((o, a, b) -> loadVendors());
        categoryFilterCombo.valueProperty().addListener((o, a, b) -> loadVendors());

        loadVendors();
        loadAssignments();
    }

    private <T> void applyStyledCell(TableColumn<T, String> col, String styleClass) {
        col.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove(styleClass);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    getStyleClass().add(styleClass);
                }
            }
        });
    }

    private void loadVendors() {
        try {
            List<Vendor> list = vendorService.searchVendors(searchField.getText(), categoryFilterCombo.getValue());
            vendorsTable.setItems(FXCollections.observableArrayList(list));
            vendorCountLabel.setText(list.size() + " vendors");

            List<Vendor> all = vendorService.getAllVendors();
            long avail = all.stream().filter(v -> "Available".equalsIgnoreCase(v.getAvailability())).count();
            statTotalVendors.setText(String.valueOf(all.size()));
            statAvailableVendors.setText(String.valueOf(avail));
        } catch (Exception ex) {
            notifyError("Load Vendors Failed", ex.getMessage());
        }
    }

    private void loadAssignments() {
        try {
            List<EventVendor> list = vendorService.getAllAssignments();
            assignmentsTable.setItems(FXCollections.observableArrayList(list));
            assignCountLabel.setText(list.size() + " assignments");

            BigDecimal totalContract = list.stream()
                    .map(a -> a.getAgreedPrice() == null ? BigDecimal.ZERO : a.getAgreedPrice())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            statAssignments.setText(String.valueOf(list.size()));
            statContractValue.setText(formatMoney(totalContract));
        } catch (Exception ex) {
            notifyError("Load Assignments Failed", ex.getMessage());
        }
    }

    @FXML
    private void handleAddVendor() {
        showVendorFormDialog(null);
    }

    @FXML
    private void handleEditVendor() {
        Vendor selected = vendorsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Vendor Selected", "Select a vendor to edit.");
            return;
        }
        showVendorFormDialog(selected);
    }

    @FXML
    private void handleDeleteVendor() {
        Vendor selected = vendorsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Vendor Selected", "Select a vendor to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Vendor", selected.getVendorName())) {
            try {
                vendorService.deleteVendor(selected.getVendorId(), selected.getVendorName());
                loadVendors();
                loadAssignments();
                notifySuccess("Vendor Deleted", "'" + selected.getVendorName() + "' deleted.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    @FXML
    private void handleAssignVendor() {
        try {
            List<Event> events = eventService.getAllEvents();
            List<Vendor> vendors = vendorService.getAllVendors();
            if (events.isEmpty() || vendors.isEmpty()) {
                notifyError("Missing Records", "Create at least one Event and one Vendor first.");
                return;
            }

            Dialog<Boolean> dialog = new Dialog<>();
            dialog.initOwner(SceneManager.getPrimaryStage());
            dialog.setTitle("Assign Vendor to Event");
            dialog.setHeaderText("Overlapping event schedules for the same vendor are automatically blocked.");
            DialogHelper.applyTheme(dialog.getDialogPane());

            ButtonType assignType = new ButtonType("Assign Vendor", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(assignType, ButtonType.CANCEL);

            ComboBox<Event> eventCombo = new ComboBox<>(FXCollections.observableArrayList(events));
            eventCombo.getSelectionModel().selectFirst();
            ComboBox<Vendor> vendorCombo = new ComboBox<>(FXCollections.observableArrayList(vendors));
            vendorCombo.getSelectionModel().selectFirst();
            TextField priceField = new TextField(vendors.get(0).getPrice().toPlainString());
            vendorCombo.valueProperty().addListener((o, a, b) -> {
                if (b != null) {
                    priceField.setText(b.getPrice().toPlainString());
                }
            });
            ComboBox<String> statusCombo = new ComboBox<>(FXCollections.observableArrayList(
                    "Assigned", "Confirmed", "Completed", "Cancelled"));
            statusCombo.setValue("Assigned");
            TextField notesField = new TextField();

            GridPane grid = new GridPane();
            grid.setHgap(12);
            grid.setVgap(10);
            grid.setPadding(new Insets(10, 4, 10, 4));
            grid.addRow(0, new Label("Event *:"), eventCombo);
            grid.addRow(1, new Label("Vendor *:"), vendorCombo);
            grid.addRow(2, new Label("Agreed Price ($) *:"), priceField);
            grid.addRow(3, new Label("Status:"), statusCombo);
            grid.addRow(4, new Label("Service Notes:"), notesField);
            dialog.getDialogPane().setContent(new VBox(grid));

            Button assignBtn = (Button) dialog.getDialogPane().lookupButton(assignType);
            assignBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
                try {
                    BigDecimal agreed = ValidationUtil.parseNonNegativeAmount(priceField.getText(), "Agreed Price");
                    vendorService.assignVendorToEvent(
                            eventCombo.getValue(),
                            vendorCombo.getValue(),
                            notesField.getText(),
                            agreed,
                            statusCombo.getValue()
                    );
                } catch (Exception ex) {
                    evt.consume();
                    DialogHelper.showError(SceneManager.getPrimaryStage(), "Vendor Assignment Conflict", ex.getMessage());
                }
            });

            dialog.setResultConverter(btn -> btn == assignType);
            if (dialog.showAndWait().orElse(false)) {
                loadAssignments();
                notifySuccess("Vendor Assigned", "Vendor scheduled for event successfully.");
            }
        } catch (Exception ex) {
            notifyError("Assignment Error", ex.getMessage());
        }
    }

    @FXML
    private void handleRemoveAssignment() {
        EventVendor selected = assignmentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Selection", "Select a vendor assignment row to remove.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Vendor Assignment",
                selected.getVendorName() + " from " + selected.getEventName())) {
            try {
                vendorService.removeAssignment(selected.getEventVendorId(),
                        selected.getVendorName() + " / " + selected.getEventName());
                loadAssignments();
                notifySuccess("Removed", "Vendor assignment deleted.");
            } catch (Exception ex) {
                notifyError("Remove Failed", ex.getMessage());
            }
        }
    }

    private void showVendorFormDialog(Vendor existing) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle(existing == null ? "Add Vendor" : "Edit Vendor");
        dialog.setHeaderText(existing == null ? "Register a new service vendor" : "Update '" + existing.getVendorName() + "'");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveType = new ButtonType("Save Vendor", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(existing != null ? existing.getVendorName() : "");
        TextField contactField = new TextField(existing != null ? existing.getContactInfo() : "");
        ComboBox<String> catCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Catering", "Photography", "Decoration", "Transportation", "Audio and Lighting", "Other Services"));
        catCombo.setValue(existing != null ? existing.getCategory() : "Catering");
        TextField priceField = new TextField(existing != null ? existing.getPrice().toPlainString() : "1000.00");
        ComboBox<String> availCombo = new ComboBox<>(FXCollections.observableArrayList("Available", "Busy", "Unavailable"));
        availCombo.setValue(existing != null ? existing.getAvailability() : "Available");
        TextArea descArea = new TextArea(existing != null && existing.getServiceDescription() != null ? existing.getServiceDescription() : "");
        descArea.setPrefRowCount(3);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Vendor Name *:"), nameField);
        grid.addRow(1, new Label("Contact Info *:"), contactField);
        grid.addRow(2, new Label("Category *:"), catCombo);
        grid.addRow(3, new Label("Price ($) *:"), priceField);
        grid.addRow(4, new Label("Availability *:"), availCombo);
        grid.addRow(5, new Label("Service Description:"), descArea);
        VBox box = new VBox(grid);
        box.setPrefWidth(470);
        dialog.getDialogPane().setContent(box);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            try {
                Vendor v = existing != null ? existing : new Vendor();
                v.setVendorName(nameField.getText().trim());
                v.setContactInfo(contactField.getText().trim());
                v.setCategory(catCombo.getValue());
                v.setPrice(ValidationUtil.parseNonNegativeAmount(priceField.getText(), "Price"));
                v.setAvailability(availCombo.getValue());
                v.setServiceDescription(descArea.getText().trim());
                if (existing == null) {
                    vendorService.createVendor(v);
                } else {
                    vendorService.updateVendor(v);
                }
            } catch (Exception ex) {
                evt.consume();
                DialogHelper.showError(SceneManager.getPrimaryStage(), "Vendor Validation Error", ex.getMessage());
            }
        });

        dialog.setResultConverter(btn -> btn == saveType);
        if (dialog.showAndWait().orElse(false)) {
            loadVendors();
            loadAssignments();
            notifySuccess("Vendor Saved", "Vendor profile saved to database.");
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
