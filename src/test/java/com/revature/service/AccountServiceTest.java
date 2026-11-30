package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.revature.dao.fake.FakeAccountDao;
import com.revature.exception.AccountClosedException;
import com.revature.exception.AccountFrozenException;
import com.revature.exception.NotFoundException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;
import com.revature.model.LoggedInUser;
import com.revature.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AccountServiceTest {

    private static final LoggedInUser ALICE = new LoggedInUser(1, Role.CUSTOMER);
    private static final LoggedInUser BOB = new LoggedInUser(2, Role.CUSTOMER);
    private static final LoggedInUser EMPLOYEE = new LoggedInUser(1, Role.EMPLOYEE);

    private FakeAccountDao accountDao;
    private AccountService service;

    @BeforeEach
    void setUp() {
        accountDao = new FakeAccountDao();
        service = new AccountService(accountDao);
    }

    @Test
    void customerOpensCheckingAndSavingsWithZeroBalance() {
        Account checking = service.openAccount(ALICE, AccountType.CHECKING);
        service.openAccount(ALICE, AccountType.SAVINGS);

        assertEquals(1, checking.getCustomerId());
        assertEquals(0, checking.getBalance().signum());
        assertEquals(AccountStatus.ACTIVE, checking.getStatus());
        assertEquals(2, service.getMyAccounts(ALICE).size());
    }

    @Test
    void employeesCannotOpenAccounts() {
        assertThrows(UnauthorizedException.class, () -> service.openAccount(EMPLOYEE, AccountType.CHECKING));
    }

    @Test
    void customerCannotViewSomeoneElsesAccount() {
        Account bobs = accountDao.add(2, AccountType.CHECKING, "50.00", AccountStatus.ACTIVE);

        assertThrows(UnauthorizedException.class, () -> service.getAccount(ALICE, bobs.getAccountId()));
    }

    @Test
    void missingAccountIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.getAccount(ALICE, 99));
    }

    @Test
    void frozenAccountIsLockedForCustomerButVisibleToEmployees() {
        Account frozen = accountDao.add(1, AccountType.CHECKING, "50.00", AccountStatus.FROZEN);

        AccountFrozenException e = assertThrows(AccountFrozenException.class,
                () -> service.getAccount(ALICE, frozen.getAccountId()));
        assertEquals("Account 1 is frozen. Please contact the bank for help.", e.getMessage());
        assertEquals(frozen, service.getAccount(EMPLOYEE, frozen.getAccountId()));
        // Still listed so the customer can see its status.
        assertEquals(1, service.getMyAccounts(ALICE).size());
    }

    @Test
    void closesOnlyAZeroBalanceAccount() {
        Account empty = accountDao.add(1, AccountType.SAVINGS, "0.00", AccountStatus.ACTIVE);
        Account funded = accountDao.add(1, AccountType.CHECKING, "10.00", AccountStatus.ACTIVE);

        assertEquals(AccountStatus.CLOSED, service.closeAccount(ALICE, empty.getAccountId()).getStatus());
        assertThrows(ValidationException.class, () -> service.closeAccount(ALICE, funded.getAccountId()));
    }

    @Test
    void cannotCloseFrozenClosedOrOtherCustomersAccounts() {
        Account frozen = accountDao.add(1, AccountType.SAVINGS, "0.00", AccountStatus.FROZEN);
        Account closed = accountDao.add(1, AccountType.SAVINGS, "0.00", AccountStatus.CLOSED);
        Account bobs = accountDao.add(2, AccountType.SAVINGS, "0.00", AccountStatus.ACTIVE);

        assertThrows(AccountFrozenException.class, () -> service.closeAccount(ALICE, frozen.getAccountId()));
        assertThrows(AccountClosedException.class, () -> service.closeAccount(ALICE, closed.getAccountId()));
        assertThrows(UnauthorizedException.class, () -> service.closeAccount(ALICE, bobs.getAccountId()));
        assertEquals(AccountStatus.ACTIVE, bobs.getStatus());
        assertEquals(1, service.getMyAccounts(BOB).size());
    }
}
