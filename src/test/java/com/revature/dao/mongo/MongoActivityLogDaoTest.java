package com.revature.dao.mongo;

import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "mongo.integration", matches = "true")
class MongoActivityLogDaoTest {
    private MongoTestDatabase testDatabase;
    private MongoActivityLogDao dao;

    @BeforeEach
    void setUp() {
        testDatabase = MongoTestDatabase.open();
        dao = new MongoActivityLogDao(testDatabase.getDatabase());
    }

    @AfterEach
    void tearDown() {
        if (testDatabase != null) {
            testDatabase.close();
        }
    }

    @Test
    void createsAndMapsActivityWithOptionalPostgresReferences() {
        OffsetDateTime timestamp = OffsetDateTime.of(
                2026, 11, 20, 14, 0, 0, 456_000_000, ZoneOffset.ofHours(-5));
        ActivityLogEntry entry = entry(81, 13, "WIRE_TRANSFER",
                timestamp, "Processed transfer.");
        entry.setRelatedAccountId(82);
        entry.setCustomerId(23);
        entry.setTransactionId(94);

        ActivityLogEntry saved = dao.create(entry);

        assertTrue(ObjectId.isValid(saved.getId()));
        assertEquals(81, saved.getAccountId());
        assertEquals(82, saved.getRelatedAccountId());
        assertEquals(23, saved.getCustomerId());
        assertEquals(94, saved.getTransactionId());
        assertEquals(13, saved.getEmployeeId());
        assertEquals("WIRE_TRANSFER", saved.getActionType());
        assertEquals(timestamp.toInstant(), saved.getTimestamp().toInstant());
        assertEquals("Processed transfer.", saved.getDetails());
    }

    @Test
    void returnsAccountHistoryNewestFirstAndCombinesActivityFilters() {
        OffsetDateTime firstTime = OffsetDateTime.of(2026, 11, 20, 9, 0, 0, 0, ZoneOffset.UTC);
        ActivityLogEntry first = dao.create(entry(91, 14, "WIRE_TRANSFER",
                firstTime, "Transfer."));
        dao.create(entry(91, 15, "FREEZE_ACCOUNT", firstTime.plusHours(1), "Freeze."));
        ActivityLogEntry otherCustomer = entry(null, 14, "VIEW_CUSTOMER_ACCOUNTS",
                firstTime.plusHours(2), "Viewed accounts.");
        otherCustomer.setCustomerId(32);
        dao.create(otherCustomer);

        List<ActivityLogEntry> history = dao.findByAccountIdNewestFirst(91);
        assertEquals(List.of("FREEZE_ACCOUNT", "WIRE_TRANSFER"),
                history.stream().map(ActivityLogEntry::getActionType).toList());

        ActivityLogFilter filter = new ActivityLogFilter();
        filter.setAccountId(91);
        filter.setEmployeeId(14);
        filter.setActionType("WIRE_TRANSFER");
        filter.setFrom(firstTime);
        filter.setTo(firstTime.plusHours(1));

        List<ActivityLogEntry> filtered = dao.findByFilter(filter);
        assertEquals(1, filtered.size());
        assertEquals(first.getId(), filtered.get(0).getId());

        ActivityLogFilter customerFilter = new ActivityLogFilter();
        customerFilter.setCustomerId(32);
        assertEquals(1, dao.findByFilter(customerFilter).size());
    }

    @Test
    void rejectsEmptyFiltersAndEntriesWithoutAccountOrCustomerReference() {
        assertThrows(IllegalArgumentException.class, () -> dao.findByFilter(new ActivityLogFilter()));
        ActivityLogEntry entry = entry(null, 14, "VIEW_CUSTOMER_ACCOUNTS",
                OffsetDateTime.now(ZoneOffset.UTC), "Viewed accounts.");
        assertThrows(IllegalArgumentException.class, () -> dao.create(entry));
    }

    private static ActivityLogEntry entry(Integer accountId, int employeeId, String actionType,
                                          OffsetDateTime timestamp, String details) {
        ActivityLogEntry entry = new ActivityLogEntry();
        entry.setAccountId(accountId);
        entry.setEmployeeId(employeeId);
        entry.setActionType(actionType);
        entry.setTimestamp(timestamp);
        entry.setDetails(details);
        return entry;
    }
}
