package utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Utility class for secure SHA-256 password hashing.
 * Never stores or displays plain-text passwords in database or reports.
 * Concepts used:
 * - Static Methods
 * - StringBuilder for hexadecimal conversion
 * - MessageDigest (Standard Java Security)
 */
public final class PasswordHasher {

    private PasswordHasher() {
    }

    /**
     * Converts a plain-text password into a 64-character SHA-256 hex hash.
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedHash = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedHash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Verifies a plain-text password against a stored password or SHA-256 hash.
     * Supports both hashed passwords (64 hex chars) and legacy Evaluation-1 data files.
     */
    public static boolean verifyPassword(String inputPassword, String storedValue) {
        if (inputPassword == null || storedValue == null) {
            return false;
        }
        if (isHashed(storedValue)) {
            return hashPassword(inputPassword).equalsIgnoreCase(storedValue);
        }
        return storedValue.equals(inputPassword);
    }

    /**
     * Checks if a stored password string is already a SHA-256 hex digest.
     */
    public static boolean isHashed(String value) {
        if (value == null || value.length() != 64) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean hexChar = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hexChar) {
                return false;
            }
        }
        return true;
    }
}
