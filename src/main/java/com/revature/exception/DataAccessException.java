package com.revature.exception;

/**
 * Thrown by DAO implementations when a database operation fails, so callers never handle
 * JDBC or MongoDB exceptions directly.
 */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
