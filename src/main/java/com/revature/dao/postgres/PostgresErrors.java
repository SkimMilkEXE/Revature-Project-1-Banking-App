package com.revature.dao.postgres;

import com.revature.exception.DataAccessException;
import com.revature.exception.DuplicateException;
import com.revature.exception.InsufficientFundsException;
import com.revature.exception.ValidationException;
import org.postgresql.util.PSQLException;

import java.sql.SQLException;

/**
 * Turns PostgreSQL constraint errors into exceptions the user can understand. Constraint names are
 * the ones PostgreSQL generates for sql/schema.sql.
 */
final class PostgresErrors {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String CHECK_VIOLATION = "23514";

    private PostgresErrors() {
    }

    static RuntimeException translate(SQLException e, String context) {
        String constraint = constraintName(e);
        if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
            if ("customers_username_key".equals(constraint)) {
                return new DuplicateException("That username is already taken.", e);
            }
            if ("customers_email_key".equals(constraint)) {
                return new DuplicateException("That email is already registered.", e);
            }
            return new DuplicateException("That record already exists.", e);
        }
        if (CHECK_VIOLATION.equals(e.getSQLState())) {
            if ("accounts_balance_check".equals(constraint) || "transactions_balance_after_check".equals(constraint)) {
                return new InsufficientFundsException("Insufficient funds: this would take the balance below zero.");
            }
            if ("transactions_amount_check".equals(constraint)) {
                return new ValidationException("Amount must be greater than zero.");
            }
        }
        return new DataAccessException(context, e);
    }

    private static String constraintName(SQLException e) {
        if (e instanceof PSQLException psql && psql.getServerErrorMessage() != null) {
            return psql.getServerErrorMessage().getConstraint();
        }
        return null;
    }
}
