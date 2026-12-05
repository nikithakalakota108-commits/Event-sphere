package com.eventsphere.util;

import com.eventsphere.model.User;

/**
 * Thread-safe holder for the currently authenticated user session.
 */
public final class SessionManager {

    private static User currentUser;

    private SessionManager() {
    }

    public static synchronized void setCurrentUser(User user) {
        currentUser = user;
    }

    public static synchronized User getCurrentUser() {
        return currentUser;
    }

    public static synchronized boolean isAuthenticated() {
        return currentUser != null;
    }

    public static synchronized boolean isAdmin() {
        return currentUser != null && "Administrator".equalsIgnoreCase(currentUser.getRole());
    }

    public static synchronized String getCurrentUsername() {
        return currentUser != null ? currentUser.getUsername() : "system";
    }

    public static synchronized Integer getCurrentUserId() {
        return currentUser != null ? currentUser.getUserId() : null;
    }

    public static synchronized void logout() {
        currentUser = null;
    }
}
