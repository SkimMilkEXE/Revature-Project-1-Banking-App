package com.revature.service;

import com.revature.dao.ActivityLogDao;
import com.revature.exception.ValidationException;
import com.revature.model.ActivityAction;
import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;
import com.revature.model.LoggedInUser;

import java.time.OffsetDateTime;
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
        user.requireEmployee();
        return activityLogDao.findByAccountIdNewestFirst(accountId);
    }

    /**
     * Filters by employee, action type (an {@link com.revature.model.ActivityAction} name) or date range,
     * newest first (US-37). At least one filter field must be set.
     */
    public List<ActivityLogEntry> searchLogs(LoggedInUser user, ActivityLogFilter filter) {
        user.requireEmployee();
        if (filter == null || (filter.getAccountId() == null && filter.getCustomerId() == null
                && filter.getEmployeeId() == null && filter.getActionType() == null
                && filter.getFrom() == null && filter.getTo() == null)) {
            throw new ValidationException("Choose at least one filter.");
        }
        if (filter.getActionType() != null) {
            try {
                ActivityAction.valueOf(filter.getActionType());
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Unknown action type: " + filter.getActionType() + ".");
            }
        }
        requireDateOrder(filter.getFrom(), filter.getTo());
        return activityLogDao.findByFilter(filter);
    }

    /**
     * Builds an entry for {@link #record}. Callers may set the related account, customer and transaction ids.
     */
    static ActivityLogEntry entry(ActivityAction action, Integer accountId, String details) {
        ActivityLogEntry entry = new ActivityLogEntry();
        entry.setActionType(action.name());
        entry.setAccountId(accountId);
        entry.setDetails(details);
        return entry;
    }

    /**
     * Saves an entry as the given employee, stamped with the current time (US-35).
     */
    ActivityLogEntry record(LoggedInUser user, ActivityLogEntry entry) {
        user.requireEmployee();
        entry.setEmployeeId(user.userId());
        entry.setTimestamp(OffsetDateTime.now());
        return activityLogDao.create(entry);
    }

    static void requireDateOrder(OffsetDateTime from, OffsetDateTime to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("The start date must be on or before the end date.");
        }
    }
}
