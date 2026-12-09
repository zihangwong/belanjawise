package belanjawise.web;

import java.time.YearMonth;

import belanjawise.Category;
import belanjawise.Goal;
import belanjawise.Transaction;

/**
 * How much the user can still spend freely this month, worked out in Java from their own data:
 *
 *   income - spent so far - bills and subscriptions still due - this month's goal savings still to put aside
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

    /** "settings", "received", or null when there is no income to start from. */
    public String incomeBasis;
    /** The monthly income used, in sen. */
    public long income;
    /** Spent this month up to today. */
    public long spent;
    /** Bills and subscriptions still expected this month. */
    public long billsDue;
    /** Their names (up to 5). */
    public String[] billNames = new String[0];
    /** This month's goal savings still to put aside. */
    public long goalsDue;
    /** The goals behind goalsDue (up to 5). */
    public String[] goalNames = new String[0];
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
        if (d.income > 0) {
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
            long still = Math.max(0, g.monthlyNeeded(d.today) - g.savedIn(thisMonth));
            if (still > 0) {
                s.goalsDue += still;
                names[n++] = g.getName();
            }
        }
        s.goalNames = new String[Math.min(5, n)];
        for (int i = 0; i < s.goalNames.length; i++) {
            s.goalNames[i] = names[i];
        }
        s.daysLeft = month.lengthOfMonth() - d.today.getDayOfMonth() + 1;
        s.usualPerDay = f.dailyRate;
        if (s.known()) {
            s.safe = s.income - s.spent - s.billsDue - s.goalsDue;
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
