package com.eventsphere.service;

import com.eventsphere.model.ActivityLog;
import com.eventsphere.model.Budget;
import com.eventsphere.model.Event;
import com.eventsphere.model.EventGuest;
import com.eventsphere.model.EventVendor;
import com.eventsphere.model.ScheduleItem;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates structured analytical reports and exports them to CSV or styled PDF via OpenPDF.
 */
public class ReportService {

    public static class ReportTable {
        private final String title;
        private final String summary;
        private final List<String> headers;
        private final List<List<String>> rows;

        public ReportTable(String title, String summary, List<String> headers, List<List<String>> rows) {
            this.title = title;
            this.summary = summary;
            this.headers = headers;
            this.rows = rows;
        }

        public String getTitle() {
            return title;
        }

        public String getSummary() {
            return summary;
        }

        public List<String> getHeaders() {
            return headers;
        }

        public List<List<String>> getRows() {
            return rows;
        }
    }

    private final EventService eventService = new EventService();
    private final GuestService guestService = new GuestService();
    private final VendorService vendorService = new VendorService();
    private final BudgetService budgetService = new BudgetService();
    private final SchedulingService schedulingService = new SchedulingService();
    private final ActivityLogService logService = new ActivityLogService();

    public ReportTable generateReport(String reportType) throws SQLException {
        return switch (reportType) {
            case "Guest Report" -> buildGuestReport();
            case "Vendor Report" -> buildVendorReport();
            case "Budget Report" -> buildBudgetReport();
            case "Event Execution Report" -> buildExecutionReport();
            case "Activity History" -> buildActivityHistoryReport();
            default -> buildEventSummaryReport();
        };
    }

    private ReportTable buildEventSummaryReport() throws SQLException {
        List<Event> events = eventService.getAllEvents();
        List<String> headers = List.of("ID", "Event Name", "Type", "Dates", "Venue", "Guests", "Budget", "Status");
        List<List<String>> rows = new ArrayList<>();
        BigDecimal totalBudget = BigDecimal.ZERO;
        for (Event e : events) {
            totalBudget = totalBudget.add(e.getBudget() == null ? BigDecimal.ZERO : e.getBudget());
            rows.add(List.of(
                    String.valueOf(e.getEventId()),
                    safe(e.getEventName()),
                    safe(e.getEventType()),
                    e.getStartDate() + " to " + e.getEndDate(),
                    safe(e.getVenueName(), "Unassigned"),
                    String.valueOf(e.getExpectedGuests()),
                    "$" + formatMoney(e.getBudget()),
                    safe(e.getStatus())
            ));
        }
        String summary = String.format("Total Events: %d | Combined Allocated Budget: $%s",
                events.size(), formatMoney(totalBudget));
        return new ReportTable("Event Summary Report", summary, headers, rows);
    }

    private ReportTable buildGuestReport() throws SQLException {
        List<EventGuest> list = guestService.getAssignments(null, null, null);
        List<String> headers = List.of("Event", "Guest Name", "Email", "Phone", "Invitation", "RSVP Status");
        List<List<String>> rows = new ArrayList<>();
        long confirmed = 0;
        for (EventGuest eg : list) {
            if ("Confirmed".equalsIgnoreCase(eg.getRsvpStatus())) {
                confirmed++;
            }
            rows.add(List.of(
                    safe(eg.getEventName()),
                    safe(eg.getGuestName()),
                    safe(eg.getGuestEmail()),
                    safe(eg.getGuestPhone()),
                    safe(eg.getInvitationStatus()),
                    safe(eg.getRsvpStatus())
            ));
        }
        String summary = String.format("Total Event Invitations: %d | Confirmed RSVPs: %d", list.size(), confirmed);
        return new ReportTable("Guest & RSVP Report", summary, headers, rows);
    }

    private ReportTable buildVendorReport() throws SQLException {
        List<EventVendor> list = vendorService.getAllAssignments();
        List<String> headers = List.of("Event", "Vendor Name", "Category", "Agreed Price", "Status", "Notes");
        List<List<String>> rows = new ArrayList<>();
        BigDecimal totalAgreed = BigDecimal.ZERO;
        for (EventVendor ev : list) {
            totalAgreed = totalAgreed.add(ev.getAgreedPrice() == null ? BigDecimal.ZERO : ev.getAgreedPrice());
            rows.add(List.of(
                    safe(ev.getEventName()),
                    safe(ev.getVendorName()),
                    safe(ev.getVendorCategory()),
                    "$" + formatMoney(ev.getAgreedPrice()),
                    safe(ev.getAssignmentStatus()),
                    safe(ev.getServiceNotes())
            ));
        }
        String summary = String.format("Active Vendor Assignments: %d | Total Contracted Value: $%s",
                list.size(), formatMoney(totalAgreed));
        return new ReportTable("Vendor Coordination Report", summary, headers, rows);
    }

    private ReportTable buildBudgetReport() throws SQLException {
        List<Budget> budgets = budgetService.getAllBudgets();
        List<String> headers = List.of("Event", "Allocated", "Package Cost", "Total Expenses", "Remaining", "Utilization");
        List<List<String>> rows = new ArrayList<>();
        BigDecimal totalAlloc = BigDecimal.ZERO;
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (Budget b : budgets) {
            totalAlloc = totalAlloc.add(b.getAllocatedAmount());
            totalSpent = totalSpent.add(b.getTotalExpenses());
            rows.add(List.of(
                    safe(b.getEventName()),
                    "$" + formatMoney(b.getAllocatedAmount()),
                    "$" + formatMoney(b.getPackageCost()),
                    "$" + formatMoney(b.getTotalExpenses()),
                    "$" + formatMoney(b.getRemainingBudget()),
                    String.format("%.1f%%", b.getUtilizationRatio() * 100)
            ));
        }
        String summary = String.format("Total Allocated: $%s | Total Spent: $%s | Remaining: $%s",
                formatMoney(totalAlloc), formatMoney(totalSpent), formatMoney(totalAlloc.subtract(totalSpent)));
        return new ReportTable("Budget & Financial Report", summary, headers, rows);
    }

    private ReportTable buildExecutionReport() throws SQLException {
        List<ScheduleItem> schedules = schedulingService.getSchedules(null);
        List<String> headers = List.of("Event", "Task", "Date", "Time Window", "Venue", "Vendor", "Status");
        List<List<String>> rows = new ArrayList<>();
        long completed = 0;
        for (ScheduleItem s : schedules) {
            if ("Completed".equalsIgnoreCase(s.getStatus())) {
                completed++;
            }
            rows.add(List.of(
                    safe(s.getEventName()),
                    safe(s.getTaskTitle()),
                    String.valueOf(s.getScheduleDate()),
                    s.getStartTime() + " - " + s.getEndTime(),
                    safe(s.getVenueName(), "-"),
                    safe(s.getVendorName(), "-"),
                    safe(s.getStatus())
            ));
        }
        String summary = String.format("Scheduled Execution Tasks: %d | Completed: %d", schedules.size(), completed);
        return new ReportTable("Event Execution Timeline Report", summary, headers, rows);
    }

    private ReportTable buildActivityHistoryReport() throws SQLException {
        List<ActivityLog> logs = logService.getRecentLogs(200);
        List<String> headers = List.of("Log ID", "Timestamp", "User", "Module", "Action", "Details");
        List<List<String>> rows = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        for (ActivityLog log : logs) {
            rows.add(List.of(
                    String.valueOf(log.getLogId()),
                    log.getCreatedAt() == null ? "-" : log.getCreatedAt().format(fmt),
                    safe(log.getUsername()),
                    safe(log.getModule()),
                    safe(log.getAction()),
                    safe(log.getDetails())
            ));
        }
        String summary = "Showing latest " + logs.size() + " recorded audit entries.";
        return new ReportTable("System Activity History", summary, headers, rows);
    }

    public void exportToCsv(ReportTable report, File targetFile) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(targetFile.toPath(), StandardCharsets.UTF_8)) {
            writer.write(escapeCsv(report.getTitle()));
            writer.newLine();
            writer.write(escapeCsv(report.getSummary()));
            writer.newLine();
            writer.newLine();

            writer.write(joinCsvRow(report.getHeaders()));
            writer.newLine();
            for (List<String> row : report.getRows()) {
                writer.write(joinCsvRow(row));
                writer.newLine();
            }
        }
        logService.log("EXPORT_CSV", "Reports", "Exported '" + report.getTitle() + "' to " + targetFile.getName());
    }

    public void exportToPdf(ReportTable report, File targetFile) throws IOException {
        Document document = new Document(PageSize.A4.rotate(), 32, 32, 36, 36);
        try (FileOutputStream fos = new FileOutputStream(targetFile)) {
            PdfWriter.getInstance(document, fos);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(15, 23, 42));
            Font subFont = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(100, 116, 139));
            Font summaryFont = new Font(Font.HELVETICA, 11, Font.BOLD, new Color(109, 40, 217));
            Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font cellFont = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(30, 41, 59));

            Paragraph title = new Paragraph("EventSphere — " + report.getTitle(), titleFont);
            title.setSpacingAfter(4);
            document.add(title);

            Paragraph meta = new Paragraph("Generated: "
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), subFont);
            meta.setSpacingAfter(6);
            document.add(meta);

            Paragraph summary = new Paragraph(report.getSummary(), summaryFont);
            summary.setSpacingAfter(14);
            document.add(summary);

            PdfPTable table = new PdfPTable(report.getHeaders().size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);

            Color headerBg = new Color(30, 27, 75);
            Color zebraBg = new Color(248, 250, 252);

            for (String h : report.getHeaders()) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setBackgroundColor(headerBg);
                cell.setPadding(7);
                cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                cell.setBorderColor(new Color(203, 213, 225));
                table.addCell(cell);
            }

            for (int r = 0; r < report.getRows().size(); r++) {
                List<String> row = report.getRows().get(r);
                for (String val : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(val == null ? "" : val, cellFont));
                    cell.setPadding(6);
                    cell.setBorderColor(new Color(226, 232, 240));
                    if (r % 2 == 1) {
                        cell.setBackgroundColor(zebraBg);
                    }
                    table.addCell(cell);
                }
            }

            document.add(table);
            document.close();
        } catch (Exception e) {
            throw new IOException("Failed to generate PDF report: " + e.getMessage(), e);
        }
        logService.log("EXPORT_PDF", "Reports", "Exported '" + report.getTitle() + "' to " + targetFile.getName());
    }

    private String joinCsvRow(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(cells.get(i)));
        }
        return sb.toString();
    }

    private String escapeCsv(String raw) {
        String val = raw == null ? "" : raw;
        boolean needsQuotes = val.contains(",") || val.contains("\"") || val.contains("\n") || val.contains("\r");
        if (!needsQuotes) {
            return val;
        }
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }

    private String formatMoney(BigDecimal val) {
        return String.format("%,.2f", val == null ? BigDecimal.ZERO : val);
    }

    private String safe(String val) {
        return safe(val, "");
    }

    private String safe(String val, String fallback) {
        return val == null || val.isBlank() ? fallback : val;
    }
}
