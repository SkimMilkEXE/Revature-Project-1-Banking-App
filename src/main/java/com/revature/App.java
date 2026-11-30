package com.revature;

import com.revature.dao.postgres.PostgresAccountDao;
import com.revature.dao.postgres.PostgresCustomerDao;
import com.revature.dao.postgres.PostgresEmployeeDao;
import com.revature.dao.postgres.PostgresTransactionDao;
import com.revature.service.AccountService;
import com.revature.service.AuthService;
import com.revature.service.CustomerService;
import com.revature.service.TransactionService;
import com.revature.ui.ConsoleApp;

public class App {
    public static void main(String[] args) {
        AccountService accountService = new AccountService(new PostgresAccountDao());
        TransactionService transactionService = new TransactionService(
                accountService, new PostgresTransactionDao());
        PostgresCustomerDao customerDao = new PostgresCustomerDao();
        AuthService authService = new AuthService(
                customerDao, new PostgresEmployeeDao());
        CustomerService customerService = new CustomerService(customerDao);

        new ConsoleApp(authService, customerService, accountService, transactionService).run();
    }
}
