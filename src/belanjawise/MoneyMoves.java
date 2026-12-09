package belanjawise;

/**
 * What the notification said about where money went, kept per transaction for Unified Money: for an
 * own-account transfer, whether money came in or went out and which app was on the other side; and
 * whether a payment was made with a credit card (then no bank or wallet balance changes until the
 * card bill is paid). Read from the full notification text when it is saved, because a transaction
 * only keeps the merchant's name. Parallel arrays with a counter; money_moves.txt.
 */
public class MoneyMoves {

    /** Money came into the transaction's account. */
    public static final String IN = "IN";
    /** Money went out of the transaction's account. */
    public static final String OUT = "OUT";
    /** A credit card payment or refund: no bank or wallet balance changes. */
    public static final String CARD = "CARD";
    /** The other side of a transfer is a credit card (not one of the user's accounts). */
    public static final String CARD_SIDE = "CARD";

    private int[] txIds = new int[64];
    private String[] users = new String[64];
    private String[] directions = new String[64];
    private String[] counterparts = new String[64];
    private int count = 0;

    /**
     * Remembers what one transaction's notification said (replaces an older line for the same id).
     *
     * @param direction   IN, OUT, CARD, or null when the notification did not say (then nothing is stored
     *                    unless there is a counterpart)
     * @param counterpart the PaymentApp code on the other side, CARD_SIDE, or "" when unknown
     */
    public void record(int txId, String username, String direction, String counterpart) {
        String other = counterpart == null ? "" : counterpart;
        if (direction == null && other.isEmpty()) {
            return;
        }
        forget(txId);
        if (count == txIds.length) {
            int[] t = new int[count * 2];
            String[] u = new String[count * 2];
            String[] d = new String[count * 2];
            String[] c = new String[count * 2];
            for (int i = 0; i < count; i++) {
                t[i] = txIds[i];
                u[i] = users[i];
                d[i] = directions[i];
                c[i] = counterparts[i];
            }
            txIds = t;
            users = u;
            directions = d;
            counterparts = c;
        }
        txIds[count] = txId;
        users[count] = username;
        directions[count] = direction == null ? "" : direction;
        counterparts[count] = other;
        count++;
    }

    /** IN, OUT or CARD for this transaction, or null when its notification did not say. */
    public String directionOf(int txId) {
        int i = indexOf(txId);
        return i < 0 || directions[i].isEmpty() ? null : directions[i];
    }

    /** The app on the other side of this transfer, CARD_SIDE, or "" when unknown. */
    public String counterpartOf(int txId) {
        int i = indexOf(txId);
        return i < 0 ? "" : counterparts[i];
    }

    /** Forgets one transaction (it was deleted, or its type changed). */
    public void forget(int txId) {
        int i = indexOf(txId);
        if (i < 0) {
            return;
        }
        count--;
        txIds[i] = txIds[count];
        users[i] = users[count];
        directions[i] = directions[count];
        counterparts[i] = counterparts[count];
    }

    /** Forgets every line of this user; returns how many. */
    public int deleteAllForUser(String username) {
        int removed = 0;
        int i = 0;
        while (i < count) {
            if (users[i].equalsIgnoreCase(username)) {
                forget(txIds[i]);
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    /** How many lines there are. */
    public int size() {
        return count;
    }

    /** The money_moves.txt line at this position: txId|username|direction|counterpart. */
    public String lineAt(int index) {
        return txIds[index] + "|" + Transaction.sanitize(users[index]) + "|" + directions[index] + "|" + counterparts[index];
    }

    private int indexOf(int txId) {
        for (int i = 0; i < count; i++) {
            if (txIds[i] == txId) {
                return i;
            }
        }
        return -1;
    }
}
