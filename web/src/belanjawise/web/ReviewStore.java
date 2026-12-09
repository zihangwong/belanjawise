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
 * The findings a user has looked at and answered "this is right" (for example "keep both" for a
 * possible duplicate), so they are not shown again. Kept in reviews.txt, one "username|key" line
 * each, in arrays with a counter. A key names the finding, like "dup:12-15" or "transfer:40".
 */
public class ReviewStore {

    private final File file;
    private final Runnable onChange;
    private String[] users = new String[16];
    private String[] keys = new String[16];
    private int count = 0;

    /** A store kept in memory only (for tests). */
    public ReviewStore() {
        this(null, null);
    }

    /**
     * A store that loads the file now and saves it, then calls onChange, after every change.
     *
     * @param file     reviews.txt, or null for memory only
     * @param onChange run after each save (uploads the file to the cloud), or null
     */
    public ReviewStore(File file, Runnable onChange) {
        this.file = file;
        this.onChange = onChange;
        load();
    }

    /** True when this user already answered the finding with this key. */
    public synchronized boolean isDismissed(String username, String key) {
        for (int i = 0; i < count; i++) {
            if (users[i].equals(username) && keys[i].equals(key)) {
                return true;
            }
        }
        return false;
    }

    /** Remembers that this user answered the finding with this key, and saves. */
    public synchronized void dismiss(String username, String key) {
        if (username == null || key == null || key.isBlank() || key.contains("|") || isDismissed(username, key)) {
            return;
        }
        append(username, key.trim());
        save();
    }

    /** Forgets everything this user answered (when the account is deleted). */
    public synchronized void deleteForUser(String username) {
        int kept = 0;
        for (int i = 0; i < count; i++) {
            if (!users[i].equals(username)) {
                users[kept] = users[i];
                keys[kept] = keys[i];
                kept++;
            }
        }
        if (kept != count) {
            count = kept;
            save();
        }
    }

    /** The keys this user answered, oldest first (for "Download my data"). */
    public synchronized String[] keysFor(String username) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (users[i].equals(username)) {
                n++;
            }
        }
        String[] result = new String[n];
        for (int i = 0, k = 0; i < count; i++) {
            if (users[i].equals(username)) {
                result[k++] = keys[i];
            }
        }
        return result;
    }

    /** How many answers are stored. */
    public synchronized int size() {
        return count;
    }

    /** Adds one answer at the end, growing the arrays when they are full. */
    private void append(String user, String key) {
        if (count == users.length) {
            String[] u = new String[count * 2];
            String[] k = new String[count * 2];
            for (int i = 0; i < count; i++) {
                u[i] = users[i];
                k[i] = keys[i];
            }
            users = u;
            keys = k;
        }
        users[count] = user;
        keys[count] = key;
        count++;
    }

    private void load() {
        if (file == null || !file.exists()) {
            return;
        }
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                int bar = line.indexOf('|');
                if (bar > 0 && bar < line.length() - 1) {
                    String user = line.substring(0, bar);
                    String key = line.substring(bar + 1).trim();
                    if (!isDismissed(user, key)) {
                        append(user, key);
                    }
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
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (int i = 0; i < count; i++) {
                out.println(users[i] + "|" + keys[i]);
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
