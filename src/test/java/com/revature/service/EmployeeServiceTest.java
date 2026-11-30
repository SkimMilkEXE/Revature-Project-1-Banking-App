package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.revature.dao.fake.FakeAccountDao;
import com.revature.dao.fake.FakeAccountNoteDao;
import com.revature.dao.fake.FakeActivityLogDao;
import com.revature.dao.fake.FakeTransactionDao;
import com.revature.exception.AccountFrozenException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Account;
import com.revature.model.AccountNote;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;
import com.revature.model.ActivityAction;
import com.revature.model.LoggedInUser;
import com.revature.model.NoteCategory;
import com.revature.model.Role;
import com.revature.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

class EmployeeServiceTest {

    private static final LoggedInUser ALICE = new LoggedInUser(1, Role.CUSTOMER);
    private static final LoggedInUser EMPLOYEE = new LoggedInUser(7, Role.EMPLOYEE);
    private static final String WIRE_NOTE = "Customer called from abroad and asked for rent to be paid.";

    private FakeTransactionDao transactionDao;
    private FakeAccountNoteDao noteDao;
    private FakeActivityLogDao logDao;
    private TransactionService transactions;
    private EmployeeService service;
    private Account alices;
    private Account bobs;

    @BeforeEach
    void setUp() {
        FakeAccountDao accountDao = new FakeAccountDao();
        transactionDao = new FakeTransactionDao(accountDao);
        noteDao = new FakeAccountNoteDao();
        logDao = new FakeActivityLogDao();
        AccountService accounts = new AccountService(accountDao);
        ActivityLogService activityLog = new ActivityLogService(logDao);
        transactions = new TransactionService(accounts, transactionDao);
        service = new EmployeeService(accounts, transactions, new NoteService(noteDao, accounts, activityLog),
                activityLog);
        alices = accountDao.add(1, AccountType.CHECKING, "100.00", AccountStatus.ACTIVE);
        bobs = accountDao.add(2, AccountType.CHECKING, "0.00", AccountStatus.ACTIVE);
    }

    private static BigDecimal usd(String amount) {
        return new BigDecimal(amount);
    }

    @Test
    void customersCannotWireFreezeOrUnfreeze() {
        int id = alices.getAccountId();
        assertThrows(UnauthorizedException.class,
                () -> service.wireTransfer(ALICE, id, bobs.getAccountId(), usd("1.00"), WIRE_NOTE));
        assertThrows(UnauthorizedException.class, () -> service.freezeAccount(ALICE, id, "Reason"));
        assertThrows(UnauthorizedException.class, () -> service.unfreezeAccount(ALICE, id, "Outcome"));
        assertThrows(UnauthorizedException.class, () -> service.viewCustomerAccounts(ALICE, 1));
    }

    @Test
    void wireTransferWithoutANoteIsRejectedAndMovesNoMoney() {
        assertThrows(ValidationException.class,
                () -> service.wireTransfer(EMPLOYEE, alices.getAccountId(), bobs.getAccountId(), usd("10.00"), " "));

        assertEquals(usd("100.00"), alices.getBalance());
        assertTrue(transactionDao.all().isEmpty());
    }

    @Test
    void wireTransferMovesMoneyAndSavesALinkedNoteAndLogEntry() {
        OperationResult<Transaction> result = service.wireTransfer(
                EMPLOYEE, alices.getAccountId(), bobs.getAccountId(), usd("25.00"), WIRE_NOTE);

        assertFalse(result.hasWarning());
        assertEquals(usd("25.00"), bobs.getBalance());
        assertEquals(7, result.value().getInitiatedByEmployeeId());

        AccountNote note = noteDao.all().get(0);
        assertEquals(NoteCategory.WIRE_TRANSFER, note.getCategory());
        assertEquals(result.value().getTransactionId(), note.getTransactionId());
        assertEquals(ActivityAction.WIRE_TRANSFER.name(), logDao.all().get(0).getActionType());
        assertEquals(bobs.getAccountId(), logDao.all().get(0).getRelatedAccountId());
    }

    @Test
    void mongoFailureAfterTransferKeepsTheTransferAndReturnsAWarning() {
        noteDao.failWrites(true);
        logDao.failWrites(true);

        OperationResult<Transaction> result = service.wireTransfer(
                EMPLOYEE, alices.getAccountId(), bobs.getAccountId(), usd("25.00"), WIRE_NOTE);

        assertEquals(usd("75.00"), alices.getBalance());
        assertEquals(usd("25.00"), bobs.getBalance());
        assertEquals(2, transactionDao.all().size());
        assertTrue(result.hasWarning());
        assertTrue(result.warning().contains("the note and the activity log entry could not be saved"));
    }

    @Test
    void freezeLocksTheCustomerOutAndUnfreezeNeedsAnOutcomeNote() {
        int id = alices.getAccountId();

        OperationResult<Account> frozen = service.freezeAccount(EMPLOYEE, id, "Card reported stolen.");
        assertEquals(AccountStatus.FROZEN, frozen.value().getStatus());
        assertEquals(ActivityAction.FREEZE_ACCOUNT.name(), logDao.all().get(0).getActionType());
        assertEquals("Card reported stolen.", noteDao.all().get(0).getNote());
        assertThrows(AccountFrozenException.class, () -> transactions.withdraw(ALICE, id, usd("1.00")));
        assertThrows(ValidationException.class, () -> service.freezeAccount(EMPLOYEE, id, "Again."));

        assertThrows(ValidationException.class, () -> service.unfreezeAccount(EMPLOYEE, id, ""));
        service.unfreezeAccount(EMPLOYEE, id, "Customer verified their identity.");
        assertEquals(AccountStatus.ACTIVE, alices.getStatus());
        assertEquals(ActivityAction.UNFREEZE_ACCOUNT.name(), logDao.all().get(1).getActionType());
        transactions.withdraw(ALICE, id, usd("1.00"));
    }

    @Test
    void frozenAccountCannotSendAWireTransfer() {
        service.freezeAccount(EMPLOYEE, alices.getAccountId(), "Suspected takeover.");

        assertThrows(AccountFrozenException.class, () -> service.wireTransfer(
                EMPLOYEE, alices.getAccountId(), bobs.getAccountId(), usd("1.00"), WIRE_NOTE));
    }

    @Test
    void viewingACustomersAccountsIsLogged() {
        OperationResult<List<Account>> result = service.viewCustomerAccounts(EMPLOYEE, 1);

        assertEquals(List.of(alices), result.value());
        assertEquals(ActivityAction.VIEW_CUSTOMER_ACCOUNTS.name(), logDao.all().get(0).getActionType());
        assertEquals(1, logDao.all().get(0).getCustomerId());
    }
}
