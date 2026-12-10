package belanjawise.web;

import java.time.YearMonth;

import belanjawise.Category;
import belanjawise.Goal;
import belanjawise.Transaction;

/**
 * How much the user can still spend freely this month, worked out in Java from their own data:
 *
 *   income - savings - spent so far - bills and subscriptions still due
 *
 * Savings come first: the monthly savings target the user set on Planning (20% of the income when
 * they set none), or what their goals need this month when that is more. Money put into a goal is
 * part of the savings, so it never makes more safe to spend.
 *
 * The income is the one set in Settings; without it, the average money received in the last three
 * months (salary, transfers in; refunds are left out), clearly labelled as an estimate. Without
 * either there is no number, only a prompt to set the income. It is an estimate from the payments
 * BelanjaWise has seen, not a bank balance.
 */
public class SafeToSpend {

    /** The income is the one set in Settings. */
    public static final String FROM_SETTINGS = "settings";
    /** The income is the average received in recent months. */
    public static final String FROM_RECEIVED = "received";
    /** The month starts from the spending limit the user set (no savings taken out). */
    public static final String FROM_LIMIT = "limit";

    /** Savings are the target the user set. */
    public static final String SAVE_TARGET = "target";
    /** Savings are the default share of the income (no target set). */
    public static final String SAVE_DEFAULT = "default";
    /** Nothing is kept as savings: the month starts from a spending limit. */
    public static final String SAVE_NONE = "none";
    /** Savings are what the goals need this month (more than the target). */
    public static final String SAVE_GOALS = "goals";
    /** The share of the income kept as savings when the user set no target. */
    public static final int DEFAULT_PERCENT = 20;

    /** "limit", "settings", "received", or null when there is nothing to start from. */
    public String incomeBasis;
    /** The monthly income used, in sen. */
    public long income;
    /** Spent this month up to today. */
    public long spent;
    /** Bills and subscriptions still expected this month. */
    public long billsDue;
    /** Their names (up to 5). */
    public String[] billNames = new String[0];
    /** The savings target: the one the user set, or DEFAULT_PERCENT of the income. */
    public long target;
    /** What the goals need this month (put aside already or not). */
    public long goalsMonth;
    /** The goals behind goalsMonth (up to 5). */
    public String[] goalNames = new String[0];
    /** What is kept aside as savings this month: the larger of target and goalsMonth. */
    public long saving;
    /** Where saving comes from: SAVE_TARGET, SAVE_DEFAULT or SAVE_GOALS. */
    public String savingBasis = SAVE_DEFAULT;
    /** What is left to spend freely (negative when past the income). */
    public long safe;
    /** Days left in the month, today included. */
    public int daysLeft;
    /** safe / daysLeft, never below 0. */
    public long perDay;
    /** The everyday pace so far, per day (from the forecast). */
    public long usualPerDay;

    /** True when there is a number to show. */
    public boolean known() {
        return incomeBasis != null;
    }

    /** "over" (past the income), "tight" (less per day than the usual pace) or "ok". */
    public String status() {
        if (safe < 0) {
            return "over";
        }
        return perDay < usualPerDay ? "tight" : "ok";
    }

    /** Safe to spend for the month of d.today, using the forecast for what is still due. */
    public static SafeToSpend of(UserData d, Forecast f) {
        SafeToSpend s = new SafeToSpend();
        YearMonth month = YearMonth.from(d.today);
        if (d.spendingLimit > 0) {
            s.income = d.spendingLimit;
            s.incomeBasis = FROM_LIMIT;
        } else if (d.income > 0) {
            s.income = d.income;
            s.incomeBasis = FROM_SETTINGS;
        } else {
            long received = averageReceived(d, month);
            if (received > 0) {
                s.income = received;
                s.incomeBasis = FROM_RECEIVED;
            }
        }
        s.spent = f.spentSoFar;
        s.billsDue = f.fixedDue;
        s.billNames = f.dueNames;
        String thisMonth = month.toString();
        String[] names = new String[d.goals.length];
        int n = 0;
        for (int i = 0; i < d.goals.length; i++) {
            Goal g = d.goals[i];
            long forGoal = Math.max(g.monthlyNeeded(d.today), g.savedIn(thisMonth));
            if (forGoal > 0) {
                s.goalsMonth += forGoal;
                names[n++] = g.getName();
            }
        }
        s.goalNames = new String[Math.min(5, n)];
        for (int i = 0; i < s.goalNames.length; i++) {
            s.goalNames[i] = names[i];
        }
        s.daysLeft = month.lengthOfMonth() - d.today.getDayOfMonth() + 1;
        s.usualPerDay = f.dailyRate;
        s.target = d.savingsTarget >= 0 ? d.savingsTarget : s.income * DEFAULT_PERCENT / 100;
        s.savingBasis = d.savingsTarget >= 0 ? SAVE_TARGET : SAVE_DEFAULT;
        s.saving = s.target;
        if (FROM_LIMIT.equals(s.incomeBasis)) {
            s.saving = 0;
            s.savingBasis = SAVE_NONE;
        } else if (s.goalsMonth > s.target) {
            s.saving = s.goalsMonth;
            s.savingBasis = SAVE_GOALS;
        }
        if (s.known()) {
            s.safe = s.income - s.saving - s.spent - s.billsDue;
            s.perDay = Math.max(0, s.safe) / s.daysLeft;
        }
        return s;
    }

    /**
     * The average money received per month over the last three full months that had any: salary,
     * other income and money from other people. Refunds and own-account moves are left out.
     */
    static long averageReceived(UserData d, YearMonth month) {
        long sum = 0;
        int months = 0;
        for (int back = 1; back <= 3; back++) {
            String m = month.minusMonths(back).toString();
            long got = 0;
            for (int i = 0; i < d.mine.length; i++) {
                Transaction t = d.mine[i];
                if (t != null && "INCOME".equals(t.getType()) && !Category.REFUND.equals(t.getCategory())
                        && t.getDate() != null && t.getDate().startsWith(m)) {
                    got += t.getAmountSen();
                }
            }
            if (got > 0) {
                sum += got;
                months++;
            }
        }
        return months == 0 ? 0 : sum / months;
    }
}
