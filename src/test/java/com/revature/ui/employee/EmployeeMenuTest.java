package com.revature.ui.employee;

import com.revature.model.Account;
import com.revature.model.AccountStatus;
import com.revature.model.AccountType;
import com.revature.model.LoggedInUser;
import com.revature.model.Role;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;
import com.revature.service.ActivityLogService;
import com.revature.service.CustomerService;
import com.revature.service.EmployeeService;
import com.revature.service.NoteService;
import com.revature.service.OperationResult;
import com.revature.service.TransactionService;
import com.revature.ui.ConsoleIO;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeMenuTest {

    @Test
    void showsCustomerAccountsAndSelectedAccountHistory() {
        Account account = new Account();
        account.setAccountId(314);
        account.setAccountType(AccountType.CHECKING);
        account.setBalance(new BigDecimal("55.00"));
        account.setStatus(AccountStatus.ACTIVE);

        Transaction transaction = new Transaction();
        transaction.setTransactionId(9);
        transaction.setTransactionType(TransactionType.DEPOSIT);
        transaction.setAmount(new BigDecimal("55.00"));
        transaction.setBalanceAfter(new BigDecimal("55.00"));
        transaction.setCreatedAt(OffsetDateTime.parse("2026-11-30T12:00:00Z"));

        EmployeeService employeeService = new EmployeeService(null, null, null, null) {
            @Override
            public OperationResult<List<Account>> viewCustomerAccounts(LoggedInUser user, int customerId) {
                return new OperationResult<>(List.of(account), "The activity log entry could not be saved.");
            }
        };
        TransactionService transactionService = new TransactionService(null, null) {
            @Override
            public List<Transaction> getHistory(LoggedInUser user, int accountId, TransactionType type,
                                                LocalDate from, LocalDate to) {
                return List.of(transaction);
            }
        };

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        EmployeeMenu menu = new EmployeeMenu(
                new ConsoleIO(new BufferedReader(new StringReader("2\n27\n314\n0\n")),
                        new PrintStream(output, true)),
                new CustomerService(null),
                transactionService,
                employeeService,
                new NoteService(null, null, null),
                new ActivityLogService(null));

        menu.run(new LoggedInUser(3, Role.EMPLOYEE));

        String text = output.toString();
        assertTrue(text.contains("ID 314 | CHECKING | $55.00 | ACTIVE"));
        assertTrue(text.contains("Warning: The activity log entry could not be saved."));
        assertTrue(text.contains("Transaction 9 | DEPOSIT"));
    }
}
