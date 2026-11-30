package com.revature.dao.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.revature.exception.DataAccessException;
import com.revature.exception.DuplicateException;
import com.revature.exception.InsufficientFundsException;
import com.revature.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

import java.sql.SQLException;

class PostgresErrorsTest {

    /** Builds the error PostgreSQL sends: fields are a one-letter tag plus value, separated by NUL. */
    private static PSQLException pgError(String sqlState, String constraint) {
        return new PSQLException(new ServerErrorMessage(
                "SERROR\0C" + sqlState + "\0Mconstraint failed\0n" + constraint + "\0"));
    }

    @Test
    void duplicateUsernameSaysUsernameIsTaken() {
        RuntimeException e = PostgresErrors.translate(pgError("23505", "customers_username_key"), "ctx");

        assertInstanceOf(DuplicateException.class, e);
        assertEquals("That username is already taken.", e.getMessage());
    }

    @Test
    void duplicateEmailSaysEmailIsRegistered() {
        RuntimeException e = PostgresErrors.translate(pgError("23505", "customers_email_key"), "ctx");

        assertInstanceOf(DuplicateException.class, e);
        assertEquals("That email is already registered.", e.getMessage());
    }

    @Test
    void negativeBalanceBecomesInsufficientFunds() {
        assertInstanceOf(InsufficientFundsException.class,
                PostgresErrors.translate(pgError("23514", "accounts_balance_check"), "ctx"));
    }

    @Test
    void zeroOrNegativeAmountBecomesValidationError() {
        assertInstanceOf(ValidationException.class,
                PostgresErrors.translate(pgError("23514", "transactions_amount_check"), "ctx"));
    }

    @Test
    void otherErrorsStayDataAccessErrorsWithContext() {
        RuntimeException e = PostgresErrors.translate(new SQLException("connection refused", "08001"), "Could not load");

        assertInstanceOf(DataAccessException.class, e);
        assertEquals("Could not load", e.getMessage());
    }
}
