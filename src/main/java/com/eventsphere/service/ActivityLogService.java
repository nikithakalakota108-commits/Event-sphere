package com.eventsphere.service;

import com.eventsphere.dao.ActivityLogDao;
import com.eventsphere.model.ActivityLog;
import com.eventsphere.util.SessionManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Business service for recording and querying audit activity logs.
 */
public class ActivityLogService {

    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    public void log(String action, String module, String details) {
        try {
            activityLogDao.log(
                    SessionManager.getCurrentUserId(),
                    SessionManager.getCurrentUsername(),
                    action,
                    module,
                    details
            );
        } catch (SQLException e) {
            System.err.println("Failed to write activity log: " + e.getMessage());
        }
    }

    public void log(Connection conn, String action, String module, String details) throws SQLException {
        activityLogDao.log(
                conn,
                SessionManager.getCurrentUserId(),
                SessionManager.getCurrentUsername(),
                action,
                module,
                details
        );
    }

    public List<ActivityLog> getRecentLogs(int limit) throws SQLException {
        return activityLogDao.findRecent(limit);
    }

    public List<ActivityLog> searchLogs(String keyword, String module) throws SQLException {
        return activityLogDao.search(keyword, module);
    }
}
