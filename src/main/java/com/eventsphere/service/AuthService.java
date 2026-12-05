package com.eventsphere.service;

import com.eventsphere.dao.UserDao;
import com.eventsphere.model.User;
import com.eventsphere.util.PasswordUtil;
import com.eventsphere.util.SessionManager;
import com.eventsphere.validation.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service handling authentication, role-based access checks, and user administration.
 */
public class AuthService {

    private final UserDao userDao = new UserDao();
    private final ActivityLogService logService = new ActivityLogService();

    public User login(String identifier, String rawPassword) throws SQLException {
        ValidationUtil.requireNonBlank(identifier, "Username or Email");
        ValidationUtil.requireNonBlank(rawPassword, "Password");

        Optional<User> opt = userDao.findByUsernameOrEmail(identifier.trim());
        if (opt.isEmpty()) {
            throw new IllegalArgumentException("Invalid username/email or password.");
        }

        User user = opt.get();
        if (!user.isActive()) {
            throw new IllegalStateException("This account is currently disabled. Contact an administrator.");
        }
        if (!PasswordUtil.verifyPassword(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid username/email or password.");
        }

        SessionManager.setCurrentUser(user);
        logService.log("LOGIN", "Authentication", "User signed in as " + user.getRole());
        return user;
    }

    public void logout() {
        if (SessionManager.isAuthenticated()) {
            logService.log("LOGOUT", "Authentication", "User signed out");
            SessionManager.logout();
        }
    }

    public User registerUser(String fullName, String username, String email, String rawPassword, String role) throws SQLException {
        if (!SessionManager.isAdmin()) {
            throw new SecurityException("Only administrators can create new user accounts.");
        }
        ValidationUtil.requireNonBlank(fullName, "Full Name");
        ValidationUtil.requireNonBlank(username, "Username");
        ValidationUtil.validateEmail(email);
        ValidationUtil.requireNonBlank(rawPassword, "Password");
        if (rawPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }
        if (userDao.findByUsernameOrEmail(username.trim()).isPresent()
                || userDao.findByUsernameOrEmail(email.trim()).isPresent()) {
            throw new IllegalArgumentException("A user with this username or email already exists.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setUsername(username.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setPasswordHash(PasswordUtil.hashPassword(rawPassword));
        user.setRole("Administrator".equalsIgnoreCase(role) ? "Administrator" : "Event Organizer");
        user.setActive(true);

        User created = userDao.create(user);
        logService.log("CREATE_USER", "Authentication", "Created user " + created.getUsername() + " (" + created.getRole() + ")");
        return created;
    }

    public List<User> getAllUsers() throws SQLException {
        return userDao.findAll();
    }

    public void updateUserRoleAndStatus(int userId, String role, boolean active) throws SQLException {
        if (!SessionManager.isAdmin()) {
            throw new SecurityException("Only administrators can modify user permissions.");
        }
        userDao.updateRoleAndStatus(userId, role, active);
        logService.log("UPDATE_USER", "Authentication", "Updated user #" + userId + " role=" + role + ", active=" + active);
    }

    public void deleteUser(int userId) throws SQLException {
        if (!SessionManager.isAdmin()) {
            throw new SecurityException("Only administrators can delete user accounts.");
        }
        if (SessionManager.getCurrentUserId() != null && SessionManager.getCurrentUserId() == userId) {
            throw new IllegalArgumentException("You cannot delete your own active session account.");
        }
        userDao.delete(userId);
        logService.log("DELETE_USER", "Authentication", "Deleted user #" + userId);
    }
}
