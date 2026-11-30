package com.revature.exception;

/**
 * Thrown when money is moved out of a FROZEN account. The default message tells the customer to
 * contact the bank (US-26).
 */
public class AccountFrozenException extends BankingException {

    public AccountFrozenException(int accountId) {
        super("Account " + accountId + " is frozen. Please contact the bank for help.");
    }

    public AccountFrozenException(String message) {
        super(message);
    }
}
