package com.revature.service;

import com.revature.dao.ActivityLogDao;
import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;
import com.revature.model.LoggedInUser;

import java.util.List;

/**
 * Employee activity logs (US-35 to US-37). Employee only. Entries are written automatically by the
 * other services, never directly from the UI.
 */
public class ActivityLogService {

    private final ActivityLogDao activityLogDao;

    public ActivityLogService(ActivityLogDao activityLogDao) {
        this.activityLogDao = activityLogDao;
    }

    /**
     * Lists an account's activity, newest first (US-36).
     */
    public List<ActivityLogEntry> getAccountLog(LoggedInUser user, int accountId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Filters by employee, action type (an {@link com.revature.model.ActivityAction} name) or date range,
     * newest first (US-37). At least one filter field must be set.
     */
    public List<ActivityLogEntry> searchLogs(LoggedInUser user, ActivityLogFilter filter) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
