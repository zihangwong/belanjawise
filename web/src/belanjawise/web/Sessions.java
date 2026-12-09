package belanjawise.web;

import java.security.SecureRandom;

/**
 * Who is logged in in which browser: a random token (kept in a cookie) per logged-in user, plus a
 * one-time message ("flash") shown on the next page. Plain arrays that double when full.
 */
public class Sessions {

    private static final SecureRandom RANDOM = new SecureRandom();

    private String[] tokens = new String[100];
    private String[] usernames = new String[100];
    private String[] flashes = new String[100];
    private int count = 0;

    /** Starts a session for this user and returns its new token. */
    public synchronized String start(String username) {
        if (count == tokens.length) {
            String[] t = new String[count * 2];
            String[] u = new String[count * 2];
            String[] f = new String[count * 2];
            for (int i = 0; i < count; i++) {
                t[i] = tokens[i];
                u[i] = usernames[i];
                f[i] = flashes[i];
            }
            tokens = t;
            usernames = u;
            flashes = f;
        }
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        StringBuilder token = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            token.append(String.format("%02x", bytes[i] & 0xff));
        }
        tokens[count] = token.toString();
        usernames[count] = username;
        flashes[count] = null;
        count++;
        return token.toString();
    }

    /** The username for this token, or null when the token is unknown. */
    public synchronized String user(String token) {
        int i = indexOf(token);
        return i < 0 ? null : usernames[i];
    }

    /** Ends the session (log out). */
    public synchronized void end(String token) {
        int i = indexOf(token);
        if (i < 0) {
            return;
        }
        for (int j = i; j < count - 1; j++) {
            tokens[j] = tokens[j + 1];
            usernames[j] = usernames[j + 1];
            flashes[j] = flashes[j + 1];
        }
        count--;
        tokens[count] = null;
        usernames[count] = null;
        flashes[count] = null;
    }

    /** Ends every session of a user (for example after the account is deleted). */
    public synchronized void endAllFor(String username) {
        for (int i = count - 1; i >= 0; i--) {
            if (usernames[i].equals(username)) {
                end(tokens[i]);
            }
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

    /** Position of this token, or -1. */
    private int indexOf(String token) {
        if (token == null) {
            return -1;
        }
        for (int i = 0; i < count; i++) {
            if (tokens[i].equals(token)) {
                return i;
            }
        }
        return -1;
    }
}
