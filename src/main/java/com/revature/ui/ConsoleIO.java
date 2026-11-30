package com.revature.ui;

import com.revature.exception.BankingException;
import com.revature.exception.DataAccessException;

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
import java.util.Locale;
import java.util.Objects;

/**
 * Shared console input, output, validation and user-facing error handling.
 */
public final class ConsoleIO {
    private final BufferedReader input;
    private final Console console;
    private final PrintStream output;
    private boolean inputEnded;

    public ConsoleIO() {
        this(new BufferedReader(new InputStreamReader(System.in)), System.console(), System.out);
    }

    public ConsoleIO(BufferedReader input, PrintStream output) {
        this(input, null, output);
    }

    private ConsoleIO(BufferedReader input, Console console, PrintStream output) {
        this.input = Objects.requireNonNull(input, "input");
        this.console = console;
        this.output = Objects.requireNonNull(output, "output");
    }

    public void print(String text) {
        output.print(text);
    }

    public void println() {
        output.println();
    }

    public void println(String text) {
        output.println(text);
    }

    public void printf(String format, Object... args) {
        output.printf(format, args);
    }

    /**
     * Displays a prompt and reads one line.
     *
     * @return the input line, or null when the input stream has ended
     */
    public String readLine(String prompt) {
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
            inputEnded = true;
        }
        return line;
    }

    /**
     * Reads a password without echo when a system console is available.
     *
     * <p>When input is redirected or no system console exists, reads from the configured input reader.
     *
     * @return the password, or null when the input stream has ended
     */
    public String readPassword(String prompt) {
        if (console == null) {
            return readLine(prompt);
        }
        char[] password = console.readPassword("%s", prompt);
        if (password == null) {
            inputEnded = true;
            return null;
        }
        try {
            return new String(password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public boolean isInputEnded() {
        return inputEnded;
    }

    /**
     * Re-prompts until a positive integer is entered or input ends.
     *
     * @return the parsed value, or null when the input stream has ended
     */
    public Integer readPositiveInt(String prompt) {
        while (!inputEnded) {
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
            println("Enter a whole number greater than zero.");
        }
        return null;
    }

    /**
     * Reads an optional positive integer; a blank line means no filter.
     *
     * @return the parsed value, or null for a blank line or end of input
     */
    public Integer readOptionalPositiveInt(String prompt) {
        while (!inputEnded) {
            String value = readLine(prompt);
            if (value == null || value.isBlank()) {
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
            println("Enter a whole number greater than zero, or leave blank.");
        }
        return null;
    }

    /**
     * Re-prompts until the input can be parsed as a decimal amount or input ends.
     *
     * @return the parsed amount, or null when the input stream has ended
     */
    public BigDecimal readAmount(String prompt) {
        while (!inputEnded) {
            String value = readLine(prompt);
            if (value == null) {
                return null;
            }
            try {
                return new BigDecimal(value.trim());
            } catch (NumberFormatException ignored) {
                println("Enter a valid amount, for example 25.00.");
            }
        }
        return null;
    }

    /**
     * Reads an enum value; a blank line means no filter.
     *
     * @return the selected value, or null for a blank line or end of input
     */
    public <E extends Enum<E>> E readOptionalEnum(String prompt, Class<E> enumType) {
        while (!inputEnded) {
            String value = readLine(prompt);
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                println("Valid options: " + Arrays.toString(enumType.getEnumConstants()));
            }
        }
        return null;
    }

    /**
     * Reads an ISO-8601 date; a blank line means no date filter.
     *
     * @return the date, or null for a blank line or end of input
     */
    public LocalDate readOptionalDate(String prompt) {
        while (!inputEnded) {
            String value = readLine(prompt);
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return LocalDate.parse(value.trim());
            } catch (DateTimeParseException ignored) {
                println("Enter a date in YYYY-MM-DD format.");
            }
        }
        return null;
    }

    /**
     * Runs a user operation and displays any error without ending the menu.
     */
    public void runSafely(Runnable action) {
        try {
            action.run();
        } catch (BankingException e) {
            println("Error: " + e.getMessage());
        } catch (DataAccessException e) {
            println("A database operation failed. Please try again.");
        } catch (RuntimeException e) {
            // Unexpected errors (such as missing configuration) must not close the app; the details stay hidden.
            println("Something went wrong. Please try again.");
        }
    }

    /**
     * Formats a monetary value with two decimal places.
     */
    public static String formatMoney(BigDecimal amount) {
        return "$" + amount.setScale(2).toPlainString();
    }
}
