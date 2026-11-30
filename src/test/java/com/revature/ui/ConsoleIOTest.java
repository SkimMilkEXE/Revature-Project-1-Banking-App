package com.revature.ui;

import com.revature.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleIOTest {

    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final ConsoleIO io = new ConsoleIO(new BufferedReader(new StringReader("")),
            new PrintStream(output, true, StandardCharsets.UTF_8));

    @Test
    void bankingErrorsShowTheirMessage() {
        io.runSafely(() -> {
            throw new ValidationException("Amount must be greater than zero.");
        });

        assertTrue(output.toString(StandardCharsets.UTF_8).contains("Error: Amount must be greater than zero."));
    }

    @Test
    void unexpectedErrorsDoNotCloseTheAppOrShowDetails() {
        assertDoesNotThrow(() -> io.runSafely(() -> {
            throw new IllegalStateException("application.properties not found");
        }));

        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Something went wrong. Please try again."));
        assertTrue(!text.contains("application.properties"));
    }
}
