package belanjawise;

/** Every user's optional profile, kept in a plain Profile[] array with a counter. (Person A) */
public class ProfileStore {

    private Profile[] profiles = new Profile[100];
    private int count = 0;

    /** Sets a user's monthly income in sen, replacing an earlier value. */
    public void setIncome(String username, long monthlyIncomeSen) {
        profiles[findOrAdd(username)].setMonthlyIncomeSen(monthlyIncomeSen);
    }

    /** Sets a user's monthly savings target in sen; Profile.NOT_SET (or any negative value) clears it. */
    public void setSavingsTarget(String username, long savingsTargetSen) {
        profiles[findOrAdd(username)].setSavingsTargetSen(savingsTargetSen);
    }

    /** The user's monthly savings target in sen, or Profile.NOT_SET if they have not set one. */
    public long getSavingsTarget(String username) {
        int index = indexOf(username);
        return index < 0 ? Profile.NOT_SET : profiles[index].getSavingsTargetSen();
    }

    /** Sets a user's monthly spending limit in sen; 0 clears it. */
    public void setSpendingLimit(String username, long limitSen) {
        profiles[findOrAdd(username)].setSpendingLimitSen(limitSen);
    }

    /** The user's monthly spending limit in sen, or 0 if they have not set one. */
    public long getSpendingLimit(String username) {
        int index = indexOf(username);
        return index < 0 ? 0 : profiles[index].getSpendingLimitSen();
    }

    /** The position of the user's profile, after adding an empty one if they had none. */
    private int findOrAdd(String username) {
        int index = indexOf(username);
        if (index >= 0) {
            return index;
        }
        if (count == profiles.length) {
            Profile[] bigger = new Profile[profiles.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = profiles[i];
            }
            profiles = bigger;
        }
        profiles[count] = new Profile(username, 0);
        count++;
        return count - 1;
    }

    /** The user's monthly income in sen, or 0 if they have not entered one. */
    public long getIncome(String username) {
        int index = indexOf(username);
        return index < 0 ? 0 : profiles[index].getMonthlyIncomeSen();
    }

    /** Removes a user's profile. Returns false if they had none. */
    public boolean deleteForUser(String username) {
        int index = indexOf(username);
        if (index < 0) {
            return false;
        }
        for (int i = index; i < count - 1; i++) {
            profiles[i] = profiles[i + 1];
        }
        count--;
        profiles[count] = null;
        return true;
    }

    /** Number of profiles. */
    public int size() {
        return count;
    }

    /** The profile at position index (0 to size()-1). */
    public Profile get(int index) {
        return profiles[index];
    }

    private int indexOf(String username) {
        for (int i = 0; i < count; i++) {
            if (profiles[i].getUsername().equalsIgnoreCase(username)) {
                return i;
            }
        }
        return -1;
    }
}
