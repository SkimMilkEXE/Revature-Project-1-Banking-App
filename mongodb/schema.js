// Run with: mongosh "mongodb://localhost:27017/banking_notes" --file mongodb/schema.js
// The database name comes from the connection URI; use a local, non-production database.
// accountId, employeeId, customerId, and transactionId are PostgreSQL-generated references; 
// MongoDB does not enforce foreign keys for them.

const noteValidator = {
  $jsonSchema: {
    bsonType: "object",
    required: ["accountId", "employeeId", "category", "note", "createdAt", "resolved"],
    oneOf: [
      {
        properties: { resolved: { enum: [false] } },
        required: ["resolved"]
      },
      {
        properties: { resolved: { enum: [true] } },
        required: ["resolved", "resolvedAt", "resolvedByEmployeeId", "resolutionNote"]
      }
    ],
    properties: {
      _id: { bsonType: "objectId" },
      accountId: { bsonType: ["int", "long"], minimum: 1 },
      employeeId: { bsonType: ["int", "long"], minimum: 1 },
      category: {
        bsonType: "string",
        enum: ["GENERAL", "WIRE_TRANSFER", "SUSPICIOUS_ACTIVITY", "CUSTOMER_CONTACT"]
      },
      note: { bsonType: "string", minLength: 1 },
      createdAt: { bsonType: "date" },
      transactionId: { bsonType: ["int", "long"], minimum: 1 },
      tags: {
        bsonType: "array",
        items: { bsonType: "string" }
      },
      // The note text remains immutable. A suspicious flag may be resolved once;
      // record the resolver, time, and reason with the state change.
      resolved: { bsonType: "bool" },
      resolvedAt: { bsonType: "date" },
      resolvedByEmployeeId: { bsonType: ["int", "long"], minimum: 1 },
      resolutionNote: { bsonType: "string", minLength: 1 }
    }
  }
};

const activityLogValidator = {
  $jsonSchema: {
    bsonType: "object",
    required: ["employeeId", "actionType", "timestamp", "details"],
    anyOf: [
      { required: ["accountId"] },
      { required: ["customerId"] }
    ],
    properties: {
      _id: { bsonType: "objectId" },
      employeeId: { bsonType: ["int", "long"], minimum: 1 },
      actionType: { bsonType: "string", minLength: 1 },
      accountId: { bsonType: ["int", "long"], minimum: 1 },
      relatedAccountId: { bsonType: ["int", "long"], minimum: 1 },
      customerId: { bsonType: ["int", "long"], minimum: 1 },
      transactionId: { bsonType: ["int", "long"], minimum: 1 },
      timestamp: { bsonType: "date" },
      details: { bsonType: "string", minLength: 1 }
    }
  }
};

function ensureCollection(name, validator) {
  if (db.getCollectionNames().includes(name)) {
    db.runCommand({
      collMod: name,
      validator: validator,
      validationLevel: "strict",
      validationAction: "error"
    });
  } else {
    db.createCollection(name, {
      validator: validator,
      validationLevel: "strict",
      validationAction: "error"
    });
  }
}

ensureCollection("account_notes", noteValidator);
ensureCollection("activity_logs", activityLogValidator);

// Account note history and common note filters.
db.account_notes.createIndex(
  { accountId: 1, createdAt: -1 },
  { name: "notes_by_account_newest" }
);
db.account_notes.createIndex(
  { category: 1, createdAt: -1 },
  { name: "notes_by_category_newest" }
);
db.account_notes.createIndex(
  { employeeId: 1, createdAt: -1 },
  { name: "notes_by_employee_newest" }
);
db.account_notes.createIndex(
  { accountId: 1, createdAt: -1 },
  {
    name: "open_suspicious_notes_by_account",
    partialFilterExpression: {
      category: "SUSPICIOUS_ACTIVITY",
      resolved: false
    }
  }
);

// Employee activity history and filtering.
db.activity_logs.createIndex(
  { accountId: 1, timestamp: -1 },
  { name: "activity_by_account_newest" }
);
db.activity_logs.createIndex(
  { customerId: 1, timestamp: -1 },
  { name: "activity_by_customer_newest" }
);
db.activity_logs.createIndex(
  { employeeId: 1, actionType: 1, timestamp: -1 },
  { name: "activity_by_employee_action_date" }
);
db.activity_logs.createIndex(
  { actionType: 1, timestamp: -1 },
  { name: "activity_by_action_date" }
);

print(`MongoDB collections and indexes are ready in database "${db.getName()}".`);
