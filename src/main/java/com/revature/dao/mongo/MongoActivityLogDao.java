package com.revature.dao.mongo;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.revature.dao.ActivityLogDao;
import com.revature.exception.DataAccessException;
import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * MongoDB implementation of {@link ActivityLogDao}. Mongo document ids are ObjectIds, while
 * PostgreSQL ids are stored as numeric references.
 */
public class MongoActivityLogDao implements ActivityLogDao {
    private final MongoCollection<Document> collection;

    /**
     * Uses the shared Mongo database without taking ownership of its client.
     */
    public MongoActivityLogDao(MongoDatabase database) {
        if (database == null) {
            throw new IllegalArgumentException("MongoDB database is required.");
        }
        collection = database.getCollection("activity_logs");
    }

    /**
     * Appends an activity record; optional PostgreSQL references are omitted when absent.
     */
    @Override
    public ActivityLogEntry create(ActivityLogEntry entry) {
        validateNewEntry(entry);

        ObjectId id = new ObjectId();
        Document document = new Document("_id", id)
                .append("employeeId", entry.getEmployeeId())
                .append("actionType", entry.getActionType())
                .append("timestamp", toDate(entry.getTimestamp()))
                .append("details", entry.getDetails());
        appendIfPresent(document, "accountId", entry.getAccountId());
        appendIfPresent(document, "relatedAccountId", entry.getRelatedAccountId());
        appendIfPresent(document, "customerId", entry.getCustomerId());
        appendIfPresent(document, "transactionId", entry.getTransactionId());

        try {
            collection.insertOne(document);
            return fromDocument(document);
        } catch (MongoException e) {
            throw new DataAccessException("Could not save employee activity log entry.", e);
        }
    }

    /**
     * Lists an account's activity newest first.
     */
    @Override
    public List<ActivityLogEntry> findByAccountIdNewestFirst(int accountId) {
        requirePositive(accountId, "accountId");
        try {
            List<ActivityLogEntry> entries = new ArrayList<>();
            collection.find(Filters.eq("accountId", accountId))
                    .sort(Sorts.descending("timestamp"))
                    .forEach(document -> entries.add(fromDocument(document)));
            return entries;
        } catch (MongoException e) {
            throw new DataAccessException("Could not load activity for account " + accountId + ".", e);
        }
    }

    /**
     * Applies every populated filter as an AND condition and sorts matches newest first.
     *
     * @throws IllegalArgumentException if no filter field is provided
     */
    @Override
    public List<ActivityLogEntry> findByFilter(ActivityLogFilter filter) {
        List<Bson> filters = buildFilters(filter);
        try {
            List<ActivityLogEntry> entries = new ArrayList<>();
            collection.find(Filters.and(filters))
                    .sort(Sorts.descending("timestamp"))
                    .forEach(document -> entries.add(fromDocument(document)));
            return entries;
        } catch (MongoException e) {
            throw new DataAccessException("Could not search employee activity logs.", e);
        }
    }

    private static void validateNewEntry(ActivityLogEntry entry) {
        if (entry == null) {
            throw new IllegalArgumentException("Activity log entry is required.");
        }
        if (entry.getId() != null) {
            throw new IllegalArgumentException("A new activity log entry must not already have an id.");
        }
        requirePositive(entry.getEmployeeId(), "employeeId");
        if (entry.getActionType() == null || entry.getActionType().isBlank()) {
            throw new IllegalArgumentException("Activity action type is required.");
        }
        if (entry.getTimestamp() == null) {
            throw new IllegalArgumentException("Activity timestamp is required.");
        }
        if (entry.getDetails() == null || entry.getDetails().isBlank()) {
            throw new IllegalArgumentException("Activity details are required.");
        }
        if (entry.getAccountId() == null && entry.getCustomerId() == null) {
            throw new IllegalArgumentException("An activity entry must reference an account or customer.");
        }
        validateOptionalId(entry.getAccountId(), "accountId");
        validateOptionalId(entry.getRelatedAccountId(), "relatedAccountId");
        validateOptionalId(entry.getCustomerId(), "customerId");
        validateOptionalId(entry.getTransactionId(), "transactionId");
    }

    private static List<Bson> buildFilters(ActivityLogFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("Activity log filter is required.");
        }
        List<Bson> filters = new ArrayList<>();
        addIdFilter(filters, "accountId", filter.getAccountId());
        addIdFilter(filters, "customerId", filter.getCustomerId());
        addIdFilter(filters, "employeeId", filter.getEmployeeId());
        if (filter.getActionType() != null) {
            if (filter.getActionType().isBlank()) {
                throw new IllegalArgumentException("Action type filter must not be blank.");
            }
            filters.add(Filters.eq("actionType", filter.getActionType()));
        }
        addDateRange(filters, filter.getFrom(), filter.getTo());
        if (filters.isEmpty()) {
            throw new IllegalArgumentException("At least one activity log filter is required.");
        }
        return filters;
    }

    private static void addIdFilter(List<Bson> filters, String field, Integer value) {
        if (value != null) {
            requirePositive(value, field);
            filters.add(Filters.eq(field, value));
        }
    }

    private static void addDateRange(List<Bson> filters, OffsetDateTime from, OffsetDateTime to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("The start of the date range must not be after its end.");
        }
        if (from != null) {
            filters.add(Filters.gte("timestamp", toDate(from)));
        }
        if (to != null) {
            filters.add(Filters.lte("timestamp", toDate(to)));
        }
    }

    private static void appendIfPresent(Document document, String field, Integer value) {
        if (value != null) {
            document.append(field, value);
        }
    }

    private static void validateOptionalId(Integer value, String field) {
        if (value != null) {
            requirePositive(value, field);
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
    private static ActivityLogEntry fromDocument(Document document) {
        try {
            ActivityLogEntry entry = new ActivityLogEntry();
            entry.setId(document.getObjectId("_id").toHexString());
            entry.setEmployeeId(requiredInt(document, "employeeId"));
            entry.setActionType(document.getString("actionType"));
            entry.setAccountId(optionalInt(document, "accountId"));
            entry.setRelatedAccountId(optionalInt(document, "relatedAccountId"));
            entry.setCustomerId(optionalInt(document, "customerId"));
            entry.setTransactionId(optionalInt(document, "transactionId"));
            entry.setTimestamp(requiredDate(document, "timestamp"));
            entry.setDetails(document.getString("details"));
            return entry;
        } catch (IllegalArgumentException | ClassCastException e) {
            throw new DataAccessException("MongoDB returned an invalid activity log document.", e);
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
