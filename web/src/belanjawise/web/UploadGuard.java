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

/**
 * Remembers which notifications the phone app has already uploaded, so one payment is never saved
 * twice. That happens when the phone stops waiting for an answer (a sleeping server can take a
 * minute to wake up) after the server had already saved the payment, and sends it again later.
 *
 * The app (version 1.3 and later) gives every notification a unique key and sends the same key when
 * it tries again. Uploads without a key (older apps) are always saved: two real payments can have
 * exactly the same text, so look-alikes are shown on the Transactions page to check, never dropped.
 *
 * Keys are kept for KEEP_SECONDS in upload_keys.txt ("epochSeconds|username|key" lines), in a ring
 * of fixed size, so they survive a restart of the server.
 */
public class UploadGuard {

    /** How long a key is remembered. */
    static final long KEEP_SECONDS = 7L * 24 * 60 * 60;

    private static final int CAPACITY = 2048;

    private final File file;
    private final Runnable onChange;
    private final String[] keys = new String[CAPACITY];
    private final long[] times = new long[CAPACITY];
    private int next = 0;

    /** A guard kept in memory only (for tests). */
    public UploadGuard() {
        this(null, null);
    }

    /**
     * A guard that loads the file now and saves it, then calls onChange, after each new key.
     *
     * @param file     upload_keys.txt, or null for memory only
     * @param onChange run after each save (uploads the file to the cloud), or null
     */
    public UploadGuard(File file, Runnable onChange) {
        this.file = file;
        this.onChange = onChange;
        load();
    }

    /** The clock in seconds; tests override it. */
    long nowSeconds() {
        return System.currentTimeMillis() / 1000;
    }

    /** True when this user already uploaded the notification with this key, so it must not be saved again. */
    public synchronized boolean seen(String username, String clientKey) {
        String key = key(username, clientKey);
        if (key == null) {
            return false;
        }
        long now = nowSeconds();
        for (int i = 0; i < CAPACITY; i++) {
            if (key.equals(keys[i]) && now - times[i] <= KEEP_SECONDS) {
                return true;
            }
        }
        return false;
    }

    /**
     * Remembers that the notification with this key was saved (call it only after saving, so an
     * upload that failed half-way is accepted when the phone tries again). A blank key is ignored.
     */
    public synchronized void remember(String username, String clientKey) {
        String key = key(username, clientKey);
        if (key == null || seen(username, clientKey)) {
            return;
        }
        remember(key, nowSeconds());
        save();
    }

    /** Forgets every key of this user (when their data is deleted), and saves. */
    public synchronized void forget(String username) {
        String prefix = username + "|";
        boolean changed = false;
        for (int i = 0; i < CAPACITY; i++) {
            if (keys[i] != null && keys[i].startsWith(prefix)) {
                keys[i] = null;
                times[i] = 0;
                changed = true;
            }
        }
        if (changed) {
            save();
        }
    }

    /** "username|key", or null when the key is blank or too long to be one of ours. */
    private static String key(String username, String clientKey) {
        if (username == null || clientKey == null || clientKey.isBlank() || clientKey.length() > 100) {
            return null;
        }
        return username + "|" + clientKey.trim().replace('|', '/').replace('\n', ' ').replace('\r', ' ');
    }

    private void remember(String key, long time) {
        keys[next] = key;
        times[next] = time;
        next = (next + 1) % CAPACITY;
    }

    private void load() {
        if (file == null || !file.exists()) {
            return;
        }
        long now = nowSeconds();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                int bar = line.indexOf('|');
                if (bar <= 0) {
                    continue;
                }
                try {
                    long time = Long.parseLong(line.substring(0, bar));
                    if (now - time <= KEEP_SECONDS) {
                        remember(line.substring(bar + 1), time);
                    }
                } catch (NumberFormatException e) {
                    // not a key line: skip it
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read " + file + ": " + e.getMessage());
        }
    }

    private void save() {
        if (file == null) {
            return;
        }
        long now = nowSeconds();
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (int k = 0; k < CAPACITY; k++) {
                int i = (next + k) % CAPACITY; // oldest first, so the ring is rebuilt in the same order
                if (keys[i] != null && now - times[i] <= KEEP_SECONDS) {
                    out.println(times[i] + "|" + keys[i]);
                }
            }
        } catch (IOException e) {
            System.out.println("Could not save " + file + ": " + e.getMessage());
            return;
        }
        if (onChange != null) {
            onChange.run();
        }
    }
}
