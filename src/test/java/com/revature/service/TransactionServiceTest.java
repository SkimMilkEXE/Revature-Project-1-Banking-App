package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.revature.dao.fake.FakeAccountDao;
import com.revature.dao.fake.FakeTransactionDao;
import com.revature.exception.AccountClosedException;
import com.revature.exception.AccountFrozenException;
import com.revature.exception.InsufficientFundsException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;
import com.revature.model.LoggedInUser;
import com.revature.model.Role;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

class TransactionServiceTest {

    private static final LoggedInUser ALICE = new LoggedInUser(1, Role.CUSTOMER);
    private static final LoggedInUser EMPLOYEE = new LoggedInUser(1, Role.EMPLOYEE);

    private FakeAccountDao accountDao;
    private FakeTransactionDao transactionDao;
    private TransactionService service;
    private Account checking;
    private Account savings;
    private Account bobs;

    @BeforeEach
    void setUp() {
        accountDao = new FakeAccountDao();
        transactionDao = new FakeTransactionDao(accountDao);
        service = new TransactionService(new AccountService(accountDao), transactionDao);
        checking = accountDao.add(1, AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        savings = accountDao.add(1, AccountType.SAVINGS, "0.00", AccountStatus.ACTIVE);
        bobs = accountDao.add(2, AccountType.CHECKING, "0.00", AccountStatus.ACTIVE);
    }

    private static BigDecimal usd(String amount) {
        return new BigDecimal(amount);
    }

    @Test
    void depositAndWithdrawUpdateBalanceAndRecordResultingBalance() {
        Transaction deposit = service.deposit(ALICE, checking.getAccountId(), usd("25.50"));
        Transaction withdrawal = service.withdraw(ALICE, checking.getAccountId(), usd("5.50"));

        assertEquals(usd("125.50"), deposit.getBalanceAfter());
        assertEquals(TransactionType.WITHDRAWAL, withdrawal.getTransactionType());
        assertEquals(usd("120.00"), withdrawal.getBalanceAfter());
    }

    @Test
    void overdraftIsRejectedAndNothingChanges() {
        assertThrows(InsufficientFundsException.class,
                () -> service.withdraw(ALICE, checking.getAccountId(), usd("100.01")));
        assertEquals(usd("100.00"), checking.getBalance());
        assertTrue(transactionDao.all().isEmpty());
    }

    @Test
    void zeroNegativeAndFractionalCentAmountsAreRejected() {
        int id = checking.getAccountId();
        assertThrows(ValidationException.class, () -> service.deposit(ALICE, id, usd("0")));
        assertThrows(ValidationException.class, () -> service.deposit(ALICE, id, usd("-5")));
        assertThrows(ValidationException.class, () -> service.deposit(ALICE, id, usd("1.005")));
        assertThrows(ValidationException.class, () -> service.deposit(ALICE, id, null));
    }

    @Test
    void transferBetweenOwnAccountsMovesMoneyBothWays() {
        Transaction out = service.transfer(ALICE, checking.getAccountId(), savings.getAccountId(), usd("40.00"));

        assertEquals(TransactionType.TRANSFER_OUT, out.getTransactionType());
        assertEquals(usd("60.00"), checking.getBalance());
        assertEquals(usd("40.00"), savings.getBalance());
        assertNull(out.getInitiatedByEmployeeId());
    }

    @Test
    void transferToAnotherCustomersAccountIsAllowed() {
        service.transfer(ALICE, checking.getAccountId(), bobs.getAccountId(), usd("10.00"));

        assertEquals(usd("10.00"), bobs.getBalance());
    }

    @Test
    void transferRejectsSameAccountOverdraftAndMissingDestination() {
        int id = checking.getAccountId();
        assertThrows(ValidationException.class, () -> service.transfer(ALICE, id, id, usd("1.00")));
        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(ALICE, id, savings.getAccountId(), usd("500.00")));
        assertThrows(com.revature.exception.NotFoundException.class, () -> service.transfer(ALICE, id, 99, usd("1.00")));
        assertEquals(usd("100.00"), checking.getBalance());
    }

    @Test
    void customerCannotMoveMoneyOutOfSomeoneElsesAccount() {
        bobs.setBalance(usd("50.00"));

        assertThrows(UnauthorizedException.class,
                () -> service.transfer(ALICE, bobs.getAccountId(), checking.getAccountId(), usd("10.00")));
        assertThrows(UnauthorizedException.class, () -> service.withdraw(ALICE, bobs.getAccountId(), usd("10.00")));
    }

    @Test
    void frozenAccountBlocksDepositsWithdrawalsTransfersAndHistory() {
        checking.setStatus(AccountStatus.FROZEN);
        int id = checking.getAccountId();

        assertThrows(AccountFrozenException.class, () -> service.deposit(ALICE, id, usd("1.00")));
        assertThrows(AccountFrozenException.class, () -> service.withdraw(ALICE, id, usd("1.00")));
        assertThrows(AccountFrozenException.class, () -> service.transfer(ALICE, id, savings.getAccountId(), usd("1.00")));
        assertThrows(AccountFrozenException.class, () -> service.getHistory(ALICE, id, null, null, null));
    }

    @Test
    void cannotTransferIntoFrozenOrClosedAccount() {
        bobs.setStatus(AccountStatus.FROZEN);
        savings.setStatus(AccountStatus.CLOSED);

        assertThrows(AccountFrozenException.class,
                () -> service.transfer(ALICE, checking.getAccountId(), bobs.getAccountId(), usd("1.00")));
        assertThrows(AccountClosedException.class,
                () -> service.transfer(ALICE, checking.getAccountId(), savings.getAccountId(), usd("1.00")));
        assertEquals(usd("100.00"), checking.getBalance());
    }

    @Test
    void employeesUseWireTransfersNotCustomerTransactions() {
        assertThrows(UnauthorizedException.class, () -> service.deposit(EMPLOYEE, checking.getAccountId(), usd("1.00")));
    }

    @Test
    void historyIsNewestFirstAndFiltersByTypeAndDate() {
        service.deposit(ALICE, checking.getAccountId(), usd("1.00"));
        service.withdraw(ALICE, checking.getAccountId(), usd("2.00"));
        LocalDate today = LocalDate.now();

        assertEquals(TransactionType.WITHDRAWAL,
                service.getHistory(ALICE, checking.getAccountId(), null, null, null).get(0).getTransactionType());
        assertEquals(1, service.getHistory(ALICE, checking.getAccountId(), TransactionType.DEPOSIT, null, null).size());
        assertEquals(2, service.getHistory(ALICE, checking.getAccountId(), null, today, today).size());
        assertEquals(0, service.getHistory(ALICE, checking.getAccountId(), null, today.plusDays(1), null).size());
        assertThrows(ValidationException.class,
                () -> service.getHistory(ALICE, checking.getAccountId(), null, today, today.minusDays(1)));
    }

    @Test
    void employeeCanViewAnyAccountsHistory() {
        service.deposit(ALICE, checking.getAccountId(), usd("1.00"));

        assertEquals(1, service.getHistory(EMPLOYEE, checking.getAccountId(), null, null, null).size());
    }
}
