package my.belanjawise.app;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;

/**
 * Payment notifications waiting to be sent to the server, kept in the app's private storage so
 * nothing is lost while the phone is offline or the server is asleep. Also remembers the last
 * notifications it has seen, because apps often post the same notification again (updates).
 * Stored as text lines; no collections.
 */
final class Outbox {

    private static final String PREFS = "outbox";
    private static final String QUEUE = "queue";
    private static final String SEEN = "seen";
    private static final int MAX_SEEN = 60;
    private static final int MAX_QUEUE = 500;

    private Outbox() {
    }

    /** One waiting notification. */
    static final class Item {
        final String text;
        final String date;
        final String app;
        /** Unique for this notification and the same on every try, so the server saves it only once. */
        final String key;

        Item(String text, String date, String app, String key) {
            this.text = text;
            this.date = date;
            this.app = app;
            this.key = key;
        }
    }

    /**
     * Queues a notification unless the same one was seen before.
     *
     * @param fingerprint identifies this notification (package, key, time, text)
     * @return true when it was queued
     */
    static synchronized boolean add(Context context, String fingerprint, String text, String date, String app) {
        SharedPreferences prefs = prefs(context);
        String seen = prefs.getString(SEEN, "");
        String mark = Integer.toHexString(fingerprint.hashCode()) + ":" + fingerprint.length();
        String[] marks = lines(seen);
        for (int i = 0; i < marks.length; i++) {
            if (marks[i].equals(mark)) {
                return false;
            }
        }
        StringBuilder newSeen = new StringBuilder(mark);
        for (int i = 0; i < marks.length && i < MAX_SEEN - 1; i++) {
            newSeen.append('\n').append(marks[i]);
        }
        String queue = prefs.getString(QUEUE, "");
        if (lines(queue).length >= MAX_QUEUE) {
            return false;
        }
        String key = Long.toString(System.currentTimeMillis(), 36) + "-" + mark.replace(':', '-');
        String line = encode(text) + "\t" + date + "\t" + app + "\t" + key;
        prefs.edit().putString(SEEN, newSeen.toString())
                .putString(QUEUE, queue.isEmpty() ? line : queue + "\n" + line).apply();
        return true;
    }

    /** The oldest waiting notification, or null. */
    static synchronized Item first(Context context) {
        String[] queue = lines(prefs(context).getString(QUEUE, ""));
        if (queue.length == 0) {
            return null;
        }
        String[] parts = queue[0].split("\t", -1);
        if (parts.length != 3 && parts.length != 4) {
            removeFirst(context);
            return first(context);
        }
        // lines queued by version 1.2 have no key: the server then saves them as before
        return new Item(decode(parts[0]), parts[1], parts[2], parts.length == 4 ? parts[3] : "");
    }

    /** Forgets the oldest waiting notification (after it was sent). */
    static synchronized void removeFirst(Context context) {
        String queue = prefs(context).getString(QUEUE, "");
        int nl = queue.indexOf('\n');
        prefs(context).edit().putString(QUEUE, nl < 0 ? "" : queue.substring(nl + 1)).apply();
    }

    /** How many notifications are waiting. */
    static synchronized int size(Context context) {
        return lines(prefs(context).getString(QUEUE, "")).length;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String[] lines(String s) {
        return s.isEmpty() ? new String[0] : s.split("\n");
    }

    /** Percent-encodes text (the Charset versions need Android 13, so the "UTF-8" name is used). */
    static String encode(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
