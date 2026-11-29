package com.revature.dao;

import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;

import java.util.List;
import java.util.Optional;

/**
 * Stores and loads bank accounts. Balances change only through {@link TransactionDao}.
 */
public interface AccountDao {

    /**
     * Opens a new ACTIVE account with a zero balance.
     */
    Account create(int customerId, AccountType accountType);

    Optional<Account> findById(int accountId);

    List<Account> findByCustomerId(int customerId);

    /**
     * @return false if no account has that id
     */
    boolean updateStatus(int accountId, AccountStatus status);
}
