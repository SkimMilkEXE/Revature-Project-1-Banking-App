package com.revature.ui.employee;

import com.revature.model.Customer;
import com.revature.model.LoggedInUser;
import com.revature.service.CustomerService;
import com.revature.ui.ConsoleIO;

import java.util.List;
import java.util.Objects;

/**
 * Console workflows available to an authenticated employee.
 */
public final class EmployeeMenu {
    private final ConsoleIO io;
    private final CustomerService customerService;

    public EmployeeMenu(ConsoleIO io, CustomerService customerService) {
        this.io = Objects.requireNonNull(io, "io");
        this.customerService = Objects.requireNonNull(customerService, "customerService");
    }

    /**
     * Displays the employee menu until logout or end of input.
     */
    public void run(LoggedInUser user) {
        while (!io.isInputEnded()) {
            io.println();
            io.println("=== Employee menu ===");
            io.println("1. Search customers");
            io.println("0. Log out");
            String choice = io.readLine("Choose an option: ");
            io.println();
            if (choice == null) {
                return;
            }
            switch (choice.trim()) {
                case "1" -> searchCustomers(user);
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
            List<Customer> customers = customerService.searchCustomers(user, search);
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
}
