package belanjawise;

/**
 * Optional personal details of one user: the monthly income (for savings tips and Safe to Spend), the
 * monthly savings target (kept aside before anything is safe to spend) and the monthly spending limit
 * (for students and others without an income: Safe to Spend starts from it instead).
 */
public class Profile {

    /** The savings target when the user has not set one. */
    public static final long NOT_SET = -1;

    private final String username;
    private long monthlyIncomeSen;
    private long savingsTargetSen = NOT_SET;
    private long spendingLimitSen;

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

    /** The monthly spending limit in sen, or 0 when not set. */
    public long getSpendingLimitSen() {
        return spendingLimitSen;
    }

    /** Changes the monthly spending limit (0 or less clears it). */
    public void setSpendingLimitSen(long spendingLimitSen) {
        this.spendingLimitSen = Math.max(0, spendingLimitSen);
    }

    /** Changes the monthly savings target (NOT_SET or any negative value clears it). */
    public void setSavingsTargetSen(long savingsTargetSen) {
        this.savingsTargetSen = savingsTargetSen < 0 ? NOT_SET : savingsTargetSen;
    }
}
