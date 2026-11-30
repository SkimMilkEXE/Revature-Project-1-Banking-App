package com.revature.exception;

/**
 * Thrown when the logged-in user is not allowed to do something: a customer calling an
 * employee-only operation, or acting on an account they do not own (US-21, US-43).
 *
 * <p>Keep messages general. Do not reveal whether another customer's account exists.
 */
public class UnauthorizedException extends BankingException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
