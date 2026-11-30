package com.revature.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class BankingExceptionTest {

    @Test
    void businessRuleExceptionsShareTheBankingBaseClass() {
        // The console catches BankingException once and prints its message, so every rule failure must extend it.
        assertInstanceOf(BankingException.class, new NotFoundException("x"));
        assertInstanceOf(BankingException.class, new DuplicateException("x"));
        assertInstanceOf(BankingException.class, new ValidationException("x"));
        assertInstanceOf(BankingException.class, new InsufficientFundsException("x"));
        assertInstanceOf(BankingException.class, new AccountFrozenException(1));
        assertInstanceOf(BankingException.class, new AccountClosedException(1));
        assertInstanceOf(BankingException.class, new UnauthorizedException("x"));
    }

    @Test
    void notFoundBuildsMessageFromTypeAndId() {
        assertEquals("Account 42 was not found.", new NotFoundException("Account", 42).getMessage());
    }

    @Test
    void insufficientFundsShowsBalanceAndRequestedAmount() {
        InsufficientFundsException e =
                new InsufficientFundsException(3, new BigDecimal("10.00"), new BigDecimal("25.50"));

        assertEquals("Insufficient funds in account 3: balance is $10.00 but $25.50 was requested.", e.getMessage());
    }

    @Test
    void frozenAccountMessageTellsCustomerToContactTheBank() {
        assertEquals("Account 7 is frozen. Please contact the bank for help.",
                new AccountFrozenException(7).getMessage());
    }

    @Test
    void closedAccountMessageNamesTheAccount() {
        assertEquals("Account 7 is closed and can no longer be used.", new AccountClosedException(7).getMessage());
    }
}
