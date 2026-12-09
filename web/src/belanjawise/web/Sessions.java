package belanjawise.web;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * Who is logged in in which browser: a random token (kept in a cookie for 30 days) per login, plus a
 * one-time message ("flash") shown on the next page. Plain arrays that double when full.
 *
 * Logins are saved to sessions.txt (and so to Supabase, through WebLedger), so a server restart or a
 * sleeping free server doesn't log everyone out. Only a SHA-256 hash of each token is saved: someone
 * who reads the file still can't use it to log in. Flash messages stay in memory only.
 */
public class Sessions {

    /** How long a login lasts. */
    public static final long LIFETIME_SECONDS = 30L * 24 * 60 * 60;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final File file;
    private final Runnable onChange;
    private String[] hashes = new String[100];
    private String[] usernames = new String[100];
    private long[] created = new long[100];
    private String[] flashes = new String[100];
    private int count = 0;

    /** Logins kept in memory only (lost when the server stops). */
    public Sessions() {
        this(null, null);
    }

    /**
     * Logins kept in a file, loaded now and saved after every change.
     *
     * @param file     e.g. data/sessions.txt
     * @param onChange run after every save (uploads the file to Supabase), or null
     */
    public Sessions(File file, Runnable onChange) {
        this.file = file;
        this.onChange = onChange;
        load();
    }

    /** Starts a session for this user and returns its new token (for the cookie). */
    public synchronized String start(String username) {
        String token = newToken();
        grow();
        hashes[count] = hash(token);
        usernames[count] = username;
        created[count] = nowSeconds();
        flashes[count] = null;
        count++;
        save();
        return token;
    }

    /** The username for this token, or null when the token is unknown or expired. */
    public synchronized String user(String token) {
        int i = indexOf(token);
        if (i < 0) {
            return null;
        }
        if (expired(i)) {
            remove(i);
            save();
            return null;
        }
        return usernames[i];
    }

    /** Ends the session (log out). */
    public synchronized void end(String token) {
        int i = indexOf(token);
        if (i >= 0) {
            remove(i);
            save();
        }
    }

    /** Ends every session of a user (for example after the account is deleted). */
    public synchronized void endAllFor(String username) {
        boolean changed = false;
        for (int i = count - 1; i >= 0; i--) {
            if (usernames[i].equals(username)) {
                remove(i);
                changed = true;
            }
        }
        if (changed) {
            save();
        }
    }

    /** Remembers a message to show once on the next page. */
    public synchronized void flash(String token, String message) {
        int i = indexOf(token);
        if (i >= 0) {
            flashes[i] = message;
        }
    }

    /** The waiting message (then forgets it), or null. */
    public synchronized String takeFlash(String token) {
        int i = indexOf(token);
        if (i < 0) {
            return null;
        }
        String message = flashes[i];
        flashes[i] = null;
        return message;
    }

    /** How many logins are open. */
    public synchronized int size() {
        return count;
    }

    /** The current time in seconds; tests override it to move the clock. */
    long nowSeconds() {
        return System.currentTimeMillis() / 1000;
    }

    // ----- file -----

    private void load() {
        if (file == null || !file.exists()) {
            return;
        }
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length != 3 || parts[0].length() != 64 || parts[1].isEmpty()) {
                    continue;
                }
                long when;
                try {
                    when = Long.parseLong(parts[2]);
                } catch (NumberFormatException e) {
                    continue;
                }
                grow();
                hashes[count] = parts[0];
                usernames[count] = parts[1];
                created[count] = when;
                count++;
                if (expired(count - 1)) {
                    remove(count - 1);
                }
            }
        } catch (IOException e) {
            System.err.println("Can't read " + file + ": " + e.getMessage());
        }
    }

    private void save() {
        if (file == null) {
            return;
        }
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (int i = 0; i < count; i++) {
                out.print(hashes[i] + "|" + usernames[i] + "|" + created[i] + "\n");
            }
        } catch (IOException e) {
            System.err.println("Can't save " + file + ": " + e.getMessage());
            return;
        }
        if (onChange != null) {
            onChange.run();
        }
    }

    // ----- helpers -----

    private boolean expired(int i) {
        return nowSeconds() - created[i] > LIFETIME_SECONDS;
    }

    private void grow() {
        if (count < hashes.length) {
            return;
        }
        String[] h = new String[count * 2];
        String[] u = new String[count * 2];
        long[] c = new long[count * 2];
        String[] f = new String[count * 2];
        for (int i = 0; i < count; i++) {
            h[i] = hashes[i];
            u[i] = usernames[i];
            c[i] = created[i];
            f[i] = flashes[i];
        }
        hashes = h;
        usernames = u;
        created = c;
        flashes = f;
    }

    private void remove(int i) {
        for (int j = i; j < count - 1; j++) {
            hashes[j] = hashes[j + 1];
            usernames[j] = usernames[j + 1];
            created[j] = created[j + 1];
            flashes[j] = flashes[j + 1];
        }
        count--;
        hashes[count] = null;
        usernames[count] = null;
        flashes[count] = null;
    }

    /** Position of this token's hash, or -1. */
    private int indexOf(String token) {
        if (token == null || token.isEmpty()) {
            return -1;
        }
        String h = hash(token);
        for (int i = 0; i < count; i++) {
            if (hashes[i].equals(h)) {
                return i;
            }
        }
        return -1;
    }

    private static String newToken() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return hex(bytes);
    }

    /** SHA-256 of the token as 64 hex characters. */
    static String hash(String token) {
        try {
            return hex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            s.append(String.format("%02x", bytes[i] & 0xff));
        }
        return s.toString();
    }
}
