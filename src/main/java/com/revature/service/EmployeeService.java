package com.revature.service;

import com.revature.model.Account;
import com.revature.model.LoggedInUser;
import com.revature.model.Transaction;

import java.math.BigDecimal;
import java.util.List;

/**
 * Employee operations that write to PostgreSQL first and MongoDB second (US-20, US-22 to US-25, US-35).
 * Employee only. If the MongoDB note or log write fails, the PostgreSQL change stands and the result
 * carries a warning instead of throwing (US-41).
 */
public class EmployeeService {

    private final AccountService accounts;
    private final TransactionService transactions;
    private final NoteService notes;
    private final ActivityLogService activityLog;

    public EmployeeService(AccountService accounts, TransactionService transactions,
                           NoteService notes, ActivityLogService activityLog) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.notes = notes;
        this.activityLog = activityLog;
    }

    /**
     * Moves money on a customer's behalf (US-22). The note is required and should say why the
     * transfer was made and at whose request (US-23); a blank note is rejected before any money moves.
     */
    public OperationResult<Transaction> wireTransfer(LoggedInUser user, int fromAccountId, int toAccountId,
                                                     BigDecimal amount, String note) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Freezes an account (US-24). The reason is saved as a note.
     */
    public OperationResult<Account> freezeAccount(LoggedInUser user, int accountId, String reason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Unfreezes an account after review (US-25). The outcome note is required.
     */
    public OperationResult<Account> unfreezeAccount(LoggedInUser user, int accountId, String outcomeNote) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Lists a customer's accounts and balances, and logs VIEW_CUSTOMER_ACCOUNTS (US-20, US-35).
     * Use TransactionService.getHistory with the employee user for each account's history.
     */
    public OperationResult<List<Account>> viewCustomerAccounts(LoggedInUser user, int customerId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
