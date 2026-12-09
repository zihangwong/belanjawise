package belanjawise;

/** All savings goals, in an array with a counter (no collections). Ids are given out in order. */
public class GoalStore {

    /** The most goals one user may have. */
    public static final int MAX_PER_USER = 10;

    private Goal[] goals = new Goal[16];
    private int count = 0;
    private int nextId = 1;

    /** Adds a goal read from the file (keeps its id). */
    public void add(Goal goal) {
        if (count == goals.length) {
            Goal[] bigger = new Goal[goals.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = goals[i];
            }
            goals = bigger;
        }
        goals[count] = goal;
        count++;
        if (goal.getId() >= nextId) {
            nextId = goal.getId() + 1;
        }
    }

    /**
     * Creates a new goal with the next id.
     *
     * @param deadline yyyy-MM-dd or ""
     * @throws InvalidInputException when the name is blank, the target is not above 0, or the user has
     *                               MAX_PER_USER goals already
     */
    public Goal create(String username, String name, long targetSen, String deadline) throws InvalidInputException {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            throw new InvalidInputException("Please give the goal a name.");
        }
        if (clean.length() > 40) {
            throw new InvalidInputException("Please keep the goal's name to 40 characters.");
        }
        if (targetSen <= 0) {
            throw new InvalidInputException("The target must be more than RM0.00.");
        }
        if (forUser(username).length >= MAX_PER_USER) {
            throw new InvalidInputException("You can have up to " + MAX_PER_USER + " goals. Finish or delete one first.");
        }
        Goal goal = new Goal(nextId, username, clean, targetSen, 0, deadline, "", 0);
        add(goal);
        return goal;
    }

    /** This user's goal with this id, or null. */
    public Goal find(int id, String username) {
        for (int i = 0; i < count; i++) {
            if (goals[i].getId() == id && goals[i].getUsername().equalsIgnoreCase(username)) {
                return goals[i];
            }
        }
        return null;
    }

    /** This user's goals, in the order they were made. */
    public Goal[] forUser(String username) {
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (goals[i].getUsername().equalsIgnoreCase(username)) {
                matches++;
            }
        }
        Goal[] result = new Goal[matches];
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (goals[i].getUsername().equalsIgnoreCase(username)) {
                result[next++] = goals[i];
            }
        }
        return result;
    }

    /** Deletes this user's goal. Returns false when there is no such goal. */
    public boolean delete(int id, String username) {
        for (int i = 0; i < count; i++) {
            if (goals[i].getId() == id && goals[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < count - 1; j++) {
                    goals[j] = goals[j + 1];
                }
                count--;
                goals[count] = null;
                return true;
            }
        }
        return false;
    }

    /** Deletes every goal of this user; returns how many. */
    public int deleteAllForUser(String username) {
        int removed = 0;
        int i = 0;
        while (i < count) {
            if (goals[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < count - 1; j++) {
                    goals[j] = goals[j + 1];
                }
                count--;
                goals[count] = null;
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    /** How many goals there are (all users). */
    public int size() {
        return count;
    }

    /** The goal at this position (0 to size() - 1). */
    public Goal get(int index) {
        return goals[index];
    }
}
