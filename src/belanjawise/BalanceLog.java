package belanjawise;

/** The history of every account's confirmed balances (Unified Money), in an array with a counter. */
public class BalanceLog {

    private BalanceChange[] changes = new BalanceChange[32];
    private int count = 0;
    private int nextId = 1;

    /** Adds a change read from the file (keeps its id). */
    public void add(BalanceChange change) {
        if (count == changes.length) {
            BalanceChange[] bigger = new BalanceChange[changes.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = changes[i];
            }
            changes = bigger;
        }
        changes[count] = change;
        count++;
        if (change.getId() >= nextId) {
            nextId = change.getId() + 1;
        }
    }

    /** Records a new change with the next id and returns it. */
    public BalanceChange record(MoneyAccount account, String dateTime, String kind, long estimatedSen, long actualSen) {
        BalanceChange change = new BalanceChange(nextId, account.getUsername(), account.getId(), account.getName(), dateTime,
                kind, estimatedSen, actualSen);
        add(change);
        return change;
    }

    /** This user's changes, newest first. */
    public BalanceChange[] forUser(String username) {
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (changes[i].getUsername().equalsIgnoreCase(username)) {
                matches++;
            }
        }
        BalanceChange[] result = new BalanceChange[matches];
        int next = 0;
        for (int i = count - 1; i >= 0; i--) {
            if (changes[i].getUsername().equalsIgnoreCase(username)) {
                result[next++] = changes[i];
            }
        }
        return result;
    }

    /** Forgets one account's history (when the account is deleted); returns how many lines. */
    public int deleteForAccount(String username, int accountId) {
        int kept = 0;
        int removed = 0;
        for (int i = 0; i < count; i++) {
            if (changes[i].getUsername().equalsIgnoreCase(username) && changes[i].getAccountId() == accountId) {
                removed++;
            } else {
                changes[kept++] = changes[i];
            }
        }
        for (int i = kept; i < count; i++) {
            changes[i] = null;
        }
        count = kept;
        return removed;
    }

    /** Forgets all of this user's history; returns how many lines. */
    public int deleteAllForUser(String username) {
        int kept = 0;
        int removed = 0;
        for (int i = 0; i < count; i++) {
            if (changes[i].getUsername().equalsIgnoreCase(username)) {
                removed++;
            } else {
                changes[kept++] = changes[i];
            }
        }
        for (int i = kept; i < count; i++) {
            changes[i] = null;
        }
        count = kept;
        return removed;
    }

    /** How many changes there are (all users). */
    public int size() {
        return count;
    }

    /** The change at this position, oldest first (0 to size() - 1). */
    public BalanceChange get(int index) {
        return changes[index];
    }
}
