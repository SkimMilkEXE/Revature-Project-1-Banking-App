package com.revature.ui.customer;

import com.revature.model.Account;
import com.revature.model.AccountType;
import com.revature.model.LoggedInUser;
import com.revature.model.Transaction;
import com.revature.model.TransactionType;
import com.revature.service.AccountService;
import com.revature.service.CustomerService;
import com.revature.service.TransactionService;
import com.revature.ui.ConsoleIO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Console workflows for a customer's accounts, transactions and profile.
 */
public final class CustomerMenu {
    private final ConsoleIO io;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final CustomerService customerService;

    public CustomerMenu(ConsoleIO io, AccountService accountService,
                       TransactionService transactionService, CustomerService customerService) {
        this.io = Objects.requireNonNull(io, "io");
        this.accountService = Objects.requireNonNull(accountService, "accountService");
        this.transactionService = Objects.requireNonNull(transactionService, "transactionService");
        this.customerService = Objects.requireNonNull(customerService, "customerService");
    }

    /**
     * Displays the customer menu until logout or end of input.
     */
    public void run(LoggedInUser user) {
        while (!io.isInputEnded()) {
            io.println();
            io.println("=== Customer menu ===");
            io.println("1. View my accounts");
            io.println("2. Open a checking account");
            io.println("3. Open a savings account");
            io.println("4. Deposit");
            io.println("5. Withdraw");
            io.println("6. Transfer");
            io.println("7. Transaction history");
            io.println("8. Update profile");
            io.println("9. Change password");
            io.println("10. Close account");
            io.println("0. Log out");
            String choice = io.readLine("Choose an option: ");
            io.println();
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1" -> io.runSafely(() -> showAccounts(accountService.getMyAccounts(user)));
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
                default -> io.println("Choose one of the listed options.");
            }
        }
    }

    private void openAccount(LoggedInUser user, AccountType type) {
        io.runSafely(() -> {
            Account account = accountService.openAccount(user, type);
            io.println(type + " account opened. Account ID: " + account.getAccountId());
        });
    }

    private void makeDeposit(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        BigDecimal amount = io.readAmount("Deposit amount: ");
        if (accountId == null || amount == null) {
            return;
        }
        io.runSafely(() -> showTransaction(transactionService.deposit(user, accountId, amount)));
    }

    private void makeWithdrawal(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        BigDecimal amount = io.readAmount("Withdrawal amount: ");
        if (accountId == null || amount == null) {
            return;
        }
        io.runSafely(() -> showTransaction(transactionService.withdraw(user, accountId, amount)));
    }

    private void makeTransfer(LoggedInUser user) {
        Integer fromAccountId = io.readPositiveInt("From account ID: ");
        Integer toAccountId = io.readPositiveInt("To account ID: ");
        BigDecimal amount = io.readAmount("Transfer amount: ");
        if (fromAccountId == null || toAccountId == null || amount == null) {
            return;
        }
        io.runSafely(() -> showTransaction(
                transactionService.transfer(user, fromAccountId, toAccountId, amount)));
    }

    private void showHistory(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        if (accountId == null) {
            return;
        }
        TransactionType type = io.readOptionalEnum(
                "Transaction type (blank for all): ", TransactionType.class);
        if (io.isInputEnded()) {
            return;
        }
        LocalDate from = io.readOptionalDate("From date YYYY-MM-DD (blank for none): ");
        LocalDate to = io.readOptionalDate("To date YYYY-MM-DD (blank for none): ");
        if (io.isInputEnded()) {
            return;
        }
        io.runSafely(() -> {
            List<Transaction> transactions = transactionService.getHistory(user, accountId, type, from, to);
            if (transactions.isEmpty()) {
                io.println("No transactions found.");
                return;
            }
            transactions.forEach(this::showTransaction);
        });
    }

    private void updateProfile(LoggedInUser user) {
        io.println("Enter your updated profile information.");
        String firstName = io.readLine("First name: ");
        String lastName = io.readLine("Last name: ");
        String email = io.readLine("Email: ");
        String phone = io.readLine("Phone (optional): ");
        if (io.isInputEnded()) {
            return;
        }
        io.runSafely(() -> {
            customerService.updateProfile(user, firstName, lastName, email, phone);
            io.println("Profile updated.");
        });
    }

    private void changePassword(LoggedInUser user) {
        String currentPassword = io.readPassword("Current password: ");
        String newPassword = io.readPassword("New password: ");
        String confirmation = io.readPassword("Confirm new password: ");
        if (currentPassword == null || newPassword == null || confirmation == null) {
            return;
        }
        if (!newPassword.equals(confirmation)) {
            io.println("The passwords did not match.");
            return;
        }
        io.runSafely(() -> {
            customerService.changePassword(user, currentPassword, newPassword);
            io.println("Password changed.");
        });
    }

    private void closeAccount(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID to close: ");
        if (accountId == null) {
            return;
        }
        io.runSafely(() -> {
            accountService.closeAccount(user, accountId);
            io.println("Account " + accountId + " closed.");
        });
    }

    private void showAccounts(List<Account> accounts) {
        if (accounts.isEmpty()) {
            io.println("You don't have any accounts yet.");
            return;
        }
        accounts.forEach(account -> io.printf(
                "ID %d | %s | %s | %s%n", account.getAccountId(), account.getAccountType(),
                ConsoleIO.formatMoney(account.getBalance()), account.getStatus()));
    }

    private void showTransaction(Transaction transaction) {
        io.printf("Transaction %d | %s | %s | balance after: %s | %s%n",
                transaction.getTransactionId(), transaction.getTransactionType(),
                ConsoleIO.formatMoney(transaction.getAmount()),
                ConsoleIO.formatMoney(transaction.getBalanceAfter()), transaction.getCreatedAt());
    }
}
