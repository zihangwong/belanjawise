package belanjawise;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Turns passwords into SHA-256 hashes so plain passwords are never saved. (Task 2, Person A) */
public final class PasswordUtil {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtil() {
    }

    /** SHA-256 of the password as 64 lower-case hex characters. */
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
