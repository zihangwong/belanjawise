package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import belanjawise.Budget;
import belanjawise.Transaction;

/**
 * How far each monthly budget is used, and when to warn: at 80% a category is "near" its budget, at
 * 100% it is "over". Before that, the pace counts too: a category that used a bigger share of its
 * budget than the share of the month that has gone is "on pace" to go over, so the warning comes while
 * there is still time to change it. Used for the dashboard's budget bars and for the alert shown right
 * after an expense is added, imported or edited. Only expenses count. Plain arrays.
 */
public final class BudgetAlerts {

    /** Used 80% or more of the budget. */
    public static final String NEAR = "NEAR";
    /** Used 100% or more of the budget. */
    public static final String OVER = "OVER";
    /** Under 80%, but at this pace past the limit by the end of the month. */
    public static final String PACE = "PACE";
    /** No pace warning in the first days of a month: a few payments say little about the whole month. */
    static final int PACE_FROM_DAY = 7;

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
        /** How much of the month has gone, as a whole percentage (100 for a past month). */
        public long monthPercent;
        /** What the month will come to at this pace (the amount used for a past month). */
        public long forecast;
        /** NEAR, OVER, PACE, or null when there is nothing to warn about. */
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

    /**
     * True when the month is far enough along (day 7 or later, not the last day) and spending at the
     * same pace would end the month past the limit.
     */
    public static boolean onPaceToGoOver(long used, long limit, int day, int daysInMonth) {
        if (limit <= 0 || used <= 0 || day < PACE_FROM_DAY || day >= daysInMonth) {
            return false;
        }
        return used * daysInMonth / day > limit;
    }

    /** Every budget of the user with how much of it is used in the month (yyyy-MM), in the given order. */
    public static Status[] forMonth(Budget[] budgets, Transaction[] mine, String month) {
        return forMonth(budgets, mine, month, LocalDate.now());
    }

    /** As forMonth, with the pace worked out for the given day. */
    public static Status[] forMonth(Budget[] budgets, Transaction[] mine, String month, LocalDate today) {
        Status[] result = new Status[budgets == null ? 0 : budgets.length];
        for (int i = 0; i < result.length; i++) {
            result[i] = status(budgets[i].getCategory(), budgets[i].getLimitSen(), mine, month, today);
        }
        return result;
    }

    /**
     * The alert for one category after a change, or null when it has no budget or nothing to warn about.
     *
     * @param month yyyy-MM of the expense that was just saved
     */
    public static Status check(Budget[] budgets, Transaction[] mine, String category, String month) {
        return check(budgets, mine, category, month, LocalDate.now());
    }

    /** As check, with the pace worked out for the given day. */
    public static Status check(Budget[] budgets, Transaction[] mine, String category, String month, LocalDate today) {
        for (int i = 0; budgets != null && i < budgets.length; i++) {
            if (budgets[i].getCategory().equals(category)) {
                Status s = status(category, budgets[i].getLimitSen(), mine, month, today);
                return s.level == null ? null : s;
            }
        }
        return null;
    }

    private static Status status(String category, long limit, Transaction[] mine, String month, LocalDate today) {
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
        s.forecast = s.used;
        try {
            YearMonth ym = YearMonth.parse(month);
            if (ym.equals(YearMonth.from(today))) {
                int day = today.getDayOfMonth();
                int length = ym.lengthOfMonth();
                s.monthPercent = day * 100L / length;
                s.forecast = s.used * length / day;
                if (s.level == null && onPaceToGoOver(s.used, limit, day, length)) {
                    s.level = PACE;
                }
            } else if (ym.isBefore(YearMonth.from(today))) {
                s.monthPercent = 100;
            }
        } catch (DateTimeParseException e) {
            // an odd month string: no pace, the plain 80% / 100% levels still apply
        }
        return s;
    }
}
