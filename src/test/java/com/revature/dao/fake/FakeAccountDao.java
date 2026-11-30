package com.revature.dao.fake;

import com.revature.dao.AccountDao;
import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory AccountDao for service tests. Use {@link #add} to seed accounts with a balance and status.
 */
public class FakeAccountDao implements AccountDao {

    private final Map<Integer, Account> accounts = new LinkedHashMap<>();
    private int nextId = 1;

    public Account add(int customerId, AccountType type, String balance, AccountStatus status) {
        Account account = new Account();
        account.setAccountId(nextId++);
        account.setCustomerId(customerId);
        account.setAccountType(type);
        account.setBalance(new BigDecimal(balance));
        account.setStatus(status);
        account.setOpenedAt(OffsetDateTime.now());
        accounts.put(account.getAccountId(), account);
        return account;
    }

    @Override
    public Account create(int customerId, AccountType accountType) {
        return add(customerId, accountType, "0.00", AccountStatus.ACTIVE);
    }

    @Override
    public Optional<Account> findById(int accountId) {
        return Optional.ofNullable(accounts.get(accountId));
    }

    @Override
    public List<Account> findByCustomerId(int customerId) {
        return accounts.values().stream().filter(a -> a.getCustomerId() == customerId).toList();
    }

    @Override
    public boolean updateStatus(int accountId, AccountStatus status) {
        Account account = accounts.get(accountId);
        if (account == null) {
            return false;
        }
        account.setStatus(status);
        return true;
    }
}
