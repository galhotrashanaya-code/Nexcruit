package auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Utility class for secure password hashing and verification using Core Java SHA-256 with random salt.
 * Uses StringBuilder for hexadecimal encoding.
 */
public final class PasswordHasher {

    public static final String HASH_PREFIX = "SHA256$";
    private static final int SALT_BYTES = 16;

    private PasswordHasher() {
    }

    /**
     * Checks whether a stored password string is already in the hashed format.
     */
    public static boolean isHashed(String value) {
        return value != null && value.startsWith(HASH_PREFIX);
    }

    /**
     * Generates a random salt and computes a SHA-256 hash in the format:
     * SHA256$<saltHex>$<hashHex>
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null) {
            throw new IllegalArgumentException("Password cannot be null.");
        }
        if (isHashed(plainPassword)) {
            return plainPassword;
        }

        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        String saltHex = bytesToHex(salt);
        String hashHex = sha256Hex(saltHex + ":" + plainPassword);

        StringBuilder formatted = new StringBuilder();
        formatted.append(HASH_PREFIX).append(saltHex).append("$").append(hashHex);
        return formatted.toString();
    }

    /**
     * Verifies a plaintext password attempt against a stored hash (or legacy plaintext value).
     */
    public static boolean verifyPassword(String inputPassword, String storedPassword) {
        if (inputPassword == null || storedPassword == null) {
            return false;
        }

        if (!isHashed(storedPassword)) {
            // Backward compatibility for legacy serialized User objects before hashing was added
            return storedPassword.equals(inputPassword);
        }

        String[] parts = storedPassword.split("\\$");
        if (parts.length != 3) {
            return false;
        }

        String saltHex = parts[1];
        String expectedHashHex = parts[2];
        String actualHashHex = sha256Hex(saltHex + ":" + inputPassword);

        return MessageDigest.isEqual(
                expectedHashHex.getBytes(StandardCharsets.UTF_8),
                actualHashHex.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available in JVM.", e);
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder(bytes.length * 2);
        for (int i = 0; i < bytes.length; i++) {
            String h = Integer.toHexString(0xff & bytes[i]);
            if (h.length() == 1) {
                hex.append('0');
            }
            hex.append(h);
        }
        return hex.toString();
    }
}
