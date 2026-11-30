package com.revature.ui;

import com.revature.model.Customer;
import com.revature.model.LoggedInUser;
import com.revature.service.AccountService;
import com.revature.service.ActivityLogService;
import com.revature.service.AuthService;
import com.revature.service.CustomerService;
import com.revature.service.EmployeeService;
import com.revature.service.NoteService;
import com.revature.service.TransactionService;
import com.revature.ui.customer.CustomerMenu;
import com.revature.ui.employee.EmployeeMenu;

import java.io.BufferedReader;
import java.io.PrintStream;
import java.util.Objects;

/**
 * Handles application startup, registration, login and role-based menu routing.
 */
public class ConsoleApp {
    private final AuthService authService;
    private final ConsoleIO io;
    private final CustomerMenu customerMenu;
    private final EmployeeMenu employeeMenu;
    private boolean running = true;

    public ConsoleApp(AuthService authService, CustomerService customerService,
                      AccountService accountService, TransactionService transactionService,
                      EmployeeService employeeService, NoteService noteService,
                      ActivityLogService activityLogService) {
        this(authService, customerService, accountService, transactionService,
                employeeService, noteService, activityLogService, new ConsoleIO());
    }

    public ConsoleApp(AuthService authService, CustomerService customerService,
                      AccountService accountService, TransactionService transactionService,
                      EmployeeService employeeService, NoteService noteService,
                      ActivityLogService activityLogService, BufferedReader input, PrintStream output) {
        this(authService, customerService, accountService, transactionService, employeeService,
                noteService, activityLogService, new ConsoleIO(input, output));
    }

    private ConsoleApp(AuthService authService, CustomerService customerService,
                       AccountService accountService, TransactionService transactionService,
                       EmployeeService employeeService, NoteService noteService,
                       ActivityLogService activityLogService, ConsoleIO io) {
        this.authService = Objects.requireNonNull(authService, "authService");
        Objects.requireNonNull(customerService, "customerService");
        this.io = Objects.requireNonNull(io, "io");
        this.customerMenu = new CustomerMenu(io, accountService, transactionService, customerService);
        this.employeeMenu = new EmployeeMenu(io, customerService, transactionService,
                employeeService, noteService, activityLogService);
    }

    /**
     * Runs the main menu until the user exits or input ends.
     */
    public void run() {
        while (running && !io.isInputEnded()) {
            io.println();
            io.println("=== Banking App ===");
            io.println("1. Customer login");
            io.println("2. Employee login");
            io.println("3. Register as a customer");
            io.println("0. Exit");
            String choice = io.readLine("Choose an option: ");
            io.println();
            if (choice == null) {
                break;
            }
            switch (choice.trim()) {
                case "1" -> login(false);
                case "2" -> login(true);
                case "3" -> register();
                case "0" -> running = false;
                default -> io.println("Choose one of the listed options.");
            }
        }
        io.println("Goodbye.");
    }

    private void login(boolean employee) {
        String username = io.readLine("Username: ");
        if (username == null) {
            return;
        }
        String password = io.readPassword("Password: ");
        if (password == null) {
            return;
        }

        io.runSafely(() -> {
            LoggedInUser user = employee
                    ? authService.loginEmployee(username, password)
                    : authService.loginCustomer(username, password);
            if (employee) {
                employeeMenu.run(user);
            } else {
                customerMenu.run(user);
            }
        });
    }

    private void register() {
        io.println();
        io.println("=== Customer registration ===");
        String username = io.readLine("Username: ");
        String password = io.readPassword("Password: ");
        String confirmation = io.readPassword("Confirm password: ");
        String firstName = io.readLine("First name: ");
        String lastName = io.readLine("Last name: ");
        String email = io.readLine("Email: ");
        String phone = io.readLine("Phone (optional): ");
        io.println();
        if (io.isInputEnded() || username == null || password == null || confirmation == null
                || firstName == null || lastName == null || email == null || phone == null) {
            return;
        }
        if (!password.equals(confirmation)) {
            io.println("The passwords did not match.");
            return;
        }

        io.runSafely(() -> {
            Customer customer = authService.register(username, password, firstName, lastName, email, phone);
            io.println("Registration complete. Your customer ID is " + customer.getCustomerId() + ".");
        });
    }
}
