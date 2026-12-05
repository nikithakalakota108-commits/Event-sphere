package com.eventsphere.controller;

import com.eventsphere.model.Event;
import com.eventsphere.model.ServicePackage;
import com.eventsphere.service.EventService;
import com.eventsphere.service.PackageService;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for Service Packages (Basic, Premium, Custom) with visual tier cards and event application.
 */
public class PackageController implements MainShellController.ShellAware {

    @FXML private HBox tierCardsContainer;
    @FXML private Button editPkgBtn;
    @FXML private Button delPkgBtn;
    @FXML private Button newPkgBtn;
    @FXML private Button applyPkgBtn;

    @FXML private TableView<ServicePackage> packagesTable;
    @FXML private TableColumn<ServicePackage, String> pNameCol;
    @FXML private TableColumn<ServicePackage, String> pCatCol;
    @FXML private TableColumn<ServicePackage, String> pPriceCol;
    @FXML private TableColumn<ServicePackage, String> pServicesCol;

    @FXML private ComboBox<Event> targetEventCombo;
    @FXML private ComboBox<ServicePackage> packageSelectCombo;
    @FXML private CheckBox chkLiveStream;
    @FXML private CheckBox chkStageBrand;
    @FXML private CheckBox chkVipLounge;
    @FXML private TextArea customNotesArea;
    @FXML private TextField manualAddonField;
    @FXML private Label totalEstimateLabel;

    private final PackageService packageService = new PackageService();
    private final EventService eventService = new EventService();
    private MainShellController shell;
    private final List<VBox> tierCards = new ArrayList<>();

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        editPkgBtn.setGraphic(IconUtil.createIcon(IconUtil.EDIT, 14, "btn-icon"));
        delPkgBtn.setGraphic(IconUtil.createIcon(IconUtil.TRASH, 14, "btn-icon"));
        newPkgBtn.setGraphic(IconUtil.createIcon(IconUtil.PLUS, 15, "btn-icon"));
        applyPkgBtn.setGraphic(IconUtil.createIcon(IconUtil.CHECK_CIRCLE, 15, "btn-icon"));

        pNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPackageName()));
        pCatCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory()));
        pCatCol.setCellFactory(StatusBadgeCell.forColumn());
        pPriceCol.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("$%,.2f", c.getValue().getBasePrice())));
        pServicesCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getIncludedServices()));

        packagesTable.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b != null) {
                packageSelectCombo.setValue(b);
            }
        });

        packageSelectCombo.valueProperty().addListener((o, a, b) -> {
            recalculateEstimate();
            highlightSelectedTierCard(b);
        });
        chkLiveStream.selectedProperty().addListener((o, a, b) -> recalculateEstimate());
        chkStageBrand.selectedProperty().addListener((o, a, b) -> recalculateEstimate());
        chkVipLounge.selectedProperty().addListener((o, a, b) -> recalculateEstimate());
        manualAddonField.textProperty().addListener((o, a, b) -> recalculateEstimate());

        loadData();
    }

    private void loadData() {
        try {
            List<ServicePackage> pkgs = packageService.getAllPackages();
            packagesTable.setItems(FXCollections.observableArrayList(pkgs));
            packageSelectCombo.setItems(FXCollections.observableArrayList(pkgs));
            buildTierCards(pkgs);
            if (!pkgs.isEmpty()) {
                packageSelectCombo.getSelectionModel().selectFirst();
            }

            List<Event> events = eventService.getAllEvents();
            targetEventCombo.setItems(FXCollections.observableArrayList(events));
            if (!events.isEmpty()) {
                targetEventCombo.getSelectionModel().selectFirst();
            }
            recalculateEstimate();
        } catch (Exception ex) {
            notifyError("Load Packages Failed", ex.getMessage());
        }
    }

    private void buildTierCards(List<ServicePackage> pkgs) {
        tierCardsContainer.getChildren().clear();
        tierCards.clear();
        for (int i = 0; i < Math.min(3, pkgs.size()); i++) {
            ServicePackage pkg = pkgs.get(i);
            Label catBadge = new Label(pkg.getCategory());
            catBadge.getStyleClass().addAll("badge", StatusBadgeCell.resolveBadgeStyle(pkg.getCategory()));

            Label priceLbl = new Label(String.format("$%,.0f", pkg.getBasePrice()));
            priceLbl.getStyleClass().add("tier-price");

            HBox top = new HBox(catBadge, new Region(), priceLbl);
            HBox.setHgrow(top.getChildren().get(1), Priority.ALWAYS);

            Label nameLbl = new Label(pkg.getPackageName());
            nameLbl.getStyleClass().add("section-title");

            Label descLbl = new Label(pkg.getDescription() == null ? pkg.getIncludedServices() : pkg.getDescription());
            descLbl.getStyleClass().add("muted-text");
            descLbl.setWrapText(true);

            VBox card = new VBox(8, top, nameLbl, descLbl);
            card.getStyleClass().add("tier-card");
            card.setUserData(pkg);
            HBox.setHgrow(card, Priority.ALWAYS);
            card.setPrefWidth(280);
            card.setOnMouseClicked(e -> {
                packageSelectCombo.setValue(pkg);
                packagesTable.getSelectionModel().select(pkg);
            });

            tierCards.add(card);
            tierCardsContainer.getChildren().add(card);
        }
    }

    private void highlightSelectedTierCard(ServicePackage selected) {
        for (VBox card : tierCards) {
            card.getStyleClass().remove("tier-card-selected");
            if (selected != null && card.getUserData() instanceof ServicePackage sp
                    && sp.getPackageId() == selected.getPackageId()) {
                card.getStyleClass().add("tier-card-selected");
            }
        }
    }

    private void recalculateEstimate() {
        ServicePackage pkg = packageSelectCombo.getValue();
        BigDecimal base = pkg != null && pkg.getBasePrice() != null ? pkg.getBasePrice() : BigDecimal.ZERO;
        BigDecimal addon = computeAddonCost();
        BigDecimal total = base.add(addon);
        totalEstimateLabel.setText(String.format("Estimated Package Total: $%,.2f", total));
    }

    private BigDecimal computeAddonCost() {
        BigDecimal total = BigDecimal.ZERO;
        if (chkLiveStream.isSelected()) {
            total = total.add(new BigDecimal("450.00"));
        }
        if (chkStageBrand.isSelected()) {
            total = total.add(new BigDecimal("350.00"));
        }
        if (chkVipLounge.isSelected()) {
            total = total.add(new BigDecimal("600.00"));
        }
        try {
            String raw = manualAddonField.getText();
            if (raw != null && !raw.isBlank()) {
                BigDecimal manual = new BigDecimal(raw.trim());
                if (manual.compareTo(BigDecimal.ZERO) > 0) {
                    total = total.add(manual);
                }
            }
        } catch (NumberFormatException ignored) {
        }
        return total;
    }

    @FXML
    private void handleApplyPackage() {
        Event targetEvent = targetEventCombo.getValue();
        ServicePackage pkg = packageSelectCombo.getValue();
        if (targetEvent == null || pkg == null) {
            notifyError("Missing Selection", "Select both an Event and a Service Package.");
            return;
        }
        try {
            BigDecimal manual = ValidationUtil.parseNonNegativeAmount(
                    manualAddonField.getText().isBlank() ? "0" : manualAddonField.getText(), "Manual Add-on Cost");
            BigDecimal addonTotal = computeAddonCost();
            if (manual.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Add-on cost cannot be negative.");
            }

            List<String> services = new ArrayList<>();
            if (chkLiveStream.isSelected()) {
                services.add("4K Live Streaming & Recording");
            }
            if (chkStageBrand.isSelected()) {
                services.add("Custom Stage Branding & Signage");
            }
            if (chkVipLounge.isSelected()) {
                services.add("VIP Lounge & Concierge Staff");
            }
            if (customNotesArea.getText() != null && !customNotesArea.getText().isBlank()) {
                services.add(customNotesArea.getText().trim());
            }

            packageService.applyPackageToEvent(
                    targetEvent.getEventId(),
                    pkg.getPackageId(),
                    String.join(", ", services),
                    addonTotal
            );
            notifySuccess("Package Applied",
                    "Applied '" + pkg.getPackageName() + "' to '" + targetEvent.getEventName()
                    + "' and updated budget & resource allocations.");
        } catch (Exception ex) {
            notifyError("Apply Package Error", ex.getMessage());
        }
    }

    @FXML
    private void handleCreatePackage() {
        showPackageFormDialog(null);
    }

    @FXML
    private void handleEditPackage() {
        ServicePackage selected = packagesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Package Selected", "Select a service package to edit.");
            return;
        }
        showPackageFormDialog(selected);
    }

    @FXML
    private void handleDeletePackage() {
        ServicePackage selected = packagesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            notifyError("No Package Selected", "Select a service package to delete.");
            return;
        }
        if (DialogHelper.confirmDelete(SceneManager.getPrimaryStage(), "Service Package", selected.getPackageName())) {
            try {
                packageService.deletePackage(selected.getPackageId(), selected.getPackageName());
                loadData();
                notifySuccess("Package Deleted", "'" + selected.getPackageName() + "' removed.");
            } catch (Exception ex) {
                notifyError("Delete Failed", ex.getMessage());
            }
        }
    }

    private void showPackageFormDialog(ServicePackage existing) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.initOwner(SceneManager.getPrimaryStage());
        dialog.setTitle(existing == null ? "Create Service Package" : "Edit Service Package");
        dialog.setHeaderText("Configure package category, base pricing, and default resource bundle");
        DialogHelper.applyTheme(dialog.getDialogPane());

        ButtonType saveType = new ButtonType("Save Package", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        TextField nameField = new TextField(existing != null ? existing.getPackageName() : "");
        ComboBox<String> catCombo = new ComboBox<>(FXCollections.observableArrayList(
                "Basic Package", "Premium Package", "Custom Package"));
        catCombo.setValue(existing != null ? existing.getCategory() : "Basic Package");
        TextField priceField = new TextField(existing != null ? existing.getBasePrice().toPlainString() : "1500.00");
        TextArea servicesArea = new TextArea(existing != null ? existing.getIncludedServices() : "");
        servicesArea.setPrefRowCount(3);
        TextField resourcesField = new TextField(existing != null && existing.getDefaultResources() != null
                ? existing.getDefaultResources() : "Wireless Microphone Pack:2, Banquet Chairs:100");
        TextField descField = new TextField(existing != null && existing.getDescription() != null ? existing.getDescription() : "");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(10, 4, 10, 4));
        grid.addRow(0, new Label("Package Name *:"), nameField);
        grid.addRow(1, new Label("Category *:"), catCombo);
        grid.addRow(2, new Label("Base Price ($) *:"), priceField);
        grid.addRow(3, new Label("Included Services *:"), servicesArea);
        grid.addRow(4, new Label("Default Resources (Name:Qty,...):"), resourcesField);
        grid.addRow(5, new Label("Description:"), descField);
        VBox box = new VBox(grid);
        box.setPrefWidth(510);
        dialog.getDialogPane().setContent(box);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(saveType);
        saveBtn.addEventFilter(javafx.event.ActionEvent.ACTION, evt -> {
            try {
                ServicePackage p = existing != null ? existing : new ServicePackage();
                p.setPackageName(nameField.getText().trim());
                p.setCategory(catCombo.getValue());
                p.setBasePrice(ValidationUtil.parseNonNegativeAmount(priceField.getText(), "Base Price"));
                p.setIncludedServices(servicesArea.getText().trim());
                p.setDefaultResources(resourcesField.getText().trim());
                p.setDescription(descField.getText().trim());
                if (existing == null) {
                    packageService.createPackage(p);
                } else {
                    packageService.updatePackage(p);
                }
            } catch (Exception ex) {
                evt.consume();
                DialogHelper.showError(SceneManager.getPrimaryStage(), "Package Validation Error", ex.getMessage());
            }
        });

        dialog.setResultConverter(btn -> btn == saveType);
        if (dialog.showAndWait().orElse(false)) {
            loadData();
            notifySuccess("Package Saved", "Service package configuration saved.");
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
