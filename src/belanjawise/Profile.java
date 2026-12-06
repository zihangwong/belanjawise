package belanjawise;

/** Optional personal details of one user. For now only the monthly income, used for savings and investment tips. */
public class Profile {

    private final String username;
    private long monthlyIncomeSen;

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
}
