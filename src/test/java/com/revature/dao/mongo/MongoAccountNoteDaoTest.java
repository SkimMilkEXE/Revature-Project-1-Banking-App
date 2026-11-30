package com.revature.dao.mongo;

import com.revature.exception.DataAccessException;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.FlagStatus;
import com.revature.model.NoteCategory;
import com.revature.model.NoteResolution;
import org.bson.Document;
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
class MongoAccountNoteDaoTest {
    private MongoTestDatabase testDatabase;
    private MongoAccountNoteDao dao;

    @BeforeEach
    void setUp() {
        testDatabase = MongoTestDatabase.open();
        dao = new MongoAccountNoteDao(testDatabase.getDatabase());
    }

    @AfterEach
    void tearDown() {
        if (testDatabase != null) {
            testDatabase.close();
        }
    }

    @Test
    void createsAndMapsSuspiciousNoteWithOptionalFieldsAndOpenDefault() {
        OffsetDateTime createdAt = OffsetDateTime.of(
                2026, 11, 20, 14, 5, 0, 123_000_000, ZoneOffset.ofHours(-5));
        AccountNote note = note(41, 7, NoteCategory.SUSPICIOUS_ACTIVITY,
                "Review this transfer", createdAt);
        note.setTransactionId(93);
        note.setTags(List.of("wire", "review"));

        AccountNote saved = dao.create(note);

        assertTrue(ObjectId.isValid(saved.getId()));
        assertEquals(41, saved.getAccountId());
        assertEquals(7, saved.getEmployeeId());
        assertEquals(NoteCategory.SUSPICIOUS_ACTIVITY, saved.getCategory());
        assertEquals("Review this transfer", saved.getNote());
        assertEquals(createdAt.toInstant(), saved.getCreatedAt().toInstant());
        assertEquals(93, saved.getTransactionId());
        assertEquals(List.of("wire", "review"), saved.getTags());
        assertEquals(FlagStatus.OPEN, saved.getFlagStatus());
        assertNull(saved.getResolution());
    }

    @Test
    void returnsNotesNewestFirstAndCombinesFiltersWithAnd() {
        OffsetDateTime firstTime = OffsetDateTime.of(2026, 11, 20, 9, 0, 0, 0, ZoneOffset.UTC);
        AccountNote first = dao.create(note(51, 8, NoteCategory.GENERAL, "First", firstTime));
        dao.create(note(51, 9, NoteCategory.WIRE_TRANSFER, "Second", firstTime.plusHours(1)));
        dao.create(note(52, 8, NoteCategory.GENERAL, "Other account", firstTime.plusHours(2)));

        List<AccountNote> history = dao.findByAccountIdNewestFirst(51);
        assertEquals(List.of("Second", "First"),
                history.stream().map(AccountNote::getNote).toList());

        AccountNoteFilter filter = new AccountNoteFilter();
        filter.setAccountId(51);
        filter.setCategory(NoteCategory.GENERAL);
        filter.setEmployeeId(8);
        filter.setFrom(firstTime);
        filter.setTo(firstTime.plusHours(1));

        List<AccountNote> filtered = dao.findByFilter(filter);
        assertEquals(1, filtered.size());
        assertEquals(first.getId(), filtered.get(0).getId());
    }

    @Test
    void resolvesOpenFlagOnceWithoutChangingNoteText() {
        AccountNote saved = dao.create(note(61, 10, NoteCategory.SUSPICIOUS_ACTIVITY,
                "Original immutable text", OffsetDateTime.now(ZoneOffset.UTC)));
        NoteResolution resolution = new NoteResolution();
        resolution.setResolvedAt(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(1));
        resolution.setResolvedByEmployeeId(11);
        resolution.setResolutionNote("Reviewed with the customer.");

        assertEquals(List.of(61), dao.findAccountsWithOpenSuspiciousFlags());
        assertTrue(dao.resolveSuspiciousFlag(saved.getId(), resolution));
        assertFalse(dao.resolveSuspiciousFlag(saved.getId(), resolution));

        AccountNote resolved = dao.findByAccountIdNewestFirst(61).get(0);
        assertEquals("Original immutable text", resolved.getNote());
        assertEquals(FlagStatus.RESOLVED, resolved.getFlagStatus());
        assertEquals(11, resolved.getResolution().getResolvedByEmployeeId());
        assertEquals("Reviewed with the customer.", resolved.getResolution().getResolutionNote());
        assertTrue(dao.findAccountsWithOpenSuspiciousFlags().isEmpty());
    }

    @Test
    void rejectsWriteFailureAsDataAccessException() {
        Document validator = new Document("$jsonSchema",
                new Document("bsonType", "object").append("required", List.of("fieldThatIsNotWritten")));
        testDatabase.getDatabase().runCommand(
                new Document("create", "account_notes").append("validator", validator));
        dao = new MongoAccountNoteDao(testDatabase.getDatabase());

        AccountNote note = note(71, 12, NoteCategory.GENERAL, "Rejected", OffsetDateTime.now(ZoneOffset.UTC));
        assertThrows(DataAccessException.class, () -> dao.create(note));
    }

    @Test
    void rejectsEmptyFiltersAndInvalidResolutionIds() {
        assertThrows(IllegalArgumentException.class, () -> dao.findByFilter(new AccountNoteFilter()));
        assertThrows(IllegalArgumentException.class,
                () -> dao.resolveSuspiciousFlag("not-an-object-id", new NoteResolution()));
    }

    private static AccountNote note(int accountId, int employeeId, NoteCategory category,
                                    String text, OffsetDateTime createdAt) {
        AccountNote note = new AccountNote();
        note.setAccountId(accountId);
        note.setEmployeeId(employeeId);
        note.setCategory(category);
        note.setNote(text);
        note.setCreatedAt(createdAt);
        return note;
    }
}
