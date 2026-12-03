package belanjawise;

/** All transactions of all users, kept in a plain Transaction[] array with a counter. (Task 2, Person A) */
public class TransactionStore {

    /** The id to give the next new transaction: 1 + the highest id ever added or loaded. */
    public int nextId() {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Adds a transaction; the array grows when full. */
    public void add(Transaction t) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Finds a transaction by id, or null. */
    public Transaction findById(int id) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Deletes a transaction only if it exists and belongs to username. */
    public boolean delete(int id, String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Deletes every transaction of a user and returns how many were removed. */
    public int deleteAllForUser(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** A new array with exactly this user's transactions, oldest first. */
    public Transaction[] forUser(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** This user's transactions in a month ("yyyy-MM"), oldest first. */
    public Transaction[] forUserInMonth(String username, String month) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** All users' transactions in a month ("yyyy-MM"), for the admin report. */
    public Transaction[] inMonth(String month) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** This user's transactions whose description contains keyword (case-insensitive). */
    public Transaction[] search(String username, String keyword) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Number of transactions. */
    public int size() {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The transaction at position index (0 to size()-1). */
    public Transaction get(int index) {
        throw new UnsupportedOperationException("TODO Task 2");
    }
}
