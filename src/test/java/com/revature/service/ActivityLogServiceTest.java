package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.revature.dao.fake.FakeActivityLogDao;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.ActivityAction;
import com.revature.model.ActivityLogFilter;
import com.revature.model.LoggedInUser;
import com.revature.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

class ActivityLogServiceTest {

    private static final LoggedInUser CUSTOMER = new LoggedInUser(1, Role.CUSTOMER);
    private static final LoggedInUser EMPLOYEE = new LoggedInUser(1, Role.EMPLOYEE);
    private static final LoggedInUser OTHER_EMPLOYEE = new LoggedInUser(2, Role.EMPLOYEE);

    private ActivityLogService service;

    @BeforeEach
    void setUp() {
        service = new ActivityLogService(new FakeActivityLogDao());
        service.record(EMPLOYEE, ActivityLogService.entry(ActivityAction.FREEZE_ACCOUNT, 5, "Froze account 5."));
        service.record(OTHER_EMPLOYEE, ActivityLogService.entry(ActivityAction.UNFREEZE_ACCOUNT, 5, "Unfroze account 5."));
        service.record(EMPLOYEE, ActivityLogService.entry(ActivityAction.CREATE_NOTE, 6, "Added a note."));
    }

    @Test
    void customersAreBlocked() {
        assertThrows(UnauthorizedException.class, () -> service.getAccountLog(CUSTOMER, 5));
        assertThrows(UnauthorizedException.class, () -> service.searchLogs(CUSTOMER, new ActivityLogFilter()));
    }

    @Test
    void accountLogIsNewestFirst() {
        var log = service.getAccountLog(EMPLOYEE, 5);

        assertEquals(2, log.size());
        assertEquals(ActivityAction.UNFREEZE_ACCOUNT.name(), log.get(0).getActionType());
        assertEquals(2, log.get(0).getEmployeeId());
    }

    @Test
    void filtersByEmployeeActionTypeAndDate() {
        ActivityLogFilter byEmployee = new ActivityLogFilter();
        byEmployee.setEmployeeId(1);
        assertEquals(2, service.searchLogs(EMPLOYEE, byEmployee).size());

        ActivityLogFilter byAction = new ActivityLogFilter();
        byAction.setActionType(ActivityAction.CREATE_NOTE.name());
        assertEquals(6, service.searchLogs(EMPLOYEE, byAction).get(0).getAccountId());

        ActivityLogFilter future = new ActivityLogFilter();
        future.setFrom(OffsetDateTime.now().plusDays(1));
        assertEquals(0, service.searchLogs(EMPLOYEE, future).size());
    }

    @Test
    void emptyUnknownAndBackwardsFiltersAreRejected() {
        assertThrows(ValidationException.class, () -> service.searchLogs(EMPLOYEE, new ActivityLogFilter()));

        ActivityLogFilter unknown = new ActivityLogFilter();
        unknown.setActionType("DELETE_EVERYTHING");
        assertThrows(ValidationException.class, () -> service.searchLogs(EMPLOYEE, unknown));

        ActivityLogFilter backwards = new ActivityLogFilter();
        backwards.setFrom(OffsetDateTime.now());
        backwards.setTo(OffsetDateTime.now().minusDays(1));
        assertThrows(ValidationException.class, () -> service.searchLogs(EMPLOYEE, backwards));
    }
}
