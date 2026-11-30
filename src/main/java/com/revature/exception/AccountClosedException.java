package com.revature.exception;

/**
 * Thrown when any operation is attempted on a CLOSED account.
 */
public class AccountClosedException extends BankingException {

    public AccountClosedException(int accountId) {
        super("Account " + accountId + " is closed and can no longer be used.");
    }

    public AccountClosedException(String message) {
        super(message);
    }
}
