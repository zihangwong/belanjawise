package belanjawise.web;

import belanjawise.Budget;
import belanjawise.Transaction;

/**
 * How far each monthly budget is used, and when to warn: at 80% a category is "near" its budget, at
 * 100% it is "over". Used for the dashboard's budget bars and for the alert shown right after an
 * expense is added, imported or edited. Only expenses count. Plain arrays.
 */
public final class BudgetAlerts {

    /** Used 80% or more of the budget. */
    public static final String NEAR = "NEAR";
    /** Used 100% or more of the budget. */
    public static final String OVER = "OVER";

    private BudgetAlerts() {
    }

    /** One budget's state for a month. */
    public static class Status {
        /** Expense category code. */
        public String category;
        /** The monthly limit in sen. */
        public long limit;
        /** Spent in the month so far, in sen. */
        public long used;
        /** used as a whole percentage of limit (can be over 100). */
        public long percent;
        /** NEAR, OVER, or null when there is nothing to warn about. */
        public String level;
    }

    /** NEAR, OVER or null for this much used of this limit (no limit means no warning). */
    public static String level(long used, long limit) {
        if (limit <= 0) {
            return null;
        }
        if (used >= limit) {
            return OVER;
        }
        return used * 100 >= limit * 80 ? NEAR : null;
    }

    /** Every budget of the user with how much of it is used in the month (yyyy-MM), in the given order. */
    public static Status[] forMonth(Budget[] budgets, Transaction[] mine, String month) {
        Status[] result = new Status[budgets == null ? 0 : budgets.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = status(budgets[i].getCategory(), budgets[i].getLimitSen(), mine, month);
        }
        return result;
    }

    /**
     * The alert for one category after a change, or null when it has no budget or is under 80%.
     *
     * @param month yyyy-MM of the expense that was just saved
     */
    public static Status check(Budget[] budgets, Transaction[] mine, String category, String month) {
        for (int i = 0; budgets != null && i < budgets.length; i++) {
            if (budgets[i].getCategory().equals(category)) {
                Status s = status(category, budgets[i].getLimitSen(), mine, month);
                return s.level == null ? null : s;
            }
        }
        return null;
    }

    private static Status status(String category, long limit, Transaction[] mine, String month) {
        Status s = new Status();
        s.category = category;
        s.limit = limit;
        for (int i = 0; mine != null && i < mine.length; i++) {
            Transaction t = mine[i];
            if (t != null && "EXPENSE".equals(t.getType()) && category.equals(t.getCategory())
                    && t.getDate() != null && t.getDate().startsWith(month)) {
                s.used += t.getAmountSen();
            }
        }
        s.percent = limit <= 0 ? 0 : (s.used * 100 + limit / 2) / limit;
        s.level = level(s.used, limit);
        return s;
    }
}
