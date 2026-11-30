package com.revature.service;

/**
 * Result of an employee operation that writes to PostgreSQL and then MongoDB (US-41).
 *
 * <p>The PostgreSQL change (money movement or status change) is the system of record and is never
 * undone. If the follow-up note or activity log write fails, {@code warning} explains what was not
 * saved so the UI can tell the employee and let them re-enter the note.
 *
 * @param value   the completed PostgreSQL result
 * @param warning null when everything was saved; otherwise a message safe to show the employee
 */
public record OperationResult<T>(T value, String warning) {

    public static <T> OperationResult<T> ok(T value) {
        return new OperationResult<>(value, null);
    }

    public boolean hasWarning() {
        return warning != null;
    }
}
