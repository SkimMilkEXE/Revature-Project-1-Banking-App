package com.revature.exception;

import java.math.BigDecimal;

/**
 * Thrown when a withdrawal or transfer would take an account's balance below zero.
 */
public class InsufficientFundsException extends BankingException {

    public InsufficientFundsException(String message) {
        super(message);
    }

    public InsufficientFundsException(int accountId, BigDecimal balance, BigDecimal requested) {
        super("Insufficient funds in account " + accountId + ": balance is $" + balance
                + " but $" + requested + " was requested.");
    }
}
