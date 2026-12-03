package belanjawise;

/** All transactions of all users, kept in a plain Transaction[] array with a counter. (Task 2, Person A) */
public class TransactionStore {

    private Transaction[] items = new Transaction[100];
    private int count = 0;
    private int highestId = 0;

    /** The id to give the next new transaction: 1 + the highest id ever added or loaded. */
    public int nextId() {
        return highestId + 1;
    }

    /** Adds a transaction; the array grows when full. */
    public void add(Transaction t) {
        if (count == items.length) {
            Transaction[] bigger = new Transaction[items.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = items[i];
            }
            items = bigger;
        }
        items[count] = t;
        count++;
        if (t.getId() > highestId) {
            highestId = t.getId();
        }
    }

    /** Finds a transaction by id, or null. */
    public Transaction findById(int id) {
        int index = indexOf(id);
        return index < 0 ? null : items[index];
    }

    /** Deletes a transaction only if it exists and belongs to username. */
    public boolean delete(int id, String username) {
        int index = indexOf(id);
        if (index < 0 || !items[index].getUsername().equalsIgnoreCase(username)) {
            return false;
        }
        removeAt(index);
        return true;
    }

    /** Deletes every transaction of a user and returns how many were removed. */
    public int deleteAllForUser(String username) {
        int removed = 0;
        int i = 0;
        while (i < count) {
            if (items[i].getUsername().equalsIgnoreCase(username)) {
                removeAt(i);
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    /** A new array with exactly this user's transactions, oldest first. */
    public Transaction[] forUser(String username) {
        return collect(username, null, null);
    }

    /** This user's transactions in a month ("yyyy-MM"), oldest first. */
    public Transaction[] forUserInMonth(String username, String month) {
        return collect(username, month, null);
    }

    /** All users' transactions in a month ("yyyy-MM"), for the admin report. */
    public Transaction[] inMonth(String month) {
        return collect(null, month, null);
    }

    /** This user's transactions whose description contains keyword (case-insensitive). */
    public Transaction[] search(String username, String keyword) {
        return collect(username, null, keyword.toLowerCase());
    }

    /** Number of transactions. */
    public int size() {
        return count;
    }

    /** The transaction at position index (0 to size()-1). */
    public Transaction get(int index) {
        return items[index];
    }

    /**
     * Returns a new array of the transactions that match every non-null filter.
     * First counts the matches, then fills an array of exactly that size.
     */
    private Transaction[] collect(String username, String month, String keywordLower) {
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (matches(items[i], username, month, keywordLower)) {
                matches++;
            }
        }
        Transaction[] result = new Transaction[matches];
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (matches(items[i], username, month, keywordLower)) {
                result[next] = items[i];
                next++;
            }
        }
        return result;
    }

    private boolean matches(Transaction t, String username, String month, String keywordLower) {
        if (username != null && !t.getUsername().equalsIgnoreCase(username)) {
            return false;
        }
        if (month != null && !t.getDate().startsWith(month + "-")) {
            return false;
        }
        return keywordLower == null || t.getDescription().toLowerCase().contains(keywordLower);
    }

    private int indexOf(int id) {
        for (int i = 0; i < count; i++) {
            if (items[i].getId() == id) {
                return i;
            }
        }
        return -1;
    }

    /** Removes the item at index by shifting the rest one place left. */
    private void removeAt(int index) {
        for (int i = index; i < count - 1; i++) {
            items[i] = items[i + 1];
        }
        count--;
        items[count] = null;
    }
}
