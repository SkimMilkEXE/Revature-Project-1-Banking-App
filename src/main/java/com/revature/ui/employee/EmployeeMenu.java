package com.revature.ui.employee;

import com.revature.model.Account;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.ActivityAction;
import com.revature.model.ActivityLogEntry;
import com.revature.model.ActivityLogFilter;
import com.revature.model.FlagStatus;
import com.revature.model.LoggedInUser;
import com.revature.model.NoteCategory;
import com.revature.model.Transaction;
import com.revature.service.ActivityLogService;
import com.revature.service.CustomerService;
import com.revature.service.EmployeeService;
import com.revature.service.NoteService;
import com.revature.service.OperationResult;
import com.revature.service.TransactionService;
import com.revature.ui.ConsoleIO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Console workflows available to an authenticated employee.
 */
public final class EmployeeMenu {
    private final ConsoleIO io;
    private final CustomerService customerService;
    private final TransactionService transactionService;
    private final EmployeeService employeeService;
    private final NoteService noteService;
    private final ActivityLogService activityLogService;

    public EmployeeMenu(ConsoleIO io, CustomerService customerService, TransactionService transactionService,
                        EmployeeService employeeService,
                        NoteService noteService, ActivityLogService activityLogService) {
        this.io = Objects.requireNonNull(io, "io");
        this.customerService = Objects.requireNonNull(customerService, "customerService");
        this.transactionService = Objects.requireNonNull(transactionService, "transactionService");
        this.employeeService = Objects.requireNonNull(employeeService, "employeeService");
        this.noteService = Objects.requireNonNull(noteService, "noteService");
        this.activityLogService = Objects.requireNonNull(activityLogService, "activityLogService");
    }

    /**
     * Displays the employee menu until logout or end of input.
     */
    public void run(LoggedInUser user) {
        while (!io.isInputEnded()) {
            io.println();
            io.println("=== Employee menu ===");
            io.println("1. Search customers");
            io.println("2. View customer accounts and transaction history");
            io.println("3. Wire transfer");
            io.println("4. Freeze account");
            io.println("5. Unfreeze account");
            io.println("6. Add account note");
            io.println("7. Flag suspicious activity");
            io.println("8. View account notes");
            io.println("9. Search notes");
            io.println("10. List accounts with open flags");
            io.println("11. Resolve suspicious-activity flag");
            io.println("12. View account activity log");
            io.println("13. Search activity logs");
            io.println("0. Log out");
            String choice = io.readLine("Choose an option: ");
            io.println();
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1" -> searchCustomers(user);
                case "2" -> viewCustomerAccounts(user);
                case "3" -> wireTransfer(user);
                case "4" -> freezeAccount(user);
                case "5" -> unfreezeAccount(user);
                case "6" -> addNote(user);
                case "7" -> flagSuspiciousActivity(user);
                case "8" -> viewNotes(user);
                case "9" -> searchNotes(user);
                case "10" -> listAccountsWithOpenFlags(user);
                case "11" -> resolveFlag(user);
                case "12" -> viewAccountActivity(user);
                case "13" -> searchActivityLogs(user);
                case "0" -> {
                    return;
                }
                default -> io.println("Choose one of the listed options.");
            }
        }
    }

    private void searchCustomers(LoggedInUser user) {
        String search = io.readLine("Search by username or name: ");
        if (search == null) {
            return;
        }
        io.runSafely(() -> {
            var customers = customerService.searchCustomers(user, search);
            if (customers.isEmpty()) {
                io.println("No customers found.");
                return;
            }
            customers.forEach(customer -> io.printf(
                    "ID %d | %s %s | %s | %s%n",
                    customer.getCustomerId(), customer.getFirstName(), customer.getLastName(),
                    customer.getUsername(), customer.getEmail()));
        });
    }

    private void viewCustomerAccounts(LoggedInUser user) {
        Integer customerId = io.readPositiveInt("Customer ID: ");
        if (customerId == null) {
            return;
        }
        io.runSafely(() -> {
            OperationResult<List<Account>> result = employeeService.viewCustomerAccounts(user, customerId);
            showWarning(result);
            List<Account> accounts = result.value();
            if (accounts.isEmpty()) {
                io.println("This customer has no accounts.");
                return;
            }
            showAccounts(accounts);

            Integer accountId = io.readOptionalPositiveInt(
                    "Account ID for transaction history (blank to return): ");
            if (accountId == null || io.isInputEnded()) {
                return;
            }
            if (accounts.stream().noneMatch(account -> account.getAccountId() == accountId)) {
                io.println("Choose an account from this customer's list.");
                return;
            }
            showHistory(user, accountId);
        });
    }

    private void wireTransfer(LoggedInUser user) {
        Integer fromAccountId = io.readPositiveInt("From account ID: ");
        Integer toAccountId = io.readPositiveInt("To account ID: ");
        BigDecimal amount = io.readAmount("Wire amount: ");
        String note = io.readLine("Reason for the wire and who requested it: ");
        if (io.isInputEnded() || fromAccountId == null || toAccountId == null
                || amount == null || note == null) {
            return;
        }
        io.runSafely(() -> {
            OperationResult<Transaction> result = employeeService.wireTransfer(
                    user, fromAccountId, toAccountId, amount, note);
            io.println("Wire transfer completed.");
            showTransaction(result.value());
            showWarning(result);
        });
    }

    private void freezeAccount(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID to freeze: ");
        String reason = io.readLine("Reason for freezing the account: ");
        if (io.isInputEnded() || accountId == null || reason == null) {
            return;
        }
        io.runSafely(() -> {
            OperationResult<Account> result = employeeService.freezeAccount(user, accountId, reason);
            io.println("Account " + result.value().getAccountId() + " frozen.");
            showWarning(result);
        });
    }

    private void unfreezeAccount(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID to unfreeze: ");
        String outcome = io.readLine("Review outcome: ");
        if (io.isInputEnded() || accountId == null || outcome == null) {
            return;
        }
        io.runSafely(() -> {
            OperationResult<Account> result = employeeService.unfreezeAccount(user, accountId, outcome);
            io.println("Account " + result.value().getAccountId() + " unfrozen.");
            showWarning(result);
        });
    }

    private void addNote(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        NoteCategory category = io.readOptionalEnum("Note category " + Arrays.toString(NoteCategory.values())
                + ": ", NoteCategory.class);
        String text = io.readLine("Note: ");
        Integer transactionId = io.readOptionalPositiveInt("Related transaction ID (optional): ");
        String tagsText = io.readLine("Tags separated by commas (optional): ");
        if (io.isInputEnded() || accountId == null || text == null || tagsText == null) {
            return;
        }
        if (category == null) {
            io.println("Choose a note category.");
            return;
        }
        List<String> tags = Arrays.stream(tagsText.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isEmpty())
                .distinct()
                .toList();
        io.runSafely(() -> {
            AccountNote note = noteService.addNote(user, accountId, category, text, transactionId, tags);
            io.println("Note saved with ID " + note.getId() + ".");
        });
    }

    private void flagSuspiciousActivity(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        String text = io.readLine("Suspicious activity note: ");
        Integer transactionId = io.readOptionalPositiveInt("Related transaction ID (optional): ");
        if (io.isInputEnded() || accountId == null || text == null) {
            return;
        }
        io.runSafely(() -> {
            AccountNote note = noteService.flagSuspicious(user, accountId, text, transactionId);
            io.println("Suspicious activity flagged with note ID " + note.getId() + ".");
        });
    }

    private void viewNotes(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        if (accountId == null) {
            return;
        }
        io.runSafely(() -> showNotes(noteService.getNotes(user, accountId)));
    }

    private void searchNotes(LoggedInUser user) {
        AccountNoteFilter filter = new AccountNoteFilter();
        filter.setAccountId(io.readOptionalPositiveInt("Account ID (optional): "));
        filter.setCategory(io.readOptionalEnum("Category (optional): ", NoteCategory.class));
        filter.setEmployeeId(io.readOptionalPositiveInt("Author employee ID (optional): "));
        LocalDate from = io.readOptionalDate("From date YYYY-MM-DD (optional): ");
        LocalDate to = io.readOptionalDate("To date YYYY-MM-DD (optional): ");
        if (io.isInputEnded()) {
            return;
        }
        filter.setFrom(atStartOfDay(from));
        filter.setTo(atEndOfDay(to));
        io.runSafely(() -> showNotes(noteService.searchNotes(user, filter)));
    }

    private void listAccountsWithOpenFlags(LoggedInUser user) {
        io.runSafely(() -> {
            List<Integer> accountIds = noteService.getAccountsWithOpenFlags(user);
            if (accountIds.isEmpty()) {
                io.println("There are no accounts with open suspicious-activity flags.");
                return;
            }
            io.println("Accounts with open flags: " + accountIds);
        });
    }

    private void resolveFlag(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        if (accountId == null) {
            return;
        }
        io.runSafely(() -> {
            List<AccountNote> notes = noteService.getNotes(user, accountId).stream()
                    .filter(note -> note.getFlagStatus() == FlagStatus.OPEN)
                    .toList();
            if (notes.isEmpty()) {
                io.println("This account has no open suspicious-activity flags.");
                return;
            }
            showNotes(notes);
            String noteId = io.readLine("Note ID to resolve: ");
            String resolution = io.readLine("Resolution explanation: ");
            if (noteId == null || resolution == null) {
                return;
            }
            noteService.resolveFlag(user, accountId, noteId.trim(), resolution);
            io.println("Suspicious-activity flag resolved.");
        });
    }

    private void viewAccountActivity(LoggedInUser user) {
        Integer accountId = io.readPositiveInt("Account ID: ");
        if (accountId == null) {
            return;
        }
        io.runSafely(() -> showActivityLogs(activityLogService.getAccountLog(user, accountId)));
    }

    private void searchActivityLogs(LoggedInUser user) {
        ActivityLogFilter filter = new ActivityLogFilter();
        filter.setAccountId(io.readOptionalPositiveInt("Account ID (optional): "));
        filter.setCustomerId(io.readOptionalPositiveInt("Customer ID (optional): "));
        filter.setEmployeeId(io.readOptionalPositiveInt("Employee ID (optional): "));
        ActivityAction action = io.readOptionalEnum("Action type (optional): ", ActivityAction.class);
        if (action != null) {
            filter.setActionType(action.name());
        }
        LocalDate from = io.readOptionalDate("From date YYYY-MM-DD (optional): ");
        LocalDate to = io.readOptionalDate("To date YYYY-MM-DD (optional): ");
        if (io.isInputEnded()) {
            return;
        }
        filter.setFrom(atStartOfDay(from));
        filter.setTo(atEndOfDay(to));
        io.runSafely(() -> showActivityLogs(activityLogService.searchLogs(user, filter)));
    }

    private void showHistory(LoggedInUser user, int accountId) {
        io.runSafely(() -> {
            List<Transaction> transactions = transactionService.getHistory(user, accountId, null, null, null);
            if (transactions.isEmpty()) {
                io.println("No transactions found.");
                return;
            }
            transactions.forEach(this::showTransaction);
        });
    }

    private void showAccounts(List<Account> accounts) {
        accounts.forEach(account -> io.printf("ID %d | %s | %s | %s%n",
                account.getAccountId(), account.getAccountType(),
                ConsoleIO.formatMoney(account.getBalance()), account.getStatus()));
    }

    private void showNotes(List<AccountNote> notes) {
        if (notes.isEmpty()) {
            io.println("No notes found.");
            return;
        }
        for (AccountNote note : notes) {
            io.printf("ID %s | %s | employee %d | %s | %s%n",
                    note.getId(), note.getCategory(), note.getEmployeeId(), note.getCreatedAt(),
                    note.getFlagStatus() == null ? "" : note.getFlagStatus());
            io.println("  " + note.getNote());
            if (note.getTransactionId() != null) {
                io.println("  Transaction: " + note.getTransactionId());
            }
            if (note.getTags() != null && !note.getTags().isEmpty()) {
                io.println("  Tags: " + String.join(", ", note.getTags()));
            }
            if (note.getResolution() != null) {
                io.println("  Resolved " + note.getResolution().getResolvedAt()
                        + " by employee " + note.getResolution().getResolvedByEmployeeId()
                        + ": " + note.getResolution().getResolutionNote());
            }
        }
    }

    private void showActivityLogs(List<ActivityLogEntry> entries) {
        if (entries.isEmpty()) {
            io.println("No activity logs found.");
            return;
        }
        entries.forEach(entry -> io.printf(
                "%s | employee %d | %s | account %s | customer %s | %s%n",
                entry.getTimestamp(), entry.getEmployeeId(), entry.getActionType(),
                displayOptional(entry.getAccountId()), displayOptional(entry.getCustomerId()),
                entry.getDetails()));
    }

    private void showTransaction(Transaction transaction) {
        io.printf("Transaction %d | %s | %s | balance after: %s | %s%n",
                transaction.getTransactionId(), transaction.getTransactionType(),
                ConsoleIO.formatMoney(transaction.getAmount()),
                ConsoleIO.formatMoney(transaction.getBalanceAfter()), transaction.getCreatedAt());
    }

    private void showWarning(OperationResult<?> result) {
        if (result.hasWarning()) {
            io.println("Warning: " + result.warning());
        }
    }

    // Dates are typed in the employee's local time zone, so a day means their day, not a UTC day.
    private static OffsetDateTime atStartOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static OffsetDateTime atEndOfDay(LocalDate date) {
        return date == null ? null : date.atTime(LocalTime.MAX).atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static String displayOptional(Object value) {
        return value == null ? "-" : value.toString();
    }
}
