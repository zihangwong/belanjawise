package belanjawise;

/** All budgets, kept in a plain Budget[] array with a counter. (Task 2, Person A) */
public class BudgetStore {

    private Budget[] budgets = new Budget[100];
    private int count = 0;

    /** Sets a user's monthly limit for a category, replacing an existing one. */
    public void setLimit(String username, String category, long limitSen) {
        int index = indexOf(username, category);
        if (index >= 0) {
            budgets[index].setLimitSen(limitSen);
            return;
        }
        if (count == budgets.length) {
            Budget[] bigger = new Budget[budgets.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = budgets[i];
            }
            budgets = bigger;
        }
        budgets[count] = new Budget(username, category, limitSen);
        count++;
    }

    /** The user's limit for a category in sen, or 0 if there is no budget. */
    public long getLimit(String username, String category) {
        int index = indexOf(username, category);
        return index < 0 ? 0 : budgets[index].getLimitSen();
    }

    /** A new array with exactly this user's budgets. */
    public Budget[] forUser(String username) {
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (budgets[i].getUsername().equalsIgnoreCase(username)) {
                matches++;
            }
        }
        Budget[] result = new Budget[matches];
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (budgets[i].getUsername().equalsIgnoreCase(username)) {
                result[next] = budgets[i];
                next++;
            }
        }
        return result;
    }

    /** Deletes every budget of a user and returns how many were removed. */
    public int deleteAllForUser(String username) {
        int removed = 0;
        int i = 0;
        while (i < count) {
            if (budgets[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < count - 1; j++) {
                    budgets[j] = budgets[j + 1];
                }
                count--;
                budgets[count] = null;
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    /** Number of budgets. */
    public int size() {
        return count;
    }

    /** The budget at position index (0 to size()-1). */
    public Budget get(int index) {
        return budgets[index];
    }

    private int indexOf(String username, String category) {
        for (int i = 0; i < count; i++) {
            if (budgets[i].getUsername().equalsIgnoreCase(username) && budgets[i].getCategory().equals(category)) {
                return i;
            }
        }
        return -1;
    }
}
