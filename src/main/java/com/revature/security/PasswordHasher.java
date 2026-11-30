package com.revature.security;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Hashes and verifies passwords using salted PBKDF2-HMAC-SHA256.
 */
public final class PasswordHasher {
    private static final String FORMAT = "pbkdf2-sha256";
    private static final int ITERATIONS = 600_000;
    private static final int MIN_VERIFY_ITERATIONS = 100_000;
    private static final int MAX_VERIFY_ITERATIONS = 2_000_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int KEY_BYTES = KEY_BITS / Byte.SIZE;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /**
     * Creates a password hash containing the algorithm version, work factor, salt and derived key.
     *
     * @throws IllegalArgumentException if the password is null or empty
     */
    public static String hash(String password) {
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password must not be null or empty.");
        }

        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] derivedKey = deriveKey(password.toCharArray(), salt, ITERATIONS);
        try {
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            return FORMAT + "$" + ITERATIONS + "$"
                    + encoder.encodeToString(salt) + "$"
                    + encoder.encodeToString(derivedKey);
        } finally {
            Arrays.fill(derivedKey, (byte) 0);
        }
    }

    /**
     * Checks a password against a stored hash without exposing whether its components are malformed.
     *
     * @return true only when the password matches a valid supported hash
     */
    public static boolean verify(String password, String encodedHash) {
        if (password == null || password.isEmpty()
                || encodedHash == null || encodedHash.length() > 128) {
            return false;
        }

        String[] parts = encodedHash.split("\\$", -1);
        if (parts.length != 4 || !FORMAT.equals(parts[0])) {
            return false;
        }

        int iterations;
        byte[] salt;
        byte[] expectedKey;
        try {
            iterations = Integer.parseInt(parts[1]);
            salt = Base64.getUrlDecoder().decode(parts[2]);
            expectedKey = Base64.getUrlDecoder().decode(parts[3]);
        } catch (IllegalArgumentException e) {
            return false;
        }

        if (iterations < MIN_VERIFY_ITERATIONS || iterations > MAX_VERIFY_ITERATIONS
                || salt.length != SALT_BYTES || expectedKey.length != KEY_BYTES) {
            return false;
        }

        byte[] actualKey = deriveKey(password.toCharArray(), salt, iterations);
        try {
            return MessageDigest.isEqual(expectedKey, actualKey);
        } finally {
            Arrays.fill(actualKey, (byte) 0);
        }
    }

    private static byte[] deriveKey(char[] password, byte[] salt, int iterations) {
        PBEKeySpec keySpec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
        try {
            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return keyFactory.generateSecret(keySpec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2-HMAC-SHA256 is unavailable.", e);
        } finally {
            keySpec.clearPassword();
            Arrays.fill(password, '\0');
        }
    }
}
