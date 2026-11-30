package com.revature.dao.fake;

import com.revature.dao.TransactionDao;
import com.revature.exception.DataAccessException;
import com.revature.exception.InsufficientFundsException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * In-memory TransactionDao for service tests. Changes balances in the given FakeAccountDao and, like the
 * database, rejects amounts of zero or less and negative balances without changing anything.
 */
public class FakeTransactionDao implements TransactionDao {

    private final FakeAccountDao accounts;
    private final List<Transaction> transactions = new ArrayList<>();
    private int nextId = 1;

    public FakeTransactionDao(FakeAccountDao accounts) {
        this.accounts = accounts;
    }

    /** Every transaction recorded so far, oldest first. */
    public List<Transaction> all() {
        return transactions;
    }

    @Override
    public Transaction deposit(int accountId, BigDecimal amount, String description) {
        check(amount, account(accountId), amount);
        return record(accountId, TransactionType.DEPOSIT, amount, null, null, description);
    }

    @Override
    public Transaction withdraw(int accountId, BigDecimal amount, String description) {
        check(amount, account(accountId), amount.negate());
        return record(accountId, TransactionType.WITHDRAWAL, amount, null, null, description);
    }

    @Override
    public Transaction transfer(int fromAccountId, int toAccountId, BigDecimal amount,
                                Integer employeeId, String description) {
        check(amount, account(fromAccountId), amount.negate());
        account(toAccountId);
        Transaction out = record(fromAccountId, TransactionType.TRANSFER_OUT, amount, toAccountId, employeeId, description);
        record(toAccountId, TransactionType.TRANSFER_IN, amount, fromAccountId, employeeId, description);
        return out;
    }

    @Override
    public List<Transaction> findByAccountId(int accountId, TransactionType type, LocalDate from, LocalDate to) {
        return transactions.stream()
                .filter(t -> t.getAccountId() == accountId)
                .filter(t -> type == null || t.getTransactionType() == type)
                .filter(t -> from == null || !t.getCreatedAt().toLocalDate().isBefore(from))
                .filter(t -> to == null || !t.getCreatedAt().toLocalDate().isAfter(to))
                .sorted(Comparator.comparing(Transaction::getTransactionId).reversed())
                .toList();
    }

    private Account account(int accountId) {
        return accounts.findById(accountId)
                .orElseThrow(() -> new DataAccessException("Account " + accountId + " does not exist"));
    }

    private static void check(BigDecimal amount, Account account, BigDecimal change) {
        if (amount.signum() <= 0) {
            throw new ValidationException("Amount must be greater than zero.");
        }
        if (account.getBalance().add(change).signum() < 0) {
            throw new InsufficientFundsException("Insufficient funds: this would take the balance below zero.");
        }
    }

    private Transaction record(int accountId, TransactionType type, BigDecimal amount, Integer relatedAccountId,
                               Integer employeeId, String description) {
        Account account = account(accountId);
        boolean moneyIn = type == TransactionType.DEPOSIT || type == TransactionType.TRANSFER_IN;
        account.setBalance(account.getBalance().add(moneyIn ? amount : amount.negate()));

        Transaction t = new Transaction();
        t.setTransactionId(nextId++);
        t.setAccountId(accountId);
        t.setTransactionType(type);
        t.setAmount(amount);
        t.setBalanceAfter(account.getBalance());
        t.setRelatedAccountId(relatedAccountId);
        t.setInitiatedByEmployeeId(employeeId);
        t.setDescription(description);
        t.setCreatedAt(OffsetDateTime.now());
        transactions.add(t);
        return t;
    }
}
