package belanjawise;

/** All budgets, kept in a plain Budget[] array with a counter. (Task 2, Person A) */
public class BudgetStore {

    /** Sets a user's monthly limit for a category, replacing an existing one. */
    public void setLimit(String username, String category, long limitSen) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The user's limit for a category in sen, or 0 if there is no budget. */
    public long getLimit(String username, String category) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** A new array with exactly this user's budgets. */
    public Budget[] forUser(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Deletes every budget of a user and returns how many were removed. */
    public int deleteAllForUser(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Number of budgets. */
    public int size() {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The budget at position index (0 to size()-1). */
    public Budget get(int index) {
        throw new UnsupportedOperationException("TODO Task 2");
    }
}
