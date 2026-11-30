package com.revature.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    @Test
    void hashesUseUniqueSaltsAndVerifyOnlyTheOriginalPassword() {
        String password = "a secure example password";
        String firstHash = PasswordHasher.hash(password);
        String secondHash = PasswordHasher.hash(password);

        assertNotEquals(firstHash, secondHash);
        assertTrue(PasswordHasher.verify(password, firstHash));
        assertTrue(PasswordHasher.verify(password, secondHash));
        assertFalse(PasswordHasher.verify("a different password", firstHash));
    }

    @Test
    void rejectsMalformedHashesAndEmptyVerificationInputs() {
        assertFalse(PasswordHasher.verify("password", "not-a-password-hash"));
        assertFalse(PasswordHasher.verify("", PasswordHasher.hash("password")));
        assertFalse(PasswordHasher.verify("password", null));
    }

    @Test
    void rejectsNullOrEmptyPasswordsWhenHashing() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(""));
    }
}
