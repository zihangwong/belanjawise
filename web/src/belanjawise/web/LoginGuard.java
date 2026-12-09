package belanjawise.web;

/**
 * Slows down password guessing. After MAX_FAILURES wrong passwords for one username within
 * WINDOW_SECONDS, that username is locked for LOCK_SECONDS, even with the right password. Kept in
 * memory only (a restart clears it), in parallel arrays with a fixed capacity: when full, the entry
 * whose first failure is oldest makes room.
 */
public class LoginGuard {

    /** Wrong passwords allowed before the lock. */
    static final int MAX_FAILURES = 5;
    /** The failures must fall within this many seconds to count together. */
    static final long WINDOW_SECONDS = 15 * 60;
    /** How long a username stays locked. */
    static final long LOCK_SECONDS = 5 * 60;

    private static final int CAPACITY = 256;

    private final String[] names = new String[CAPACITY];
    private final int[] failures = new int[CAPACITY];
    private final long[] firstFailure = new long[CAPACITY];
    private final long[] lockedUntil = new long[CAPACITY];
    private int count = 0;

    /** The clock in seconds; tests override it. */
    long nowSeconds() {
        return System.currentTimeMillis() / 1000;
    }

    /** True while this username is locked after too many wrong passwords. */
    public synchronized boolean isLocked(String username) {
        int i = indexOf(key(username));
        return i >= 0 && lockedUntil[i] > nowSeconds();
    }

    /** Counts one wrong password for this username, and locks it when that makes MAX_FAILURES in the window. */
    public synchronized void failed(String username) {
        String key = key(username);
        long now = nowSeconds();
        int i = indexOf(key);
        if (i < 0) {
            i = freeSlot();
            names[i] = key;
            failures[i] = 0;
            firstFailure[i] = now;
            lockedUntil[i] = 0;
        }
        if (now - firstFailure[i] > WINDOW_SECONDS) {
            failures[i] = 0;
            firstFailure[i] = now;
        }
        failures[i]++;
        if (failures[i] >= MAX_FAILURES) {
            lockedUntil[i] = now + LOCK_SECONDS;
            failures[i] = 0;
            firstFailure[i] = now;
        }
    }

    /** Forgets the failures of this username after a correct login. */
    public synchronized void succeeded(String username) {
        int i = indexOf(key(username));
        if (i >= 0) {
            count--;
            names[i] = names[count];
            failures[i] = failures[count];
            firstFailure[i] = firstFailure[count];
            lockedUntil[i] = lockedUntil[count];
            names[count] = null;
        }
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase();
    }

    private int indexOf(String key) {
        for (int i = 0; i < count; i++) {
            if (names[i].equals(key)) {
                return i;
            }
        }
        return -1;
    }

    /** A slot for a new name: the next free one, or the one whose first failure is oldest. */
    private int freeSlot() {
        if (count < CAPACITY) {
            return count++;
        }
        int oldest = 0;
        for (int i = 1; i < count; i++) {
            if (firstFailure[i] < firstFailure[oldest]) {
                oldest = i;
            }
        }
        return oldest;
    }
}
