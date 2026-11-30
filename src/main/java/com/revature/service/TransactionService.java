package com.revature.service;

import com.revature.dao.TransactionDao;
import com.revature.exception.InsufficientFundsException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.LoggedInUser;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Customer deposits, withdrawals, transfers and history (US-10 to US-18, US-26).
 *
 * <p>The checks here give clear messages up front; the database constraints still back them up if two
 * requests race (PostgresErrors turns those into the same exceptions).
 */
public class TransactionService {

    private final AccountService accounts;
    private final TransactionDao transactionDao;

    public TransactionService(AccountService accounts, TransactionDao transactionDao) {
        this.accounts = accounts;
        this.transactionDao = transactionDao;
    }

    public Transaction deposit(LoggedInUser user, int accountId, BigDecimal amount) {
        validAmount(amount);
        accounts.getOwnedUsableAccount(user, accountId);
        return transactionDao.deposit(accountId, amount, "Deposit");
    }

    public Transaction withdraw(LoggedInUser user, int accountId, BigDecimal amount) {
        validAmount(amount);
        Account account = accounts.getOwnedUsableAccount(user, accountId);
        requireFunds(account, amount);
        return transactionDao.withdraw(accountId, amount, "Withdrawal");
    }

    /**
     * Transfers to one of the customer's own accounts or to another customer's account (US-13, US-14).
     * Both sides are saved as one database transaction (US-15).
     *
     * @return the TRANSFER_OUT record for the sending account
     */
    public Transaction transfer(LoggedInUser user, int fromAccountId, int toAccountId, BigDecimal amount) {
        validAmount(amount);
        Account from = accounts.getOwnedUsableAccount(user, fromAccountId);
        return moveMoney(from, toAccountId, amount, null, "Transfer to account " + toAccountId);
    }

    /**
     * Lists an account's transactions, newest first (US-16 to US-18). Each filter may be null.
     */
    public List<Transaction> getHistory(LoggedInUser user, int accountId, TransactionType type,
                                        LocalDate from, LocalDate to) {
        accounts.getAccount(user, accountId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("The start date must be on or before the end date.");
        }
        return transactionDao.findByAccountId(accountId, type, from, to);
    }

    /**
     * Moves money between two usable accounts. Shared with EmployeeService for wire transfers, which
     * check the employee role instead of ownership.
     */
    Transaction moveMoney(Account from, int toAccountId, BigDecimal amount, Integer employeeId, String description) {
        validAmount(amount);
        AccountService.requireUsable(from);
        if (from.getAccountId() == toAccountId) {
            throw new ValidationException("Choose two different accounts.");
        }
        accounts.getUsableAccount(toAccountId);
        requireFunds(from, amount);
        return transactionDao.transfer(from.getAccountId(), toAccountId, amount, employeeId, description);
    }

    static void validAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("Amount must be greater than zero.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Amount can have at most two decimal places.");
        }
    }

    private static void requireFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(account.getAccountId(), account.getBalance(), amount);
        }
    }
}
