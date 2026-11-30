package com.revature.service;

import com.revature.dao.AccountDao;
import com.revature.exception.AccountClosedException;
import com.revature.exception.AccountFrozenException;
import com.revature.exception.NotFoundException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;
import com.revature.model.LoggedInUser;

import java.math.BigDecimal;
import java.util.List;

/**
 * Opens, lists, views and closes accounts (US-05 to US-09), and holds the account access rules the
 * other services reuse.
 *
 * <p>Frozen accounts are fully locked for customers: no viewing, money movement or closing (US-26).
 * They still appear in the customer's account list with status FROZEN. Employees can always view.
 */
public class AccountService {

    private final AccountDao accountDao;

    public AccountService(AccountDao accountDao) {
        this.accountDao = accountDao;
    }

    public Account openAccount(LoggedInUser user, AccountType type) {
        requireCustomer(user);
        if (type == null) {
            throw new ValidationException("Please choose checking or savings.");
        }
        return accountDao.create(user.userId(), type);
    }

    /**
     * Lists the customer's accounts, including frozen and closed ones, so they can see each status.
     */
    public List<Account> getMyAccounts(LoggedInUser user) {
        requireCustomer(user);
        return accountDao.findByCustomerId(user.userId());
    }

    /**
     * Shows one account and its balance (US-08). Customers can only see their own, non-frozen accounts.
     */
    public Account getAccount(LoggedInUser user, int accountId) {
        Account account = find(accountId);
        if (!user.isEmployee()) {
            requireOwner(user, account);
            if (account.getStatus() == AccountStatus.FROZEN) {
                throw new AccountFrozenException(accountId);
            }
        }
        return account;
    }

    /**
     * Closes an account that has a zero balance (US-09). A closed account cannot be reopened.
     */
    public Account closeAccount(LoggedInUser user, int accountId) {
        Account account = getOwnedUsableAccount(user, accountId);
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new ValidationException("Withdraw or transfer the remaining balance of $"
                    + account.getBalance() + " before closing this account.");
        }
        accountDao.updateStatus(accountId, AccountStatus.CLOSED);
        account.setStatus(AccountStatus.CLOSED);
        return account;
    }

    // Shared rules for TransactionService and EmployeeService.

    Account find(int accountId) {
        return accountDao.findById(accountId).orElseThrow(() -> new NotFoundException("Account", accountId));
    }

    /**
     * Loads an account the customer owns and that can take part in money movement.
     */
    Account getOwnedUsableAccount(LoggedInUser user, int accountId) {
        requireCustomer(user);
        Account account = find(accountId);
        requireOwner(user, account);
        requireUsable(account);
        return account;
    }

    /**
     * Loads any account that can take part in money movement, such as a transfer destination.
     */
    Account getUsableAccount(int accountId) {
        Account account = find(accountId);
        requireUsable(account);
        return account;
    }

    List<Account> findByCustomer(int customerId) {
        return accountDao.findByCustomerId(customerId);
    }

    boolean updateStatus(int accountId, AccountStatus status) {
        return accountDao.updateStatus(accountId, status);
    }

    static void requireUsable(Account account) {
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AccountClosedException(account.getAccountId());
        }
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException(account.getAccountId());
        }
    }

    private static void requireCustomer(LoggedInUser user) {
        if (user.isEmployee()) {
            throw new UnauthorizedException("Only customers can do that.");
        }
    }

    private static void requireOwner(LoggedInUser user, Account account) {
        if (account.getCustomerId() != user.userId()) {
            throw new UnauthorizedException("You can only use your own accounts.");
        }
    }
}
