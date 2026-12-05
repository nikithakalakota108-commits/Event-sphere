package com.eventsphere.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Loads and persists external SQLite database configuration from config/db.properties.
 */
public final class AppConfig {

    private static final Path CONFIG_PATH = Paths.get("config", "db.properties");
    private static final Properties PROPERTIES = new Properties();
    private static volatile String overrideDbPath;

    static {
        load();
    }

    private AppConfig() {
    }

    public static synchronized void load() {
        PROPERTIES.clear();
        if (Files.exists(CONFIG_PATH)) {
            try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
                PROPERTIES.load(in);
            } catch (IOException e) {
                System.err.println("Failed to load external config/db.properties: " + e.getMessage());
            }
        }
    }

    public static synchronized void save(String dbPath, boolean autoInit) throws IOException {
        Files.createDirectories(CONFIG_PATH.getParent());
        PROPERTIES.setProperty("db.path", dbPath.trim());
        PROPERTIES.setProperty("db.autoInit", String.valueOf(autoInit));
        try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
            PROPERTIES.store(out, "EventSphere External SQLite Database Configuration");
        }
    }

    public static String getDbPath() {
        if (overrideDbPath != null && !overrideDbPath.isBlank()) {
            return overrideDbPath;
        }
        return PROPERTIES.getProperty("db.path", "data/eventsphere.db").trim();
    }

    public static void setOverrideDbPath(String dbPath) {
        overrideDbPath = dbPath;
    }

    public static boolean isAutoInit() {
        return Boolean.parseBoolean(PROPERTIES.getProperty("db.autoInit", "true"));
    }

    public static String getJdbcUrl() {
        return "jdbc:sqlite:" + getDbPath();
    }
}
