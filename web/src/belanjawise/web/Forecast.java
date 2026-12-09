package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

import belanjawise.Category;
import belanjawise.MerchantClassifier;
import belanjawise.Transaction;

/**
 * Where this month's spending is heading, worked out in Java from the user's own payments (no AI).
 *
 * Spending so far is split into fixed payments (bills, and merchants that charge every month),
 * one-off big payments (far above the user's usual payment size, so they are not repeated every day)
 * and everyday variable spending. The rest of the month is then: fixed payments still due, plus the
 * everyday pace for the days left. The pace mixes this month with the months before it: early in the
 * month a few days say little, so the history counts more; later this month counts more. The range
 * comes from how much the user's daily spending varies (about 8 in 10 months end inside it).
 */
public class Forecast {

    /** A payment is a one-off when it is at least this many times the usual payment size... */
    static final int ONE_OFF_TIMES = 4;
    /** ...and at least this much (RM150). */
    static final long ONE_OFF_MIN = 15000;
    /** How many earlier months the history uses. */
    static final int HISTORY_MONTHS = 3;
    /** Days of this month that count as much as the history ("prior weight"). */
    static final double PRIOR_DAYS = 7.0;
    /** z for an 80% range. */
    static final double Z80 = 1.2816;

    /** All spending this month up to today. */
    public long spentSoFar;
    /** Of that, bills and payments that come every month. */
    public long fixedSoFar;
    /** Of that, one-off big payments. */
    public long oneOffSoFar;
    /** Of that, everyday spending. */
    public long variableSoFar;
    /** Fixed payments still expected this month (subscriptions not charged yet). */
    public long fixedDue;
    /** Everyday spending per day this month so far. */
    public long thisMonthRate;
    /** Everyday spending per day in the earlier months; -1 when there is no history. */
    public long historyRate = -1;
    /** How many earlier months the history has. */
    public int historyMonths;
    /** The everyday pace used for the rest of the month. */
    public long dailyRate;
    /** Days after today until the month ends. */
    public int daysLeft;
    /** Day of the month today. */
    public int day;
    /** The expected total for the month. */
    public long expected;
    /** The low end of the range. */
    public long low;
    /** The high end of the range. */
    public long high;
    /** The biggest one-off payments this month (up to 3), and their amounts. */
    public String[] oneOffNames = new String[0];
    /** Amounts of oneOffNames. */
    public long[] oneOffAmounts = new long[0];
    /** The subscriptions still expected this month (up to 5 names). */
    public String[] dueNames = new String[0];
    /** The one-off threshold that was used, in sen. */
    public long oneOffThreshold;

    /** The forecast for the month of d.today. */
    public static Forecast of(UserData d) {
        Forecast f = new Forecast();
        LocalDate today = d.today;
        YearMonth month = YearMonth.from(today);
        f.day = today.getDayOfMonth();
        f.daysLeft = month.lengthOfMonth() - f.day;
        LocalDate windowStart = month.minusMonths(HISTORY_MONTHS).atDay(1);

        Insights.Subscription[] subs = d.insights.subscriptions();
        f.oneOffThreshold = oneOffThreshold(d.mine, subs, windowStart, today);

        // this month, split three ways
        String[] names = new String[d.mine.length];
        long[] amounts = new long[d.mine.length];
        int ones = 0;
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            LocalDate when = expenseDate(t);
            if (when == null || when.isAfter(today) || !YearMonth.from(when).equals(month)) {
                continue;
            }
            f.spentSoFar += t.getAmountSen();
            if (isFixed(t, subs)) {
                f.fixedSoFar += t.getAmountSen();
            } else if (t.getAmountSen() >= f.oneOffThreshold) {
                f.oneOffSoFar += t.getAmountSen();
                names[ones] = t.getDescription();
                amounts[ones++] = t.getAmountSen();
            } else {
                f.variableSoFar += t.getAmountSen();
            }
        }
        sortBiggestFirst(names, amounts, ones);
        int keep = Math.min(3, ones);
        f.oneOffNames = new String[keep];
        f.oneOffAmounts = new long[keep];
        for (int i = 0; i < keep; i++) {
            f.oneOffNames[i] = names[i];
            f.oneOffAmounts[i] = amounts[i];
        }

        // fixed payments still due this month
        String[] due = new String[subs.length];
        int dueCount = 0;
        String thisMonth = month.toString();
        String lastDay = month.atEndOfMonth().toString();
        for (int i = 0; i < subs.length; i++) {
            Insights.Subscription s = subs[i];
            if (s.active && !s.lastDate.startsWith(thisMonth) && s.nextExpected.compareTo(lastDay) <= 0) {
                f.fixedDue += s.monthlyCost;
                if (dueCount < 5) {
                    due[dueCount++] = s.displayName;
                }
            }
        }
        f.dueNames = new String[dueCount];
        for (int i = 0; i < dueCount; i++) {
            f.dueNames[i] = due[i];
        }

        // everyday pace: this month and the earlier months, and how much single days vary
        f.thisMonthRate = f.variableSoFar / f.day;
        long historyVariable = 0;
        int historyDays = 0;
        for (int back = 1; back <= HISTORY_MONTHS; back++) {
            YearMonth m = month.minusMonths(back);
            long spent = d.insights.spentBetween(m.atDay(1), m.atEndOfMonth());
            if (spent <= 0) {
                continue;
            }
            f.historyMonths++;
            historyDays += m.lengthOfMonth();
            historyVariable += variableBetween(d.mine, subs, f.oneOffThreshold, m.atDay(1), m.atEndOfMonth());
        }
        if (historyDays > 0) {
            f.historyRate = historyVariable / historyDays;
            double w = f.day / (f.day + PRIOR_DAYS);
            f.dailyRate = Math.round(w * f.thisMonthRate + (1 - w) * f.historyRate);
        } else {
            f.dailyRate = f.thisMonthRate;
        }
        f.expected = f.spentSoFar + f.fixedDue + f.dailyRate * f.daysLeft;

        // the range: the spread of everyday spending per day, over the days we know
        LocalDate first = historyDays > 0 ? month.minusMonths(f.historyMonths).atDay(1) : month.atDay(1);
        double sd = dailySpread(d.mine, subs, f.oneOffThreshold, first, today, month, f.historyMonths);
        long margin = Math.round(Z80 * sd * Math.sqrt(f.daysLeft));
        f.low = Math.max(f.spentSoFar + f.fixedDue, f.expected - margin);
        f.high = f.expected + margin;
        return f;
    }

    /** True for a bill, or a payment to a merchant that charges every month. */
    static boolean isFixed(Transaction t, Insights.Subscription[] subs) {
        if (Category.BILLS.equals(t.getCategory())) {
            return true;
        }
        String norm = MerchantClassifier.normalize(t.getDescription());
        for (int i = 0; i < subs.length; i++) {
            if (subs[i].merchant.equals(norm)) {
                return true;
            }
        }
        return false;
    }

    /**
     * The size from which a payment counts as a one-off: ONE_OFF_TIMES the median everyday payment
     * in the window, and never below ONE_OFF_MIN.
     */
    static long oneOffThreshold(Transaction[] mine, Insights.Subscription[] subs, LocalDate from, LocalDate to) {
        long[] sizes = new long[mine.length];
        int n = 0;
        for (int i = 0; i < mine.length; i++) {
            LocalDate when = expenseDate(mine[i]);
            if (when != null && !when.isBefore(from) && !when.isAfter(to) && !isFixed(mine[i], subs)) {
                sizes[n++] = mine[i].getAmountSen();
            }
        }
        long median = median(sizes, n);
        return Math.max(ONE_OFF_MIN, median * ONE_OFF_TIMES);
    }

    /** The median of the first n values (0 when n is 0); sorts a copy. */
    static long median(long[] values, int n) {
        if (n == 0) {
            return 0;
        }
        long[] v = new long[n];
        for (int i = 0; i < n; i++) {
            v[i] = values[i];
        }
        for (int i = 1; i < n; i++) {
            long key = v[i];
            int j = i - 1;
            while (j >= 0 && v[j] > key) {
                v[j + 1] = v[j];
                j--;
            }
            v[j + 1] = key;
        }
        return n % 2 == 1 ? v[n / 2] : (v[n / 2 - 1] + v[n / 2]) / 2;
    }

    private static long variableBetween(Transaction[] mine, Insights.Subscription[] subs, long threshold, LocalDate from,
                                        LocalDate to) {
        long sum = 0;
        for (int i = 0; i < mine.length; i++) {
            LocalDate when = expenseDate(mine[i]);
            if (when != null && !when.isBefore(from) && !when.isAfter(to) && !isFixed(mine[i], subs)
                    && mine[i].getAmountSen() < threshold) {
                sum += mine[i].getAmountSen();
            }
        }
        return sum;
    }

    /**
     * Standard deviation of everyday spending per day, over every day from first to today (days with
     * no spending count as 0), skipping earlier months that had no spending at all.
     */
    private static double dailySpread(Transaction[] mine, Insights.Subscription[] subs, long threshold, LocalDate first,
                                      LocalDate today, YearMonth month, int historyMonths) {
        int days = (int) (today.toEpochDay() - first.toEpochDay()) + 1;
        if (days < 2) {
            return 0;
        }
        long[] perDay = new long[days];
        for (int i = 0; i < mine.length; i++) {
            LocalDate when = expenseDate(mine[i]);
            if (when != null && !when.isBefore(first) && !when.isAfter(today) && !isFixed(mine[i], subs)
                    && mine[i].getAmountSen() < threshold) {
                perDay[(int) (when.toEpochDay() - first.toEpochDay())] += mine[i].getAmountSen();
            }
        }
        double sum = 0;
        int counted = 0;
        for (int k = 0; k < days; k++) {
            sum += perDay[k];
            counted++;
        }
        double mean = sum / counted;
        double squares = 0;
        for (int k = 0; k < days; k++) {
            squares += (perDay[k] - mean) * (perDay[k] - mean);
        }
        return Math.sqrt(squares / (counted - 1));
    }

    private static void sortBiggestFirst(String[] names, long[] amounts, int n) {
        for (int i = 1; i < n; i++) {
            String name = names[i];
            long amount = amounts[i];
            int j = i - 1;
            while (j >= 0 && amounts[j] < amount) {
                names[j + 1] = names[j];
                amounts[j + 1] = amounts[j];
                j--;
            }
            names[j + 1] = name;
            amounts[j + 1] = amount;
        }
    }

    /** The date of an expense, or null for anything else or an unreadable date. */
    static LocalDate expenseDate(Transaction t) {
        if (t == null || !"EXPENSE".equals(t.getType()) || t.getDate() == null) {
            return null;
        }
        try {
            return LocalDate.parse(t.getDate());
        } catch (RuntimeException e) {
            return null;
        }
    }
}
