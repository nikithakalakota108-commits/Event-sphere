package com.eventsphere;

import com.eventsphere.config.AppConfig;
import com.eventsphere.service.ReportService;
import com.eventsphere.service.ReportService.ReportTable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportExportTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void resetOverride() {
        AppConfig.setOverrideDbPath(null);
    }

    @Test
    void exportsCsvAndPdfReports() throws Exception {
        AppConfig.setOverrideDbPath(tempDir.resolve("export_test.db").toString());
        ReportService service = new ReportService();
        ReportTable table = new ReportTable(
                "Sample Event Summary",
                "Total Events: 1 | Total Budget: $5,000.00",
                List.of("ID", "Event", "Status"),
                List.of(List.of("1", "Tech Summit, 2026", "Planned"))
        );

        File csvFile = tempDir.resolve("report.csv").toFile();
        service.exportToCsv(table, csvFile);
        assertTrue(csvFile.exists());
        String csvContent = Files.readString(csvFile.toPath());
        assertTrue(csvContent.contains("\"Tech Summit, 2026\""));

        File pdfFile = tempDir.resolve("report.pdf").toFile();
        service.exportToPdf(table, pdfFile);
        assertTrue(pdfFile.exists());
        byte[] header = Files.readAllBytes(pdfFile.toPath());
        assertTrue(header.length > 500);
        assertEquals('%', (char) header[0]);
        assertEquals('P', (char) header[1]);
        assertEquals('D', (char) header[2]);
        assertEquals('F', (char) header[3]);
    }
}
