package com.revature.dao.fake;

import com.revature.dao.ActivityLogDao;
import com.revature.exception.DataAccessException;
import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * In-memory ActivityLogDao for service tests. Call {@link #failWrites} to make writes throw
 * DataAccessException, as if MongoDB were down (US-41).
 */
public class FakeActivityLogDao implements ActivityLogDao {

    private final List<ActivityLogEntry> entries = new ArrayList<>();
    private int nextId = 1;
    private boolean failWrites;

    public void failWrites(boolean fail) {
        failWrites = fail;
    }

    /** Every entry saved so far, oldest first. */
    public List<ActivityLogEntry> all() {
        return entries;
    }

    @Override
    public ActivityLogEntry create(ActivityLogEntry entry) {
        if (failWrites) {
            throw new DataAccessException("Could not save employee activity log entry.");
        }
        entry.setId(String.valueOf(nextId++));
        entries.add(entry);
        return entry;
    }

    @Override
    public List<ActivityLogEntry> findByAccountIdNewestFirst(int accountId) {
        return newestFirst(e -> Objects.equals(e.getAccountId(), accountId));
    }

    @Override
    public List<ActivityLogEntry> findByFilter(ActivityLogFilter f) {
        if (f.getAccountId() == null && f.getCustomerId() == null && f.getEmployeeId() == null
                && f.getActionType() == null && f.getFrom() == null && f.getTo() == null) {
            throw new IllegalArgumentException("At least one activity log filter is required.");
        }
        return newestFirst(e -> (f.getAccountId() == null || f.getAccountId().equals(e.getAccountId()))
                && (f.getCustomerId() == null || f.getCustomerId().equals(e.getCustomerId()))
                && (f.getEmployeeId() == null || e.getEmployeeId() == f.getEmployeeId())
                && (f.getActionType() == null || f.getActionType().equals(e.getActionType()))
                && (f.getFrom() == null || !e.getTimestamp().isBefore(f.getFrom()))
                && (f.getTo() == null || !e.getTimestamp().isAfter(f.getTo())));
    }

    // Later-saved entries win ties when two entries share a timestamp.
    private List<ActivityLogEntry> newestFirst(Predicate<ActivityLogEntry> match) {
        return entries.stream()
                .filter(match)
                .sorted(Comparator.comparing(ActivityLogEntry::getTimestamp)
                        .thenComparing(entries::indexOf)
                        .reversed())
                .toList();
    }
}
