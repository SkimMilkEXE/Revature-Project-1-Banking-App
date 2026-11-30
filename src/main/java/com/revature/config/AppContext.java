package com.revature.config;

import com.mongodb.client.MongoDatabase;
import com.revature.dao.AccountDao;
import com.revature.dao.ActivityLogDao;
import com.revature.dao.mongo.MongoAccountNoteDao;
import com.revature.dao.mongo.MongoActivityLogDao;
import com.revature.dao.postgres.PostgresAccountDao;
import com.revature.dao.postgres.PostgresCustomerDao;
import com.revature.dao.postgres.PostgresEmployeeDao;
import com.revature.dao.postgres.PostgresTransactionDao;
import com.revature.service.AccountService;
import com.revature.service.ActivityLogService;
import com.revature.service.AuthService;
import com.revature.service.CustomerService;
import com.revature.service.EmployeeService;
import com.revature.service.NoteService;
import com.revature.service.TransactionService;

/**
 * Builds the real PostgreSQL and MongoDB DAOs and hands them to the services. Create one at startup
 * with try-with-resources so the MongoDB client is closed on exit:
 *
 * <pre>{@code
 * try (AppContext app = new AppContext()) {
 *     // run the start menu with app.auth(), app.accounts(), ...
 * }
 * }</pre>
 *
 * PostgreSQL DAOs open and close a connection per call, so there is nothing else to close.
 */
public final class AppContext implements AutoCloseable {

    private final MongoConnectionFactory mongo;
    private final AuthService auth;
    private final CustomerService customers;
    private final AccountService accounts;
    private final TransactionService transactions;
    private final ActivityLogService activityLog;
    private final NoteService notes;
    private final EmployeeService employees;

    /**
     * @throws IllegalStateException if application.properties is missing or incomplete
     */
    public AppContext() {
        mongo = new MongoConnectionFactory();
        MongoDatabase database = mongo.getDatabase();

        AccountDao accountDao = new PostgresAccountDao();
        PostgresCustomerDao customerDao = new PostgresCustomerDao();
        ActivityLogDao activityLogDao = new MongoActivityLogDao(database);

        auth = new AuthService(customerDao, new PostgresEmployeeDao());
        customers = new CustomerService(customerDao);
        accounts = new AccountService(accountDao);
        transactions = new TransactionService(accounts, new PostgresTransactionDao());
        activityLog = new ActivityLogService(activityLogDao);
        notes = new NoteService(new MongoAccountNoteDao(database), accounts, activityLog);
        employees = new EmployeeService(accounts, transactions, notes, activityLog);
    }

    public AuthService auth() {
        return auth;
    }

    public CustomerService customers() {
        return customers;
    }

    public AccountService accounts() {
        return accounts;
    }

    public TransactionService transactions() {
        return transactions;
    }

    public ActivityLogService activityLog() {
        return activityLog;
    }

    public NoteService notes() {
        return notes;
    }

    public EmployeeService employees() {
        return employees;
    }

    @Override
    public void close() {
        mongo.close();
    }
}
