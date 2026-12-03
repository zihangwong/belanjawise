package belanjawise;

/** A monthly spending limit one user sets for one expense category. */
public class Budget {

    private final String username;
    private final String category;
    private long limitSen;

    /** @param limitSen the monthly limit in sen */
    public Budget(String username, String category, long limitSen) {
        this.username = username;
        this.category = category;
        this.limitSen = limitSen;
    }

    /** Owner of this budget. */
    public String getUsername() {
        return username;
    }

    /** Expense category code. */
    public String getCategory() {
        return category;
    }

    /** Monthly limit in sen. */
    public long getLimitSen() {
        return limitSen;
    }

    /** Changes the monthly limit. */
    public void setLimitSen(long limitSen) {
        this.limitSen = limitSen;
    }
}
