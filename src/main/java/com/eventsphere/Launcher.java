package com.eventsphere;

import javafx.application.Application;

/**
 * Non-Application launcher entry point so the application runs reliably
 * from both IDEs and shaded/classpath executions without module-path issues.
 */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(Main.class, args);
    }
}
