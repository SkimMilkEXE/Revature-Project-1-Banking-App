package com.revature.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Keeps sql/test_data.sql loginable: every seed user's hash must match the password its comment documents.
 */
class SeedDataPasswordsTest {

    private static final Set<String> EMPLOYEES = Set.of("mlee", "rkhan");
    private static final Pattern USER_ROW = Pattern.compile("\\('(\\w+)',\\s*'(pbkdf2-sha256\\$[^']+)'");

    @Test
    void everySeedUserCanLogInWithTheDocumentedPassword() throws IOException {
        // Maven runs tests from the project root.
        String sql = Files.readString(Path.of("sql", "test_data.sql"));
        Matcher row = USER_ROW.matcher(sql);

        int users = 0;
        while (row.find()) {
            String username = row.group(1);
            String password = EMPLOYEES.contains(username) ? "Employee123!" : "Customer123!";
            assertTrue(PasswordHasher.verify(password, row.group(2)), "Seed password does not match for " + username);
            users++;
        }
        assertEquals(7, users, "Expected 5 customers and 2 employees with hashed passwords");
    }
}
