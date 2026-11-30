package com.revature.dao;

import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;

import java.util.List;

/**
 * Appends and searches employee activity records.
 */
public interface ActivityLogDao {

    /**
     * Appends an activity record and returns it with its generated document id.
     */
    ActivityLogEntry create(ActivityLogEntry entry);

    /**
     * Lists activity for an account, newest first.
     */
    List<ActivityLogEntry> findByAccountIdNewestFirst(int accountId);

    /**
     * Applies every populated filter field as an AND condition; results are newest first.
     * At least one filter field must be provided.
     */
    List<ActivityLogEntry> findByFilter(ActivityLogFilter filter);
}
