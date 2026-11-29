package com.revature.dao;

import com.revature.model.Transaction;
import com.revature.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Moves money and records each movement. Each method updates the balance and the transaction
 * history together, so either both are saved or neither is.
 *
 * <p>These methods do not check account status, ownership or roles; the service layer does that
 * first. The database rejects an amount of zero or less and any balance that would go below zero.
 */
public interface TransactionDao {

    Transaction deposit(int accountId, BigDecimal amount, String description);

    Transaction withdraw(int accountId, BigDecimal amount, String description);

    /**
     * Moves money between two accounts as one operation.
     *
     * @param employeeId the employee doing a wire transfer, or null when the customer does it
     * @return the TRANSFER_OUT record for the sending account
     */
    Transaction transfer(int fromAccountId, int toAccountId, BigDecimal amount, Integer employeeId, String description);

    /**
     * Lists an account's transactions, newest first. Each filter is optional; pass null to skip it.
     *
     * @param from first day to include
     * @param to   last day to include
     */
    List<Transaction> findByAccountId(int accountId, TransactionType type, LocalDate from, LocalDate to);
}
