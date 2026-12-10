package belanjawise;

/**
 * Optional personal details of one user: the monthly income (for savings tips and Safe to Spend) and
 * the monthly savings target (kept aside before anything is safe to spend).
 */
public class Profile {

    /** The savings target when the user has not set one. */
    public static final long NOT_SET = -1;

    private final String username;
    private long monthlyIncomeSen;
    private long savingsTargetSen = NOT_SET;

    /** @param monthlyIncomeSen monthly income in sen */
    public Profile(String username, long monthlyIncomeSen) {
        this.username = username;
        this.monthlyIncomeSen = monthlyIncomeSen;
    }

    /** Owner of this profile. */
    public String getUsername() {
        return username;
    }

    /** Monthly income in sen. */
    public long getMonthlyIncomeSen() {
        return monthlyIncomeSen;
    }

    /** Changes the monthly income. */
    public void setMonthlyIncomeSen(long monthlyIncomeSen) {
        this.monthlyIncomeSen = monthlyIncomeSen;
    }

    /** The monthly savings target in sen, or NOT_SET. */
    public long getSavingsTargetSen() {
        return savingsTargetSen;
    }

    /** Changes the monthly savings target (NOT_SET or any negative value clears it). */
    public void setSavingsTargetSen(long savingsTargetSen) {
        this.savingsTargetSen = savingsTargetSen < 0 ? NOT_SET : savingsTargetSen;
    }
}
