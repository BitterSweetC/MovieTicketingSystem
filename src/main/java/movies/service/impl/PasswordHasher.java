package movies.service.impl;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordHasher {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int ITERATIONS = 600_000;

    String newSalt() {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    String hash(char[] password, String salt) {
        return "600000$" + derive(password, salt, ITERATIONS);
    }

    private String derive(char[] password, String salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(password, Base64.getDecoder().decode(salt), iterations, 256);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(key);
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Password hashing is unavailable.", error);
        } finally {
            spec.clearPassword();
        }
    }

    boolean matches(char[] password, String salt, String storedHash) {
        if (salt == null || salt.trim().isEmpty()
                || storedHash == null || storedHash.trim().isEmpty()) {
            return false;
        }
        // Unprefixed hashes come from the existing SQL seed file.
        try {
            boolean current = storedHash.startsWith("600000$");
            String expected = current ? storedHash.substring(7) : storedHash;
            int iterations = current ? ITERATIONS : 65_536;
            return MessageDigest.isEqual(Base64.getDecoder().decode(expected), Base64.getDecoder().decode(derive(password, salt, iterations)));
        } catch (IllegalArgumentException invalidEncoding) {
            return false;
        }
    }
}
