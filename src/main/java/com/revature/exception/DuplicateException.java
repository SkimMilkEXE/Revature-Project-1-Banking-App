package com.revature.exception;

/**
 * Thrown when saving a record would break a uniqueness rule, such as a username or email that is
 * already taken.
 */
public class DuplicateException extends BankingException {

    public DuplicateException(String message) {
        super(message);
    }

    public DuplicateException(String message, Throwable cause) {
        super(message, cause);
    }
}
