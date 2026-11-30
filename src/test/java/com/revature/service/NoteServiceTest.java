package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.revature.dao.fake.FakeAccountDao;
import com.revature.dao.fake.FakeAccountNoteDao;
import com.revature.dao.fake.FakeActivityLogDao;
import com.revature.exception.NotFoundException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;
import com.revature.model.ActivityAction;
import com.revature.model.FlagStatus;
import com.revature.model.LoggedInUser;
import com.revature.model.NoteCategory;
import com.revature.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

class NoteServiceTest {

    private static final LoggedInUser CUSTOMER = new LoggedInUser(1, Role.CUSTOMER);
    private static final LoggedInUser EMPLOYEE = new LoggedInUser(1, Role.EMPLOYEE);
    private static final LoggedInUser OTHER_EMPLOYEE = new LoggedInUser(2, Role.EMPLOYEE);

    private FakeAccountNoteDao noteDao;
    private FakeActivityLogDao logDao;
    private NoteService service;
    private int accountId;

    @BeforeEach
    void setUp() {
        FakeAccountDao accountDao = new FakeAccountDao();
        noteDao = new FakeAccountNoteDao();
        logDao = new FakeActivityLogDao();
        service = new NoteService(noteDao, new AccountService(accountDao), new ActivityLogService(logDao));
        accountId = accountDao.add(1, AccountType.CHECKING, "100.00", AccountStatus.ACTIVE).getAccountId();
    }

    @Test
    void customersCannotReachNotes() {
        assertThrows(UnauthorizedException.class,
                () -> service.addNote(CUSTOMER, accountId, NoteCategory.GENERAL, "Hi", null, null));
        assertThrows(UnauthorizedException.class, () -> service.getNotes(CUSTOMER, accountId));
        assertThrows(UnauthorizedException.class, () -> service.getAccountsWithOpenFlags(CUSTOMER));
        assertTrue(noteDao.all().isEmpty());
    }

    @Test
    void addingANoteWritesACreateNoteLogEntry() {
        AccountNote note = service.addNote(EMPLOYEE, accountId, NoteCategory.CUSTOMER_CONTACT,
                "  Customer called about a card.  ", null, List.of("card", " ", "card"));

        assertEquals("Customer called about a card.", note.getNote());
        assertEquals(List.of("card"), note.getTags());
        assertEquals(1, logDao.all().size());
        assertEquals(ActivityAction.CREATE_NOTE.name(), logDao.all().get(0).getActionType());
        assertEquals(accountId, logDao.all().get(0).getAccountId());
    }

    @Test
    void emptyNoteMissingCategoryAndMissingAccountAreRejected() {
        assertThrows(ValidationException.class,
                () -> service.addNote(EMPLOYEE, accountId, NoteCategory.GENERAL, "   ", null, null));
        assertThrows(ValidationException.class,
                () -> service.addNote(EMPLOYEE, accountId, null, "Text", null, null));
        assertThrows(NotFoundException.class,
                () -> service.addNote(EMPLOYEE, 99, NoteCategory.GENERAL, "Text", null, null));
        assertTrue(noteDao.all().isEmpty());
        assertTrue(logDao.all().isEmpty());
    }

    @Test
    void resolvingAFlagKeepsTheOriginalText() {
        AccountNote flag = service.flagSuspicious(EMPLOYEE, accountId, "Odd withdrawals at 3am.", 7);
        assertEquals(FlagStatus.OPEN, flag.getFlagStatus());
        assertEquals(List.of(accountId), service.getAccountsWithOpenFlags(EMPLOYEE));

        service.resolveFlag(OTHER_EMPLOYEE, accountId, flag.getId(), "Customer confirmed the withdrawals.");

        AccountNote stored = service.getNotes(EMPLOYEE, accountId).get(0);
        assertEquals("Odd withdrawals at 3am.", stored.getNote());
        assertEquals(FlagStatus.RESOLVED, stored.getFlagStatus());
        assertEquals(2, stored.getResolution().getResolvedByEmployeeId());
        assertTrue(service.getAccountsWithOpenFlags(EMPLOYEE).isEmpty());
        assertEquals(ActivityAction.RESOLVE_FLAG.name(), logDao.all().get(1).getActionType());
    }

    @Test
    void cannotResolveTwiceOrWithoutAnExplanation() {
        AccountNote flag = service.flagSuspicious(EMPLOYEE, accountId, "Odd login.", null);

        assertThrows(ValidationException.class, () -> service.resolveFlag(EMPLOYEE, accountId, flag.getId(), " "));
        service.resolveFlag(EMPLOYEE, accountId, flag.getId(), "False alarm.");
        assertThrows(NotFoundException.class,
                () -> service.resolveFlag(EMPLOYEE, accountId, flag.getId(), "Again."));
    }

    @Test
    void notesAreNewestFirstAndFilterByCategoryAndAuthor() {
        service.addNote(EMPLOYEE, accountId, NoteCategory.GENERAL, "First", null, null);
        service.addNote(OTHER_EMPLOYEE, accountId, NoteCategory.CUSTOMER_CONTACT, "Second", null, null);

        assertEquals("Second", service.getNotes(EMPLOYEE, accountId).get(0).getNote());

        AccountNoteFilter byCategory = new AccountNoteFilter();
        byCategory.setCategory(NoteCategory.GENERAL);
        assertEquals("First", service.searchNotes(EMPLOYEE, byCategory).get(0).getNote());

        AccountNoteFilter byAuthor = new AccountNoteFilter();
        byAuthor.setEmployeeId(2);
        assertEquals(1, service.searchNotes(EMPLOYEE, byAuthor).size());

        assertThrows(ValidationException.class, () -> service.searchNotes(EMPLOYEE, new AccountNoteFilter()));
    }
}
