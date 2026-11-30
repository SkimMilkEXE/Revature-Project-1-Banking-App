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

    public void runSafely(Runnable action) {
        try {
            action.run();
        } catch (BankingException e) {
            println("Error: " + e.getMessage());
        } catch (DataAccessException e) {
            println("A database operation failed. Please try again.");
        }
    }

    public static String formatMoney(BigDecimal amount) {
        return "$" + amount.setScale(2).toPlainString();
    }
}
