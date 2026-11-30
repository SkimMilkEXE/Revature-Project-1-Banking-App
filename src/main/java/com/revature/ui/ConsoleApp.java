package com.revature.ui;

import com.revature.exception.BankingException;
import com.revature.exception.DataAccessException;
import com.revature.model.Account;
import com.revature.model.AccountType;
import com.revature.model.Customer;
import com.revature.model.LoggedInUser;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;
import com.revature.service.AccountService;
import com.revature.service.AuthService;
import com.revature.service.CustomerService;
import com.revature.service.TransactionService;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Console presentation layer for customer banking and the currently available employee lookup flow.
 */
public class ConsoleApp {
    private final AuthService authService;
    private final CustomerService customerService;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final BufferedReader input;
    private final Console console;
    private final PrintStream output;
    private boolean running = true;

    public ConsoleApp(AuthService authService, CustomerService customerService,
                      AccountService accountService, TransactionService transactionService) {
        this(authService, customerService, accountService, transactionService,
                new BufferedReader(new InputStreamReader(System.in)), System.console(), System.out);
    }

    public ConsoleApp(AuthService authService, CustomerService customerService,
                      AccountService accountService, TransactionService transactionService,
                      BufferedReader input, PrintStream output) {
        this(authService, customerService, accountService, transactionService, input, null, output);
    }

    private ConsoleApp(AuthService authService, CustomerService customerService,
                       AccountService accountService, TransactionService transactionService,
                       BufferedReader input, Console console, PrintStream output) {
        this.authService = Objects.requireNonNull(authService, "authService");
        this.customerService = Objects.requireNonNull(customerService, "customerService");
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.transactionService = Objects.requireNonNull(transactionService, "transactionService");
        this.input = Objects.requireNonNull(input, "input");
        this.console = console;
        this.output = Objects.requireNonNull(output, "output");
    }

    public void run() {
        while (running) {
            output.println();
            output.println("=== Banking App ===");
            output.println("1. Customer login");
            output.println("2. Employee login");
            output.println("3. Register as a customer");
            output.println("0. Exit");
            String choice = readLine("Choose an option: ");
            System.out.println();
            if (choice == null) {
                break;
            }
            switch (choice.trim()) {
                case "1" -> login(false);
                case "2" -> login(true);
                case "3" -> register();
                case "0" -> running = false;
                default -> output.println("Choose one of the listed options.");
            }
        }
        output.println("Goodbye.");
    }

    private void login(boolean employee) {
        String username = readLine("Username: ");
        String password = readPassword("Password: ");
        if (username == null || password == null) {
            return;
        }

        runSafely(() -> {
            LoggedInUser user = employee
                    ? authService.loginEmployee(username, password)
                    : authService.loginCustomer(username, password);
            if (employee) {
                employeeMenu(user);
            } else {
                customerMenu(user);
            }
        });
    }

    private void register() {
        output.println();
        output.println("=== Customer registration ===");
        String username = readLine("Username: ");
        String password = readPassword("Password: ");
        String confirmation = readPassword("Confirm password: ");
        String firstName = readLine("First name: ");
        String lastName = readLine("Last name: ");
        String email = readLine("Email: ");
        String phone = readLine("Phone (optional): ");
        System.out.println();
        if (!running || username == null || password == null || confirmation == null
                || firstName == null || lastName == null || email == null || phone == null) {
            return;
        }
        if (!password.equals(confirmation)) {
            output.println("The passwords did not match.");
            return;
        }

        runSafely(() -> {
            Customer customer = authService.register(username, password, firstName, lastName, email, phone);
            output.println("Registration complete. Your customer ID is " + customer.getCustomerId() + ".");
        });
    }

    private void customerMenu(LoggedInUser user) {
        while (running) {
            output.println();
            output.println("=== Customer menu ===");
            output.println("1. View my accounts");
            output.println("2. Open a checking account");
            output.println("3. Open a savings account");
            output.println("4. Deposit");
            output.println("5. Withdraw");
            output.println("6. Transfer");
            output.println("7. Transaction history");
            output.println("8. Update profile");
            output.println("9. Change password");
            output.println("10. Close account");
            output.println("0. Log out");
            String choice = readLine("Choose an option: ");
            System.out.println();
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1" -> runSafely(() -> showAccounts(accountService.getMyAccounts(user)));
                case "2" -> openAccount(user, AccountType.CHECKING);
                case "3" -> openAccount(user, AccountType.SAVINGS);
                case "4" -> makeDeposit(user);
                case "5" -> makeWithdrawal(user);
                case "6" -> makeTransfer(user);
                case "7" -> showHistory(user);
                case "8" -> updateProfile(user);
                case "9" -> changePassword(user);
                case "10" -> closeAccount(user);
                case "0" -> {
                    return;
                }
                default -> output.println("Choose one of the listed options.");
            }
        }
    }

    private void employeeMenu(LoggedInUser user) {
        while (running) {
            output.println();
            output.println("=== Employee menu ===");
            output.println("1. Search customers");
            output.println("0. Log out");
            String choice = readLine("Choose an option: ");
            System.out.println();
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1" -> searchCustomers(user);
                case "0" -> {
                    return;
                }
                default -> output.println("Choose one of the listed options.");
            }
        }
    }

    private void openAccount(LoggedInUser user, AccountType type) {
        runSafely(() -> {
            Account account = accountService.openAccount(user, type);
            output.println(type + " account opened. Account ID: " + account.getAccountId());
        });
    }

    private void makeDeposit(LoggedInUser user) {
        Integer accountId = readPositiveInt("Account ID: ");
        BigDecimal amount = readAmount("Deposit amount: ");
        if (accountId == null || amount == null) {
            return;
        }
        runSafely(() -> showTransaction(
                transactionService.deposit(user, accountId, amount)));
    }

    private void makeWithdrawal(LoggedInUser user) {
        Integer accountId = readPositiveInt("Account ID: ");
        BigDecimal amount = readAmount("Withdrawal amount: ");
        if (accountId == null || amount == null) {
            return;
        }
        runSafely(() -> showTransaction(
                transactionService.withdraw(user, accountId, amount)));
    }

    private void makeTransfer(LoggedInUser user) {
        Integer fromAccountId = readPositiveInt("From account ID: ");
        Integer toAccountId = readPositiveInt("To account ID: ");
        BigDecimal amount = readAmount("Transfer amount: ");
        if (fromAccountId == null || toAccountId == null || amount == null) {
            return;
        }
        runSafely(() -> showTransaction(
                transactionService.transfer(user, fromAccountId, toAccountId, amount)));
    }

    private void showHistory(LoggedInUser user) {
        Integer accountId = readPositiveInt("Account ID: ");
        if (accountId == null) {
            return;
        }
        TransactionType type = readOptionalEnum("Transaction type (blank for all): ", TransactionType.class);
        if (!running) {
            return;
        }
        LocalDate from = readOptionalDate("From date YYYY-MM-DD (blank for none): ");
        LocalDate to = readOptionalDate("To date YYYY-MM-DD (blank for none): ");
        if (!running) {
            return;
        }
        runSafely(() -> {
            List<Transaction> transactions = transactionService.getHistory(user, accountId, type, from, to);
            if (transactions.isEmpty()) {
                output.println("No transactions found.");
                return;
            }
            transactions.forEach(this::showTransaction);
        });
    }

    private void updateProfile(LoggedInUser user) {
        output.println("Enter your updated profile information.");
        String firstName = readLine("First name: ");
        String lastName = readLine("Last name: ");
        String email = readLine("Email: ");
        String phone = readLine("Phone (optional): ");
        if (!running || firstName == null || lastName == null || email == null || phone == null) {
            return;
        }
        runSafely(() -> {
            customerService.updateProfile(user, firstName, lastName, email, phone);
            output.println("Profile updated.");
        });
    }

    private void changePassword(LoggedInUser user) {
        String currentPassword = readPassword("Current password: ");
        String newPassword = readPassword("New password: ");
        String confirmation = readPassword("Confirm new password: ");
        if (currentPassword == null || newPassword == null || confirmation == null) {
            return;
        }
        if (!newPassword.equals(confirmation)) {
            output.println("The passwords did not match.");
            return;
        }
        runSafely(() -> {
            customerService.changePassword(user, currentPassword, newPassword);
            output.println("Password changed.");
        });
    }

    private void closeAccount(LoggedInUser user) {
        Integer accountId = readPositiveInt("Account ID to close: ");
        if (accountId == null) {
            return;
        }
        runSafely(() -> {
            accountService.closeAccount(user, accountId);
            output.println("Account " + accountId + " closed.");
        });
    }

    private void searchCustomers(LoggedInUser user) {
        String search = readLine("Search by username or name: ");
        if (search == null) {
            return;
        }
        runSafely(() -> {
            List<Customer> customers = customerService.searchCustomers(user, search);
            if (customers.isEmpty()) {
                output.println("No customers found.");
                return;
            }
            customers.forEach(customer -> output.printf(
                    "ID %d | %s %s | %s | %s%n",
                    customer.getCustomerId(), customer.getFirstName(), customer.getLastName(),
                    customer.getUsername(), customer.getEmail()));
        });
    }

    private void showAccounts(List<Account> accounts) {
        if (accounts.isEmpty()) {
            output.println("You don't have any accounts yet.");
            return;
        }
        accounts.forEach(account -> output.printf(
                "ID %d | %s | %s | %s%n", account.getAccountId(), account.getAccountType(),
                formatMoney(account.getBalance()), account.getStatus()));
    }

    private void showTransaction(Transaction transaction) {
        output.printf("Transaction %d | %s | %s | balance after: %s | %s%n",
                transaction.getTransactionId(), transaction.getTransactionType(),
                formatMoney(transaction.getAmount()), formatMoney(transaction.getBalanceAfter()),
                transaction.getCreatedAt());
    }

    private Integer readPositiveInt(String prompt) {
        while (running) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                int parsed = Integer.parseInt(value.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Prompt again with a user-facing message below.
            }
            output.println("Enter a whole number greater than zero.");
        }
        return null;
    }

    private BigDecimal readAmount(String prompt) {
        while (running) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                return new BigDecimal(value.trim());
            } catch (NumberFormatException ignored) {
                output.println("Enter a valid amount, for example 25.00.");
            }
        }
        return null;
    }

    private <E extends Enum<E>> E readOptionalEnum(String prompt, Class<E> enumType) {
        while (running) {
            String value = readLine(prompt);
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                output.println("Valid options: " + Arrays.toString(enumType.getEnumConstants()));
            }
        }
        return null;
    }

    private LocalDate readOptionalDate(String prompt) {
        while (running) {
            String value = readLine(prompt);
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return LocalDate.parse(value.trim());
            } catch (DateTimeParseException ignored) {
                output.println("Enter a date in YYYY-MM-DD format.");
            }
        }
        return null;
    }

    private String readPassword(String prompt) {
        if (console == null) {
            return readLine(prompt);
        }
        char[] password = console.readPassword("%s", prompt);
        if (password == null) {
            running = false;
            return null;
        }
        try {
            return new String(password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private String readLine(String prompt) {
        String line;
        if (console != null) {
            line = console.readLine("%s", prompt);
        } else {
            output.print(prompt);
            output.flush();
            try {
                line = input.readLine();
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read console input.", e);
            }
        }
        if (line == null) {
            running = false;
        }
        return line;
    }

    private void runSafely(Runnable action) {
        try {
            action.run();
        } catch (BankingException e) {
            output.println("Error: " + e.getMessage());
        } catch (DataAccessException e) {
            output.println("A database operation failed. Please try again.");
        }
    }

    private static String formatMoney(BigDecimal amount) {
        return "$" + amount.setScale(2).toPlainString();
    }
}
