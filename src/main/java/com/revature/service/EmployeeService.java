package com.revature.service;

import com.revature.exception.AccountClosedException;
import com.revature.exception.NotFoundException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.ActivityAction;
import com.revature.model.ActivityLogEntry;
import com.revature.model.LoggedInUser;
import com.revature.model.NoteCategory;
import com.revature.model.Transaction;

import java.math.BigDecimal;
import java.util.ArrayList;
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
        user.requireEmployee();
        requireNote(note, "A wire transfer needs a note saying why it was made and at whose request.");
        Account from = accounts.find(fromAccountId);
        Transaction transaction = transactions.moveMoney(from, toAccountId, amount, user.userId(),
                "Wire transfer to account " + toAccountId);

        ActivityLogEntry entry = ActivityLogService.entry(ActivityAction.WIRE_TRANSFER, fromAccountId,
                "Wire transfer of $" + amount + " to account " + toAccountId + ".");
        entry.setRelatedAccountId(toAccountId);
        entry.setCustomerId(from.getCustomerId());
        entry.setTransactionId(transaction.getTransactionId());
        return saveRecords(user, transaction, "The wire transfer was completed",
                fromAccountId, NoteCategory.WIRE_TRANSFER, note, transaction.getTransactionId(), entry);
    }

    /**
     * Freezes an account (US-24). The reason is saved as a note.
     */
    public OperationResult<Account> freezeAccount(LoggedInUser user, int accountId, String reason) {
        user.requireEmployee();
        requireNote(reason, "Please give a reason for freezing the account.");
        Account account = accounts.find(accountId);
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AccountClosedException(accountId);
        }
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new ValidationException("Account " + accountId + " is already frozen.");
        }
        changeStatus(account, AccountStatus.FROZEN);

        ActivityLogEntry entry = ActivityLogService.entry(ActivityAction.FREEZE_ACCOUNT, accountId,
                "Froze account " + accountId + ".");
        entry.setCustomerId(account.getCustomerId());
        return saveRecords(user, account, "Account " + accountId + " was frozen",
                accountId, NoteCategory.GENERAL, reason, null, entry);
    }

    /**
     * Unfreezes an account after review (US-25). The outcome note is required.
     */
    public OperationResult<Account> unfreezeAccount(LoggedInUser user, int accountId, String outcomeNote) {
        user.requireEmployee();
        requireNote(outcomeNote, "Please add a note explaining the outcome of the review.");
        Account account = accounts.find(accountId);
        if (account.getStatus() != AccountStatus.FROZEN) {
            throw new ValidationException("Account " + accountId + " is not frozen.");
        }
        changeStatus(account, AccountStatus.ACTIVE);

        ActivityLogEntry entry = ActivityLogService.entry(ActivityAction.UNFREEZE_ACCOUNT, accountId,
                "Unfroze account " + accountId + ".");
        entry.setCustomerId(account.getCustomerId());
        return saveRecords(user, account, "Account " + accountId + " was unfrozen",
                accountId, NoteCategory.GENERAL, outcomeNote, null, entry);
    }

    /**
     * Lists a customer's accounts and balances, and logs VIEW_CUSTOMER_ACCOUNTS (US-20, US-35).
     * Use TransactionService.getHistory with the employee user for each account's history.
     */
    public OperationResult<List<Account>> viewCustomerAccounts(LoggedInUser user, int customerId) {
        user.requireEmployee();
        List<Account> customerAccounts = accounts.findByCustomer(customerId);

        ActivityLogEntry entry = ActivityLogService.entry(ActivityAction.VIEW_CUSTOMER_ACCOUNTS, null,
                "Viewed the accounts of customer " + customerId + ".");
        entry.setCustomerId(customerId);
        return saveRecords(user, customerAccounts, "The accounts were loaded", 0, null, null, null, entry);
    }

    private void changeStatus(Account account, AccountStatus status) {
        if (!accounts.updateStatus(account.getAccountId(), status)) {
            throw new NotFoundException("Account", account.getAccountId());
        }
        account.setStatus(status);
    }

    /**
     * Writes the MongoDB note (when noteText is not null) and log entry after the PostgreSQL change.
     * Failures become a warning: throwing here would make the employee think the banking change failed
     * and retry it, so any exception is caught, not only DataAccessException (US-41).
     */
    private <T> OperationResult<T> saveRecords(LoggedInUser user, T value, String done, int accountId,
                                               NoteCategory category, String noteText, Integer transactionId,
                                               ActivityLogEntry entry) {
        List<String> failed = new ArrayList<>();
        if (noteText != null) {
            try {
                notes.createNote(user, accountId, category, noteText, transactionId, null);
            } catch (RuntimeException e) {
                failed.add("the note");
            }
        }
        try {
            activityLog.record(user, entry);
        } catch (RuntimeException e) {
            failed.add("the activity log entry");
        }
        if (failed.isEmpty()) {
            return OperationResult.ok(value);
        }
        String retry = failed.contains("the note") ? " Please add the note again." : "";
        return new OperationResult<>(value, done + ", but " + String.join(" and ", failed)
                + " could not be saved." + retry);
    }

    private static void requireNote(String note, String message) {
        if (note == null || note.isBlank()) {
            throw new ValidationException(message);
        }
    }
}
