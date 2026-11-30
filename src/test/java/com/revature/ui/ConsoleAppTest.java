package com.revature.ui;

import com.revature.service.AccountService;
import com.revature.service.ActivityLogService;
import com.revature.service.AuthService;
import com.revature.service.CustomerService;
import com.revature.service.EmployeeService;
import com.revature.service.NoteService;
import com.revature.service.TransactionService;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleAppTest {

    @Test
    void invalidMainMenuChoiceShowsMessageAndAppCanExit() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ConsoleApp app = new ConsoleApp(
                new AuthService(null, null),
                new CustomerService(null),
                new AccountService(null),
                new TransactionService(null, null),
                new EmployeeService(null, null, null, null),
                new NoteService(null, null, null),
                new ActivityLogService(null),
                new BufferedReader(new StringReader("invalid\n0\n")),
                new PrintStream(output, true, StandardCharsets.UTF_8));

        app.run();

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Choose one of the listed options."));
        assertTrue(text.contains("Goodbye."));
    }
}
