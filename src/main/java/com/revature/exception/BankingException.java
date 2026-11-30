package com.revature.exception;

/**
 * Base class for business-rule failures the user can fix or should be told about, such as a
 * missing account or an overdraft. Its message is safe to show in the console as is.
 *
 * <p>Database failures use {@link DataAccessException} instead, because they are system errors
 * rather than something the user did wrong.
 */
public class BankingException extends RuntimeException {

    public BankingException(String message) {
        super(message);
    }

    public BankingException(String message, Throwable cause) {
        super(message, cause);
    }
}
