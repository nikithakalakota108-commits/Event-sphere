package com.eventsphere.controller;

import com.eventsphere.model.ActivityLog;
import com.eventsphere.service.ActivityLogService;
import com.eventsphere.service.ReportService;
import com.eventsphere.service.ReportService.ReportTable;
import com.eventsphere.view.DialogHelper;
import com.eventsphere.view.IconUtil;
import com.eventsphere.view.SceneManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for Operational Reports, Activity Audit History, and CSV/PDF export.
 */
public class ReportController implements MainShellController.ShellAware {

    @FXML private Button refreshRepBtn;
    @FXML private Button exportCsvBtn;
    @FXML private Button exportPdfBtn;
    @FXML private Button exportLogsCsvBtn;
    @FXML private Button exportLogsPdfBtn;

    @FXML private ComboBox<String> reportTypeCombo;
    @FXML private Label reportTitleLabel;
    @FXML private Label reportSummaryLabel;
    @FXML private TableView<List<String>> reportTable;

    @FXML private TextField logSearchField;
    @FXML private ComboBox<String> logModuleCombo;
    @FXML private Label logCountLabel;
    @FXML private TableView<ActivityLog> logsTable;
    @FXML private TableColumn<ActivityLog, String> lIdCol;
    @FXML private TableColumn<ActivityLog, String> lTimeCol;
    @FXML private TableColumn<ActivityLog, String> lUserCol;
    @FXML private TableColumn<ActivityLog, String> lModuleCol;
    @FXML private TableColumn<ActivityLog, String> lActionCol;
    @FXML private TableColumn<ActivityLog, String> lDetailsCol;

    private final ReportService reportService = new ReportService();
    private final ActivityLogService logService = new ActivityLogService();
    private MainShellController shell;
    private ReportTable currentReport;

    @Override
    public void setShellController(MainShellController shell) {
        this.shell = shell;
    }

    @FXML
    public void initialize() {
        refreshRepBtn.setGraphic(IconUtil.createIcon(IconUtil.REFRESH, 14, "btn-icon"));
        exportCsvBtn.setGraphic(IconUtil.createIcon(IconUtil.DOWNLOAD, 14, "btn-icon"));
        exportPdfBtn.setGraphic(IconUtil.createIcon(IconUtil.DOWNLOAD, 14, "btn-icon"));
        exportLogsCsvBtn.setGraphic(IconUtil.createIcon(IconUtil.DOWNLOAD, 14, "btn-icon"));
        exportLogsPdfBtn.setGraphic(IconUtil.createIcon(IconUtil.DOWNLOAD, 14, "btn-icon"));

        reportTypeCombo.setItems(FXCollections.observableArrayList(
                "Event Summary Report",
                "Guest Report",
                "Vendor Report",
                "Budget Report",
                "Event Execution Report"
        ));
        reportTypeCombo.getSelectionModel().selectFirst();
        reportTypeCombo.valueProperty().addListener((o, a, b) -> generateSelectedReport());

        logModuleCombo.setItems(FXCollections.observableArrayList(
                "All", "Authentication", "Events", "Guests", "Venues", "Vendors",
                "Budgets", "Scheduling", "Resources", "Packages", "Reports", "System"));
        logModuleCombo.getSelectionModel().selectFirst();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        lIdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getLogId())));
        lTimeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCreatedAt() == null ? "" : c.getValue().getCreatedAt().format(fmt)));
        lUserCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        lModuleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getModule()));
        lActionCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAction()));
        lDetailsCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDetails()));
        logsTable.setPlaceholder(DialogHelper.createEmptyState("No Activity Logs", "No audit records match your filter."));

        logSearchField.textProperty().addListener((o, a, b) -> loadLogs());
        logModuleCombo.valueProperty().addListener((o, a, b) -> loadLogs());

        generateSelectedReport();
        loadLogs();
    }

    @FXML
    private void generateSelectedReport() {
        try {
            String type = reportTypeCombo.getValue();
            currentReport = reportService.generateReport(type);
            reportTitleLabel.setText(currentReport.getTitle());
            reportSummaryLabel.setText(currentReport.getSummary());

            reportTable.getColumns().clear();
            for (int i = 0; i < currentReport.getHeaders().size(); i++) {
                final int colIdx = i;
                TableColumn<List<String>, String> col = new TableColumn<>(currentReport.getHeaders().get(i));
                col.setCellValueFactory(data -> {
                    List<String> row = data.getValue();
                    return new SimpleStringProperty(colIdx < row.size() ? row.get(colIdx) : "");
                });
                reportTable.getColumns().add(col);
            }
            reportTable.setItems(FXCollections.observableArrayList(currentReport.getRows()));
            reportTable.setPlaceholder(DialogHelper.createEmptyState("Empty Report", "No rows available for this report yet."));
        } catch (Exception ex) {
            notifyError("Report Error", ex.getMessage());
        }
    }

    private void loadLogs() {
        try {
            List<ActivityLog> logs = logService.searchLogs(logSearchField.getText(), logModuleCombo.getValue());
            logsTable.setItems(FXCollections.observableArrayList(logs));
            logCountLabel.setText(logs.size() + " entries");
        } catch (Exception ex) {
            notifyError("Logs Load Error", ex.getMessage());
        }
    }

    @FXML
    private void handleExportCsv() {
        if (currentReport == null) {
            return;
        }
        exportReport(currentReport, true);
    }

    @FXML
    private void handleExportPdf() {
        if (currentReport == null) {
            return;
        }
        exportReport(currentReport, false);
    }

    @FXML
    private void handleExportLogsCsv() {
        try {
            exportReport(reportService.generateReport("Activity History"), true);
        } catch (Exception ex) {
            notifyError("Export Error", ex.getMessage());
        }
    }

    @FXML
    private void handleExportLogsPdf() {
        try {
            exportReport(reportService.generateReport("Activity History"), false);
        } catch (Exception ex) {
            notifyError("Export Error", ex.getMessage());
        }
    }

    private void exportReport(ReportTable report, boolean csv) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(csv ? "Export Report as CSV" : "Export Report as PDF");
        String slug = report.getTitle().toLowerCase().replaceAll("[^a-z0-9]+", "_");
        chooser.setInitialFileName(slug + (csv ? ".csv" : ".pdf"));
        chooser.getExtensionFilters().add(csv
                ? new FileChooser.ExtensionFilter("CSV Files (*.csv)", "*.csv")
                : new FileChooser.ExtensionFilter("PDF Documents (*.pdf)", "*.pdf"));

        File file = chooser.showSaveDialog(SceneManager.getPrimaryStage());
        if (file == null) {
            return;
        }
        try {
            if (csv) {
                reportService.exportToCsv(report, file);
            } else {
                reportService.exportToPdf(report, file);
            }
            loadLogs();
            notifySuccess("Export Complete", "Saved report to " + file.getName());
        } catch (Exception ex) {
            notifyError("Export Failed", ex.getMessage());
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
