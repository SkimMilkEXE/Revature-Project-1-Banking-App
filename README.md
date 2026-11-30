# Banking App

A console banking application for customers and bank employees. Customers manage their own accounts and money. Employees help customers, move money on their behalf, freeze compromised accounts, and keep notes. Every significant employee action is logged for auditing.

Banking data (customers, employees, accounts, transactions) lives in **PostgreSQL**. Employee notes and activity logs live in **MongoDB**.

## Features

### Customers

- Register, log in and update their profile, including changing their password.
- Open checking and savings accounts, view all accounts and balances, and close an account once its balance is $0.
- Deposit, withdraw and transfer money to their own accounts or another customer's account. Overdrafts are rejected.
- View transaction history, newest first, filtered by type or date range. Each entry shows the amount, date, type and resulting balance.
- See a clear "contact the bank" message when an account is frozen.

### Employees

- Log in with seeded employee credentials.
- Search customers, then view their accounts, balances and transaction history.
- Make a wire transfer on a customer's behalf. A note saying why and at whose request is required.
- Freeze an account with a reason, and unfreeze it with a note on the outcome of the review.
- Add categorized notes to an account, with an optional related transaction id and tags.
- Flag suspicious activity, list accounts with open flags, and resolve a flag.
- View and filter notes (category, author, date range) and activity logs (employee, action type, date range).

Customers only see customer options, and employees only see employee options. The service layer enforces the same rules, so a customer can't reach employee features even by calling the services directly.

## Technologies

| Area | Choice |
|---|---|
| Language | Java 17 |
| Build | Maven |
| Banking database | PostgreSQL, through JDBC (`org.postgresql:postgresql` 42.7.7) |
| Notes and logs database | MongoDB, through the MongoDB Java sync driver (`org.mongodb:mongodb-driver-sync` 5.5.1) |
| Tests | JUnit 5 (Jupiter) with in-memory fake DAOs |
| Passwords | Salted PBKDF2-HMAC-SHA256 (600,000 iterations), from the JDK |

## Architecture

```
App.java  ->  ui/ (console menus)  ->  service/ (business rules)  ->  dao/ interfaces
                                                                        |-- dao/postgres/  (JDBC)
                                                                        '-- dao/mongo/     (MongoDB driver)
```

| Package | Responsibility |
|---|---|
| `ui` | Menus, prompts and output. `ConsoleIO` reads and re-prompts on bad input, and `runSafely` turns errors into messages so the app never crashes on a failed operation. |
| `service` | All business rules: validation, roles, account ownership, account status, balances and the cross-database strategy. Every method takes the `LoggedInUser` as its first parameter. |
| `dao` | Interfaces for each kind of data. The services depend only on these. |
| `dao.postgres` | JDBC implementations using prepared statements and try-with-resources. `PostgresErrors` turns constraint violations into the app's own exceptions. |
| `dao.mongo` | MongoDB implementations of the note and activity log DAOs. |
| `config` | Reads `application.properties` and opens the PostgreSQL and MongoDB connections. |
| `model` | Plain data classes and enums (`Account`, `Transaction`, `AccountNote`, `ActivityAction`, ...). |
| `exception` | `BankingException` and its subclasses carry messages that are safe to show the user. `DataAccessException` covers database failures. |
| `security` | `PasswordHasher`. |

`App.java` builds the DAOs, hands them to the services through their constructors, starts the console, and closes the MongoDB client on exit.

### DAO implementation

Each kind of data has a DAO interface (`CustomerDao`, `EmployeeDao`, `AccountDao`, `TransactionDao`, `AccountNoteDao`, `ActivityLogDao`). The services only ever see these interfaces, so:

- Business logic is not tied to JDBC or MongoDB code.
- The unit tests swap in in-memory fakes from `src/test/java/com/revature/dao/fake/`, so they run without either database.

#### No hard deletes

The DAOs create, read and update records, but nothing is ever deleted. This is deliberate, because a bank has to keep its records:

- **Closing an account** changes its status to `CLOSED` (an update). The account and its transactions are kept for history, and a closed account can't be used again.
- **Transactions** are permanent. A mistake is fixed with a new transaction, never by removing one.
- **Notes** are never edited or deleted (US-33). Resolving a flag adds a resolution to the note and leaves the original text unchanged.
- **Activity logs** are append-only, so the audit trail can be trusted.

The only deletes in the project are the setup scripts resetting a local database, and the MongoDB integration tests dropping their throwaway database.

#### Connections

The PostgreSQL DAOs open a connection per call and close it with try-with-resources. A transfer runs both sides (TRANSFER_OUT and TRANSFER_IN) in one database transaction, so money is never removed without also being deposited. The MongoDB DAOs share one `MongoClient`, which is closed when the app exits.

## PostgreSQL design

The schema is in [`sql/schema.sql`](sql/schema.sql). All tables live in a PostgreSQL schema named `"Revature Banking App"`, which the app selects on every connection.

```mermaid
erDiagram
    customers ||--o{ accounts : owns
    accounts ||--o{ transactions : has
    accounts |o--o{ transactions : "related account"
    employees |o--o{ transactions : "initiated by"

    customers {
        serial customer_id PK
        varchar username UK
        varchar password_hash
        varchar first_name
        varchar last_name
        varchar email UK
        varchar phone
        timestamptz created_at
    }
    employees {
        serial employee_id PK
        varchar username UK
        varchar password_hash
        varchar first_name
        varchar last_name
        timestamptz created_at
    }
    accounts {
        serial account_id PK
        int customer_id FK
        varchar account_type "CHECKING or SAVINGS"
        numeric balance "CHECK >= 0"
        varchar status "ACTIVE, FROZEN or CLOSED"
        timestamptz opened_at
    }
    transactions {
        serial transaction_id PK
        int account_id FK
        varchar transaction_type "DEPOSIT, WITHDRAWAL, TRANSFER_IN or TRANSFER_OUT"
        numeric amount "CHECK > 0"
        numeric balance_after "CHECK >= 0"
        int related_account_id FK "other side of a transfer"
        int initiated_by_employee_id FK "set for wire transfers"
        varchar description
        timestamptz created_at
    }
```

Key points:

- Customers and employees are separate tables, with separate logins.
- `CHECK` constraints stop negative balances, non-positive amounts and unknown types or statuses, even if a bug got past the service layer.
- `initiated_by_employee_id` is `NULL` when the customer made the transaction, and set to the employee's id for a wire transfer.
- `balance_after` records the resulting balance on every transaction for the history view.
- Indexes: `accounts(customer_id)` for "my accounts", and `transactions(account_id, created_at DESC)` for history.

## MongoDB design

The setup script is [`mongodb/schema.js`](mongodb/schema.js). It creates two collections in the `banking_notes` database, each with a `$jsonSchema` validator and indexes.

### `account_notes`

Notes employees write about an account. Notes are never edited or deleted. A suspicious-activity flag is resolved by adding a `resolution` to the note, which leaves the original text unchanged.

```json
{
  "_id": { "$oid": "6750a1f2c3d4e5f600000001" },
  "accountId": 3,
  "employeeId": 1,
  "category": "SUSPICIOUS_ACTIVITY",
  "note": "Three large withdrawals within an hour from a new device.",
  "createdAt": { "$date": "2026-11-30T15:04:00Z" },
  "transactionId": 42,
  "tags": ["withdrawal", "new-device"],
  "flagStatus": "RESOLVED",
  "resolution": {
    "resolvedAt": { "$date": "2026-11-30T16:20:00Z" },
    "resolvedByEmployeeId": 2,
    "resolutionNote": "Customer confirmed the withdrawals by phone."
  }
}
```

- `category` is one of `GENERAL`, `WIRE_TRANSFER`, `SUSPICIOUS_ACTIVITY` or `CUSTOMER_CONTACT`.
- `flagStatus` (`OPEN` or `RESOLVED`) and `resolution` are only allowed on `SUSPICIOUS_ACTIVITY` notes. The validator enforces this.
- `transactionId` and `tags` are optional.

Indexes: `{accountId, createdAt desc}`, `{category, createdAt desc}`, `{employeeId, createdAt desc}` and `{flagStatus, accountId}`. They support an account's notes newest first, each note filter, and the open-flags list.

### `activity_logs`

An append-only audit trail of employee actions.

```json
{
  "_id": { "$oid": "6750a1f2c3d4e5f600000002" },
  "employeeId": 1,
  "actionType": "WIRE_TRANSFER",
  "accountId": 3,
  "relatedAccountId": 5,
  "customerId": 1,
  "transactionId": 42,
  "timestamp": { "$date": "2026-11-30T15:10:00Z" },
  "details": "Wire transfer of $250.00 to account 5."
}
```

- `actionType` is one of `VIEW_CUSTOMER_ACCOUNTS`, `WIRE_TRANSFER`, `FREEZE_ACCOUNT`, `UNFREEZE_ACCOUNT`, `CREATE_NOTE` or `RESOLVE_FLAG`.
- Every entry must have an `accountId` or a `customerId`. The other id fields are optional.

Indexes: `{accountId, timestamp desc}`, `{customerId, timestamp desc}`, `{employeeId, actionType, timestamp desc}` and `{actionType, timestamp desc}`.

## Why each kind of data lives where it does

- **PostgreSQL holds the money.** Balances and transactions need foreign keys, `CHECK` constraints and ACID transactions, so that a transfer either fully happens or doesn't happen at all, and a balance can never go negative. PostgreSQL is the system of record.
- **MongoDB holds notes and logs.** They are text-heavy and vary in shape: optional transaction ids, tags, and a resolution only on flags. They are mostly appended and then searched by account, author, type or date. A document store fits that well, and the indexes above cover the common searches.

## Cross-database references and consistency

**References.** MongoDB documents store PostgreSQL ids as plain integer fields (`accountId`, `customerId`, `employeeId`, `transactionId`, `relatedAccountId`). MongoDB can't enforce foreign keys, so the service layer checks that the account exists before it saves a note.

**Consistency strategy.** Operations that touch both databases (wire transfer, freeze, unfreeze, viewing a customer's accounts) always run in this order:

1. **Write to PostgreSQL first.** This is the banking change: moving the money or changing the account status. If it fails, nothing else happens and the employee sees an error.
2. **Then write to MongoDB:** the note and the activity log entry.
3. **If a MongoDB write fails, the PostgreSQL change stands.** It is never rolled back. The service returns the result together with a warning (`OperationResult`) instead of throwing an error. The console shows that warning, for example: *"The wire transfer was completed, but the note could not be saved. Please add the note again."* The employee can then re-enter the note with "Add account note".

The service catches any error from the MongoDB step, not only database errors. If an employee were told a completed wire transfer had failed, they might retry it and move the money twice.

`EmployeeServiceTest.mongoFailureAfterTransferKeepsTheTransferAndReturnsAWarning` covers this rule.

## Configuration

Connection settings come from `src/main/resources/application.properties`. Git ignores that file, so credentials are never committed.

1. Copy [`src/main/resources/application.properties.example`](src/main/resources/application.properties.example) to `application.properties` in the same folder.
2. Fill in your local values:

```properties
db.postgres.url=jdbc:postgresql://localhost:5432/banking
db.postgres.username=your_postgres_user
db.postgres.password=your_postgres_password

db.mongo.uri=mongodb://localhost:27017
db.mongo.database=banking_notes
```

A default local MongoDB install has no login, so the URI needs no username or password. If yours has authentication turned on, put the credentials in the URI in `application.properties` only.

## Employee accounts

There is no way to register an employee from the app. Employees are seeded by [`sql/test_data.sql`](sql/test_data.sql), which inserts them with PBKDF2 password hashes. To add another employee, generate a hash with `PasswordHasher.hash(...)` and add a row to that script.

The seed script also creates sample customers, accounts and transactions. All of it is made-up data for local development:

| Role | Usernames | Password |
|---|---|---|
| Customer | `jdoe`, `asmith`, `bwong`, `cgarcia`, `dpatel` | `Customer123!` |
| Employee | `mlee`, `rkhan` | `Employee123!` |

## Setup and run

### Prerequisites

- JDK 17 or newer
- Maven 3.9 or newer
- PostgreSQL (tested with 18), running on port 5432
- MongoDB Community Server, running on port 27017, plus `mongosh`

### 1. Start both databases

On Windows, both install as services that start automatically. Check that "postgresql-x64-18" and "MongoDB" are running in the Services app.

### 2. Create the PostgreSQL database

```powershell
& "C:\Program Files\PostgreSQL\18\bin\createdb.exe" -h localhost -U postgres banking
```

### 3. Create the tables and load the sample data

> **Warning:** `schema.sql` drops and recreates the app's tables, and `test_data.sql` empties them before reloading. Only run them against a local development database.

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h localhost -U postgres -d banking -v ON_ERROR_STOP=1 -f .\sql\schema.sql
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -h localhost -U postgres -d banking -v ON_ERROR_STOP=1 -f .\sql\test_data.sql
```

### 4. Create the MongoDB collections and indexes

This script is safe to run more than once.

```powershell
mongosh "mongodb://localhost:27017/banking_notes" --file .\mongodb\schema.js
```

### 5. Configure

Create `application.properties` as described in [Configuration](#configuration).

### 6. Run

From VS Code, open `src/main/java/com/revature/App.java` and click **Run** above `main`. Or from a terminal:

```powershell
mvn compile exec:java "-Dexec.mainClass=com.revature.App"
```

Then log in with one of the accounts in [Employee accounts](#employee-accounts).

## Tests

```powershell
mvn test
```

The unit tests need no database. They cover the service layer through the fake DAOs, including:

- Registration, login and password hashing.
- Account ownership, closing rules, and frozen and closed accounts.
- Deposits, withdrawals, transfers, overdrafts and invalid amounts.
- Role checks: customers blocked from employee features.
- Notes: a `CREATE_NOTE` log on every note, empty notes rejected, resolving a flag keeps the original text, and the filters.
- Activity log filters.
- Wire transfers requiring a note, freeze and unfreeze, and the MongoDB-failure warning described above.

The MongoDB DAO integration tests are skipped by default. To run them against a local MongoDB (each run uses a throwaway database that is dropped afterwards):

```powershell
mvn test "-Dmongo.integration=true" "-Dmongo.test.uri=mongodb://localhost:27017"
```

## Known limitations

- **Console only.** There is no web or graphical interface, and no session timeout.
- **Employees can only be created through the seed script.**
- **A note's related transaction id isn't checked** to make sure it belongs to that account.
- **Adding a note can partly fail.** If a note saves but its `CREATE_NOTE` log entry fails, the employee sees a database error even though the note exists. Retrying then creates a duplicate note.
- **Passwords are hidden only in a real console.** When input is redirected, as in some IDE run windows, the typed password is visible.

## Optional enhancements completed

- MongoDB `$jsonSchema` validators that reject malformed notes and log entries, including the rule that only suspicious-activity notes can carry a flag.
- PostgreSQL constraint errors (duplicate username or email, negative balance) mapped to clear user-facing messages.
- Integration tests for the MongoDB DAOs that run against a throwaway database.
