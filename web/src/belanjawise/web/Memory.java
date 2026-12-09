package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

import belanjawise.MerchantClassifier;
import belanjawise.Transaction;

/**
 * Financial memory: what BelanjaWise remembers from the user's own records, so the present can be
 * compared with the past. The most and least expensive months, the same month last year, the usual
 * month, the biggest payment, the shop visited most and the longest run of days without spending.
 * Every fact comes with its date and amount; nothing is guessed.
 */
public class Memory {

    /** The most expensive full month before this one (yyyy-MM), or null. */
    public String highestMonth;
    /** What it cost. */
    public long highestTotal;
    /** The least expensive full month before this one that had spending, or null. */
    public String lowestMonth;
    /** What it cost. */
    public long lowestTotal;
    /** Months before this one that had spending. */
    public int monthsKnown;
    /** The average of the last (up to) 6 months that had spending. */
    public long averageMonth;
    /** How many months the average covers. */
    public int averageMonths;
    /** The same month last year (spent by the same day), or -1 when there is no data for it. */
    public long sameDayLastYear = -1;
    /** This month so far. */
    public long thisMonthSoFar;
    /** The biggest payment ever recorded, or null. */
    public Transaction biggest;
    /** The shop paid most often in the last 90 days, or null. */
    public String topShop;
    /** How many times. */
    public int topShopCount;
    /** How much in total. */
    public long topShopTotal;
    /** The longest run of days without spending in the last 90 days (0 when none). */
    public int longestNoSpend;
    /** The last day of that run. */
    public LocalDate noSpendEnd;

    /** What the records say, as of d.today. */
    public static Memory of(UserData d) {
        Memory m = new Memory();
        YearMonth now = YearMonth.from(d.today);
        m.thisMonthSoFar = d.insights.monthToDate();

        // month totals, from the earliest month with a payment
        YearMonth earliest = now;
        for (int i = 0; i < d.mine.length; i++) {
            LocalDate when = Forecast.expenseDate(d.mine[i]);
            if (when != null && YearMonth.from(when).isBefore(earliest)) {
                earliest = YearMonth.from(when);
            }
        }
        long recentSum = 0;
        for (YearMonth ym = now.minusMonths(1); !ym.isBefore(earliest); ym = ym.minusMonths(1)) {
            long total = d.insights.spentBetween(ym.atDay(1), ym.atEndOfMonth());
            if (total <= 0) {
                continue;
            }
            m.monthsKnown++;
            if (m.highestMonth == null || total > m.highestTotal) {
                m.highestMonth = ym.toString();
                m.highestTotal = total;
            }
            if (m.lowestMonth == null || total < m.lowestTotal) {
                m.lowestMonth = ym.toString();
                m.lowestTotal = total;
            }
            if (m.averageMonths < 6) {
                recentSum += total;
                m.averageMonths++;
            }
        }
        m.averageMonth = m.averageMonths == 0 ? 0 : recentSum / m.averageMonths;
        YearMonth lastYear = now.minusYears(1);
        if (d.insights.spentBetween(lastYear.atDay(1), lastYear.atEndOfMonth()) > 0) {
            int day = Math.min(d.today.getDayOfMonth(), lastYear.lengthOfMonth());
            m.sameDayLastYear = d.insights.spentBetween(lastYear.atDay(1), lastYear.atDay(day));
        }

        // the biggest payment, the shop visited most, and days without spending
        LocalDate since = d.today.minusDays(89);
        String[] shops = new String[d.mine.length];
        String[] shown = new String[d.mine.length];
        int[] counts = new int[d.mine.length];
        long[] totals = new long[d.mine.length];
        int groups = 0;
        boolean[] spentOn = new boolean[90];
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            LocalDate when = Forecast.expenseDate(t);
            if (when == null || when.isAfter(d.today)) {
                continue;
            }
            if (m.biggest == null || t.getAmountSen() > m.biggest.getAmountSen()) {
                m.biggest = t;
            }
            if (when.isBefore(since)) {
                continue;
            }
            spentOn[(int) (when.toEpochDay() - since.toEpochDay())] = true;
            String name = MerchantClassifier.normalize(t.getDescription());
            if (name.isEmpty()) {
                continue;
            }
            int g = -1;
            for (int k = 0; k < groups; k++) {
                if (shops[k].equals(name)) {
                    g = k;
                    break;
                }
            }
            if (g < 0) {
                g = groups++;
                shops[g] = name;
                shown[g] = t.getDescription();
            }
            counts[g]++;
            totals[g] += t.getAmountSen();
        }
        for (int g = 0; g < groups; g++) {
            if (counts[g] >= 2 && (m.topShop == null || counts[g] > m.topShopCount
                    || counts[g] == m.topShopCount && totals[g] > m.topShopTotal)) {
                m.topShop = shown[g];
                m.topShopCount = counts[g];
                m.topShopTotal = totals[g];
            }
        }
        // only count runs inside the time the user has records for
        LocalDate first = since;
        boolean any = false;
        for (int i = 0; i < 90; i++) {
            if (spentOn[i]) {
                first = since.plusDays(i);
                any = true;
                break;
            }
        }
        int run = 0;
        for (int i = (int) (first.toEpochDay() - since.toEpochDay()); any && i < 90; i++) {
            run = spentOn[i] ? 0 : run + 1;
            if (run > m.longestNoSpend) {
                m.longestNoSpend = run;
                m.noSpendEnd = since.plusDays(i);
            }
        }
        return m;
    }
}
