package com.revature.dao.mongo;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.revature.dao.AccountNoteDao;
import com.revature.exception.DataAccessException;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.FlagStatus;
import com.revature.model.NoteCategory;
import com.revature.model.NoteResolution;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * MongoDB implementation of {@link AccountNoteDao}. Mongo document ids are ObjectIds, while
 * PostgreSQL ids are stored as numeric references.
 */
public class MongoAccountNoteDao implements AccountNoteDao {
    private final MongoCollection<Document> collection;

    /**
     * Uses the shared Mongo database without taking ownership of its client.
     */
    public MongoAccountNoteDao(MongoDatabase database) {
        if (database == null) {
            throw new IllegalArgumentException("MongoDB database is required.");
        }
        collection = database.getCollection("account_notes");
    }

    /**
     * Creates a note. Suspicious-activity notes default to OPEN; other categories cannot be flagged.
     */
    @Override
    public AccountNote create(AccountNote note) {
        validateNewNote(note);

        FlagStatus status = note.getCategory() == NoteCategory.SUSPICIOUS_ACTIVITY
                ? (note.getFlagStatus() == null ? FlagStatus.OPEN : note.getFlagStatus())
                : null;
        ObjectId id = new ObjectId();
        Document document = new Document("_id", id)
                .append("accountId", note.getAccountId())
                .append("employeeId", note.getEmployeeId())
                .append("category", note.getCategory().name())
                .append("note", note.getNote())
                .append("createdAt", toDate(note.getCreatedAt()));
        if (note.getTransactionId() != null) {
            document.append("transactionId", note.getTransactionId());
        }
        if (note.getTags() != null) {
            document.append("tags", note.getTags());
        }
        if (status != null) {
            document.append("flagStatus", status.name());
        }

        try {
            collection.insertOne(document);
            return fromDocument(document);
        } catch (MongoException e) {
            throw new DataAccessException("Could not save account note.", e);
        }
    }

    /**
     * Lists an account's notes newest first.
     */
    @Override
    public List<AccountNote> findByAccountIdNewestFirst(int accountId) {
        requirePositive(accountId, "accountId");
        try {
            List<AccountNote> notes = new ArrayList<>();
            collection.find(Filters.eq("accountId", accountId))
                    .sort(Sorts.descending("createdAt"))
                    .forEach(document -> notes.add(fromDocument(document)));
            return notes;
        } catch (MongoException e) {
            throw new DataAccessException("Could not load notes for account " + accountId + ".", e);
        }
    }

    /**
     * Applies every populated filter as an AND condition and sorts matches newest first.
     *
     * @throws IllegalArgumentException if no filter field is provided
     */
    @Override
    public List<AccountNote> findByFilter(AccountNoteFilter filter) {
        List<Bson> filters = buildFilters(filter);
        try {
            List<AccountNote> notes = new ArrayList<>();
            collection.find(Filters.and(filters))
                    .sort(Sorts.descending("createdAt"))
                    .forEach(document -> notes.add(fromDocument(document)));
            return notes;
        } catch (MongoException e) {
            throw new DataAccessException("Could not search account notes.", e);
        }
    }

    /**
     * Returns sorted, distinct account ids with an open suspicious-activity flag.
     */
    @Override
    public List<Integer> findAccountsWithOpenSuspiciousFlags() {
        try {
            List<Integer> accountIds = new ArrayList<>();
            collection.distinct("accountId",
                            Filters.and(
                                    Filters.eq("category", NoteCategory.SUSPICIOUS_ACTIVITY.name()),
                                    Filters.eq("flagStatus", FlagStatus.OPEN.name())),
                            Integer.class)
                    .forEach(accountIds::add);
            Collections.sort(accountIds);
            return accountIds;
        } catch (MongoException e) {
            throw new DataAccessException("Could not load accounts with open suspicious flags.", e);
        }
    }

    /**
     * Atomically resolves an open suspicious flag without changing the note text.
     *
     * @return false if the note is missing or is no longer open
     */
    @Override
    public boolean resolveSuspiciousFlag(String noteId, NoteResolution resolution) {
        if (noteId == null || !ObjectId.isValid(noteId)) {
            throw new IllegalArgumentException("A valid account note id is required.");
        }
        validateResolution(resolution);

        Document resolutionDocument = new Document("resolvedAt", toDate(resolution.getResolvedAt()))
                .append("resolvedByEmployeeId", resolution.getResolvedByEmployeeId())
                .append("resolutionNote", resolution.getResolutionNote());
        Bson filter = Filters.and(
                Filters.eq("_id", new ObjectId(noteId)),
                Filters.eq("category", NoteCategory.SUSPICIOUS_ACTIVITY.name()),
                Filters.eq("flagStatus", FlagStatus.OPEN.name()));
        Bson update = Updates.combine(
                Updates.set("flagStatus", FlagStatus.RESOLVED.name()),
                Updates.set("resolution", resolutionDocument));

        try {
            return collection.updateOne(filter, update).getModifiedCount() == 1;
        } catch (MongoException e) {
            throw new DataAccessException("Could not resolve suspicious-activity flag.", e);
        }
    }

    private static void validateNewNote(AccountNote note) {
        if (note == null) {
            throw new IllegalArgumentException("Account note is required.");
        }
        if (note.getId() != null) {
            throw new IllegalArgumentException("A new account note must not already have an id.");
        }
        requirePositive(note.getAccountId(), "accountId");
        requirePositive(note.getEmployeeId(), "employeeId");
        if (note.getCategory() == null) {
            throw new IllegalArgumentException("Note category is required.");
        }
        if (note.getNote() == null || note.getNote().isBlank()) {
            throw new IllegalArgumentException("Note text is required.");
        }
        if (note.getCreatedAt() == null) {
            throw new IllegalArgumentException("Note creation time is required.");
        }
        if (note.getTransactionId() != null) {
            requirePositive(note.getTransactionId(), "transactionId");
        }
        if (note.getTags() != null && note.getTags().stream().anyMatch(tag -> tag == null)) {
            throw new IllegalArgumentException("Note tags must not contain null values.");
        }

        if (note.getCategory() == NoteCategory.SUSPICIOUS_ACTIVITY) {
            if (note.getFlagStatus() != null && note.getFlagStatus() != FlagStatus.OPEN) {
                throw new IllegalArgumentException("A new suspicious-activity flag must be open.");
            }
            if (note.getResolution() != null) {
                throw new IllegalArgumentException("A new suspicious-activity flag cannot have a resolution.");
            }
        } else if (note.getFlagStatus() != null || note.getResolution() != null) {
            throw new IllegalArgumentException("Only suspicious-activity notes may have flag status or resolution.");
        }
    }

    private static List<Bson> buildFilters(AccountNoteFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("Account note filter is required.");
        }
        List<Bson> filters = new ArrayList<>();
        if (filter.getAccountId() != null) {
            requirePositive(filter.getAccountId(), "accountId");
            filters.add(Filters.eq("accountId", filter.getAccountId()));
        }
        if (filter.getCategory() != null) {
            filters.add(Filters.eq("category", filter.getCategory().name()));
        }
        if (filter.getEmployeeId() != null) {
            requirePositive(filter.getEmployeeId(), "employeeId");
            filters.add(Filters.eq("employeeId", filter.getEmployeeId()));
        }
        addDateRange(filters, filter.getFrom(), filter.getTo(), "createdAt");
        if (filters.isEmpty()) {
            throw new IllegalArgumentException("At least one account note filter is required.");
        }
        return filters;
    }

    private static void addDateRange(List<Bson> filters, OffsetDateTime from,
                                    OffsetDateTime to, String field) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("The start of the date range must not be after its end.");
        }
        if (from != null) {
            filters.add(Filters.gte(field, toDate(from)));
        }
        if (to != null) {
            filters.add(Filters.lte(field, toDate(to)));
        }
    }

    private static void validateResolution(NoteResolution resolution) {
        if (resolution == null || resolution.getResolvedAt() == null) {
            throw new IllegalArgumentException("Resolution time is required.");
        }
        requirePositive(resolution.getResolvedByEmployeeId(), "resolvedByEmployeeId");
        if (resolution.getResolutionNote() == null || resolution.getResolutionNote().isBlank()) {
            throw new IllegalArgumentException("A resolution explanation is required.");
        }
    }

    private static void requirePositive(int value, String field) {
        if (value <= 0) {
            throw new IllegalArgumentException(field + " must be greater than zero.");
        }
    }

    /**
     * Converts application timestamps to BSON dates, which store UTC instants at millisecond precision.
     */
    private static Date toDate(OffsetDateTime value) {
        return Date.from(value.toInstant());
    }

    /**
     * Maps a Mongo document back to the application model and rejects malformed persisted data.
     */
    private static AccountNote fromDocument(Document document) {
        try {
            AccountNote note = new AccountNote();
            note.setId(document.getObjectId("_id").toHexString());
            note.setAccountId(requiredInt(document, "accountId"));
            note.setEmployeeId(requiredInt(document, "employeeId"));
            note.setCategory(NoteCategory.valueOf(document.getString("category")));
            note.setNote(document.getString("note"));
            note.setCreatedAt(requiredDate(document, "createdAt"));
            note.setTransactionId(optionalInt(document, "transactionId"));
            note.setTags(document.getList("tags", String.class));

            String flagStatus = document.getString("flagStatus");
            if (flagStatus != null) {
                note.setFlagStatus(FlagStatus.valueOf(flagStatus));
            }
            Document resolutionDocument = document.get("resolution", Document.class);
            if (resolutionDocument != null) {
                NoteResolution resolution = new NoteResolution();
                resolution.setResolvedAt(requiredDate(resolutionDocument, "resolvedAt"));
                resolution.setResolvedByEmployeeId(requiredInt(resolutionDocument, "resolvedByEmployeeId"));
                resolution.setResolutionNote(resolutionDocument.getString("resolutionNote"));
                note.setResolution(resolution);
            }
            return note;
        } catch (IllegalArgumentException | ClassCastException e) {
            throw new DataAccessException("MongoDB returned an invalid account note document.", e);
        }
    }

    private static int requiredInt(Document document, String field) {
        Integer value = optionalInt(document, field);
        if (value == null) {
            throw new DataAccessException("MongoDB document is missing required integer field '" + field + "'.");
        }
        return value;
    }

    private static Integer optionalInt(Document document, String field) {
        Object value = document.get(field);
        if (value == null) {
            return null;
        }
        if (value instanceof Integer integer) {
            return integer;
        }
        if (value instanceof Long number
                && number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
            return number.intValue();
        }
        throw new DataAccessException("MongoDB document has an invalid integer field '" + field + "'.");
    }

    private static OffsetDateTime requiredDate(Document document, String field) {
        Date value = document.getDate(field);
        if (value == null) {
            throw new DataAccessException("MongoDB document is missing required date field '" + field + "'.");
        }
        return value.toInstant().atOffset(ZoneOffset.UTC);
    }
}
