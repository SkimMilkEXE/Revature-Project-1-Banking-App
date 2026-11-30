package com.revature;

import com.revature.config.MongoConnectionFactory;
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
import com.revature.ui.ConsoleApp;

public class App {
    public static void main(String[] args) {
        try (MongoConnectionFactory mongo = new MongoConnectionFactory()) {
            AccountService accountService = new AccountService(new PostgresAccountDao());
            TransactionService transactionService = new TransactionService(
                    accountService, new PostgresTransactionDao());
            PostgresCustomerDao customerDao = new PostgresCustomerDao();
            AuthService authService = new AuthService(customerDao, new PostgresEmployeeDao());
            CustomerService customerService = new CustomerService(customerDao);
            ActivityLogService activityLogService =
                    new ActivityLogService(new MongoActivityLogDao(mongo.getDatabase()));
            NoteService noteService = new NoteService(
                    new MongoAccountNoteDao(mongo.getDatabase()), accountService, activityLogService);
            EmployeeService employeeService = new EmployeeService(
                    accountService, transactionService, noteService, activityLogService);

            new ConsoleApp(authService, customerService, accountService, transactionService,
                    employeeService, noteService, activityLogService).run();
        }
    }
}
