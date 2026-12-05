package com.eventsphere;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class ResourcesPresenceTest {

    @Test
    void allFxmlCssAndSqlResourcesExist() {
        List<String> paths = List.of(
                "/fxml/login.fxml",
                "/fxml/main_shell.fxml",
                "/fxml/dashboard.fxml",
                "/fxml/events.fxml",
                "/fxml/guests.fxml",
                "/fxml/venues.fxml",
                "/fxml/vendors.fxml",
                "/fxml/budgets.fxml",
                "/fxml/scheduling.fxml",
                "/fxml/packages.fxml",
                "/fxml/reports.fxml",
                "/fxml/users.fxml",
                "/css/theme.css",
                "/css/components.css",
                "/css/login.css",
                "/database/schema.sql",
                "/database/sample_data.sql"
        );
        for (String path : paths) {
            assertNotNull(getClass().getResource(path), "Missing resource: " + path);
        }
    }
}
