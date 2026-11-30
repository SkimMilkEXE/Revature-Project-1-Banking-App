package com.revature.exception;

/**
 * Thrown when input breaks a rule, such as a blank name, a badly formed email, a weak password,
 * an amount of zero or less, or a transfer to the same account.
 */
public class ValidationException extends BankingException {

    public ValidationException(String message) {
        super(message);
    }
}
