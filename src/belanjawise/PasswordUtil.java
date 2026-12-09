package belanjawise;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Turns passwords into hashes so plain passwords are never saved. (Task 2, Person A)
 *
 * New passwords are stored as salted PBKDF2 ("pbkdf2$iterations$saltHex$hashHex"): every password has
 * its own random salt and the hash is slow on purpose, so a stolen users.txt cannot be reversed with
 * a precomputed table. Older plain SHA-256 hashes still check, and are replaced at the next login.
 */
public final class PasswordUtil {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    /** PBKDF2 rounds: slow enough to make guessing costly, fast enough for one login (about 0.1 s). */
    static final int ITERATIONS = 100000;

    private static final String PREFIX = "pbkdf2$";
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /** A new salted PBKDF2 hash of the password, as "pbkdf2$iterations$saltHex$hashHex". */
    public static String hashSecure(String plain) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return PREFIX + ITERATIONS + "$" + hex(salt) + "$" + hex(pbkdf2(plain, salt, ITERATIONS));
    }

    /** True when the password matches the stored hash, salted PBKDF2 or an older SHA-256 hash. */
    public static boolean verify(String plain, String stored) {
        if (plain == null || stored == null) {
            return false;
        }
        if (!stored.startsWith(PREFIX)) {
            return constantTimeEquals(hash(plain), stored);
        }
        String[] parts = stored.split("\\$");
        if (parts.length != 4) {
            return false;
        }
        try {
            int iterations = Integer.parseInt(parts[1]);
            byte[] salt = unhex(parts[2]);
            return constantTimeEquals(hex(pbkdf2(plain, salt, iterations)), parts[3]);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** True when the stored hash is an older SHA-256 one that should be replaced with hashSecure(). */
    public static boolean needsUpgrade(String stored) {
        return stored == null || !stored.startsWith(PREFIX);
    }

    private static byte[] pbkdf2(String plain, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(plain.toCharArray(), salt, iterations, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            // Every Java 8+ installation has PBKDF2WithHmacSHA256, so this cannot happen.
            throw new IllegalStateException("PBKDF2 is not available", e);
        }
    }

    /** Compares two strings in time that does not depend on where they differ. */
    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    private static String hex(byte[] bytes) {
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            out[i * 2] = HEX[(bytes[i] >> 4) & 0xF];
            out[i * 2 + 1] = HEX[bytes[i] & 0xF];
        }
        return new String(out);
    }

    private static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    /** SHA-256 of the password as 64 lower-case hex characters (the older format; new passwords use hashSecure). */
    public static String hash(String plain) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(plain.getBytes(StandardCharsets.UTF_8));
            char[] out = new char[bytes.length * 2];
            for (int i = 0; i < bytes.length; i++) {
                out[i * 2] = HEX[(bytes[i] >> 4) & 0xF];
                out[i * 2 + 1] = HEX[bytes[i] & 0xF];
            }
            return new String(out);
        } catch (NoSuchAlgorithmException e) {
            // Every Java installation must support SHA-256, so this cannot happen.
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
