package belanjawise.web;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import belanjawise.Category;
import belanjawise.MerchantClassifier;
import belanjawise.PaymentApp;
import belanjawise.Transaction;

/**
 * Works out the dashboard numbers for one user: today vs yesterday, this week vs last week, a
 * forecast for the month, spending per day / week / category / payment app, subscriptions that keep
 * charging, and spending habits that are getting more expensive.
 *
 * Only EXPENSE transactions count as spending. Transfers between the user's own accounts (TRANSFER /
 * INTERNAL) and income are kept apart, so moving money from a bank to an e-wallet is never counted twice.
 * Plain arrays only.
 */
public class Insights {

    /** Names that are almost always subscriptions, matched inside the normalised merchant name. */
    static final String[] SUBSCRIPTION_NAMES = {
        "NETFLIX", "SPOTIFY", "YOUTUBE", "DISNEY", "HOTSTAR", "ICLOUD", "APPLECOM", "APPLE MUSIC", "GOOGLE ONE",
        "GOOGLE STORAGE", "CHATGPT", "OPENAI", "CLAUDE", "ANTHROPIC", "ADOBE", "MICROSOFT 365", "OFFICE 365",
        "CANVA", "VIU", "IQIYI", "PRIME VIDEO", "AMAZON PRIME", "HBO", "ASTRO", "TELEGRAM PREMIUM", "NOTION",
        "DROPBOX", "GITHUB", "DUOLINGO", "GYM", "FITNESS",
    };

    /** A merchant that keeps charging. */
    public static class Subscription {
        /** Normalised merchant name, e.g. "SPOTIFY AB". */
        public String merchant;
        /** The merchant as last written by the user, for display. */
        public String displayName;
        /** The latest amount, taken as the monthly cost. */
        public long monthlyCost;
        /** In how many different months it charged. */
        public int months;
        /** The date of the latest charge. */
        public String lastDate;
        /** The latest charge plus one month. */
        public String nextExpected;
        /** True when it charged in the last 40 days. */
        public boolean active;
        /** The category of the latest charge. */
        public String category;
        /** The payment app of the latest charge. */
        public String app;
    }

    /** A category the user now spends clearly more on than usual. */
    public static class Habit {
        /** Expense category code. */
        public String category;
        /** Spent this month up to today. */
        public long thisMonth;
        /** The usual amount by this day of the month (average of earlier months). */
        public long usual;
        /** How much more, in percent. */
        public long percentMore;
    }

    private final Transaction[] all;
    /** subscriptions(), kept after the first call (callers only read it). */
    private Subscription[] subscriptionsFound;
    private final LocalDate today;
    private final YearMonth month;

    /**
     * @param mine  one user's transactions (null means none)
     * @param today the day the dashboard is for
     */
    public Insights(Transaction[] mine, LocalDate today) {
        this.all = mine == null ? new Transaction[0] : mine;
        this.today = today;
        this.month = YearMonth.from(today);
    }

    // ----- days, weeks, month -----

    /** Spent on one day. */
    public long spentOn(LocalDate day) {
        return spentBetween(day, day);
    }

    /** Spent from start to end, both included. */
    public long spentBetween(LocalDate start, LocalDate end) {
        long sum = 0;
        for (int i = 0; i < all.length; i++) {
            LocalDate d = expenseDate(all[i]);
            if (d != null && !d.isBefore(start) && !d.isAfter(end)) {
                sum += all[i].getAmountSen();
            }
        }
        return sum;
    }

    /** Spent today. */
    public long spentToday() {
        return spentOn(today);
    }

    /** Spent yesterday. */
    public long spentYesterday() {
        return spentOn(today.minusDays(1));
    }

    /** Spent this month up to and including today. */
    public long monthToDate() {
        return spentBetween(month.atDay(1), today);
    }

    /** Average spent per day this month so far. */
    public long averagePerDay() {
        return monthToDate() / today.getDayOfMonth();
    }

    /** At the current pace, what the whole month will cost. */
    public long forecastMonth() {
        return monthToDate() * month.lengthOfMonth() / today.getDayOfMonth();
    }

    /** Last month's total. */
    public long lastMonthTotal() {
        YearMonth last = month.minusMonths(1);
        return spentBetween(last.atDay(1), last.atEndOfMonth());
    }

    /** Last month up to the same day of the month (a fair comparison with monthToDate). */
    public long lastMonthSameDay() {
        YearMonth last = month.minusMonths(1);
        int day = Math.min(today.getDayOfMonth(), last.lengthOfMonth());
        return spentBetween(last.atDay(1), last.atDay(day));
    }

    /** Spending per day of this month; index 0 is the 1st. Days after today are 0. */
    public long[] dailyThisMonth() {
        long[] days = new long[month.lengthOfMonth()];
        for (int i = 0; i < all.length; i++) {
            LocalDate d = expenseDate(all[i]);
            if (d != null && YearMonth.from(d).equals(month) && !d.isAfter(today)) {
                days[d.getDayOfMonth() - 1] += all[i].getAmountSen();
            }
        }
        return days;
    }

    /** Monday of this week. */
    private LocalDate weekStart() {
        return today.minusDays(today.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue());
    }

    /** This week (from Monday) up to today. */
    public long thisWeekToDate() {
        return spentBetween(weekStart(), today);
    }

    /** Last week from Monday up to the same weekday as today. */
    public long lastWeekSamePeriod() {
        return spentBetween(weekStart().minusWeeks(1), today.minusWeeks(1));
    }

    /** The whole of last week, Monday to Sunday. */
    public long lastWeekTotal() {
        return spentBetween(weekStart().minusWeeks(1), weekStart().minusDays(1));
    }

    /** Totals of the last n weeks, oldest first; the last one is this week so far. */
    public long[] weeklyTotals(int n) {
        long[] totals = new long[n];
        LocalDate start = weekStart().minusWeeks(n - 1);
        for (int w = 0; w < n; w++) {
            LocalDate from = start.plusWeeks(w);
            LocalDate to = w == n - 1 ? today : from.plusDays(6);
            totals[w] = spentBetween(from, to);
        }
        return totals;
    }

    /** "7 Dec" style labels (the Monday) for weeklyTotals(n). */
    public String[] weekLabels(int n) {
        String[] labels = new String[n];
        LocalDate start = weekStart().minusWeeks(n - 1);
        for (int w = 0; w < n; w++) {
            LocalDate d = start.plusWeeks(w);
            String m = d.getMonth().toString();
            labels[w] = d.getDayOfMonth() + " " + m.charAt(0) + m.substring(1, 3).toLowerCase();
        }
        return labels;
    }

    /** Income received this month so far. */
    public long receivedMonthToDate() {
        return sumOfType("INCOME");
    }

    /** Money moved between the user's own accounts this month (not spending, not income). */
    public long internalMonthToDate() {
        return sumOfType("TRANSFER");
    }

    private long sumOfType(String type) {
        long sum = 0;
        for (int i = 0; i < all.length; i++) {
            LocalDate d = dateOf(all[i]);
            if (d != null && type.equals(all[i].getType()) && YearMonth.from(d).equals(month) && !d.isAfter(today)) {
                sum += all[i].getAmountSen();
            }
        }
        return sum;
    }

    // ----- categories and apps -----

    /** This month's spending per category, in the order of Category.EXPENSE. */
    public long[] categoryMonthToDate() {
        long[] sums = new long[Category.EXPENSE.length];
        for (int i = 0; i < all.length; i++) {
            LocalDate d = expenseDate(all[i]);
            if (d != null && YearMonth.from(d).equals(month) && !d.isAfter(today)) {
                int c = indexOf(Category.EXPENSE, all[i].getCategory());
                if (c >= 0) {
                    sums[c] += all[i].getAmountSen();
                }
            }
        }
        return sums;
    }

    /** This month's spending paid through one app. */
    public long appSpent(String app) {
        long sum = 0;
        for (int i = 0; i < all.length; i++) {
            if (inThisMonthExpense(all[i]) && app.equals(all[i].getSource())) {
                sum += all[i].getAmountSen();
            }
        }
        return sum;
    }

    /** This month's number of payments through one app. */
    public int appCount(String app) {
        int count = 0;
        for (int i = 0; i < all.length; i++) {
            if (inThisMonthExpense(all[i]) && app.equals(all[i].getSource())) {
                count++;
            }
        }
        return count;
    }

    /** The app with the most money spent this month, or null when nothing was spent. */
    public String topAppByAmount() {
        String best = null;
        long bestAmount = 0;
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            long amount = appSpent(PaymentApp.ALL[i]);
            if (amount > bestAmount) {
                best = PaymentApp.ALL[i];
                bestAmount = amount;
            }
        }
        return best;
    }

    /** The app used for the most payments this month, or null. */
    public String topAppByCount() {
        String best = null;
        int bestCount = 0;
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            int count = appCount(PaymentApp.ALL[i]);
            if (count > bestCount) {
                best = PaymentApp.ALL[i];
                bestCount = count;
            }
        }
        return best;
    }

    // ----- habits -----

    /**
     * Categories where this month so far is at least 25% and RM20 above the usual amount by the same
     * day, averaged over the up to three previous months that have any spending. Biggest rise first.
     */
    public Habit[] risingHabits() {
        YearMonth[] previous = new YearMonth[3];
        int count = 0;
        for (int back = 1; back <= 3; back++) {
            YearMonth m = month.minusMonths(back);
            if (spentBetween(m.atDay(1), m.atEndOfMonth()) > 0) {
                previous[count++] = m;
            }
        }
        if (count == 0) {
            return new Habit[0];
        }
        Habit[] found = new Habit[Category.EXPENSE.length];
        int n = 0;
        long[] now = categoryMonthToDate();
        for (int c = 0; c < Category.EXPENSE.length; c++) {
            long usualSum = 0;
            for (int p = 0; p < count; p++) {
                int day = Math.min(today.getDayOfMonth(), previous[p].lengthOfMonth());
                usualSum += categoryBetween(Category.EXPENSE[c], previous[p].atDay(1), previous[p].atDay(day));
            }
            long usual = usualSum / count;
            if (usual > 0 && now[c] * 100 >= usual * 125 && now[c] - usual >= 2000) {
                Habit h = new Habit();
                h.category = Category.EXPENSE[c];
                h.thisMonth = now[c];
                h.usual = usual;
                h.percentMore = (now[c] - usual) * 100 / usual;
                found[n++] = h;
            }
        }
        Habit[] result = new Habit[n];
        for (int i = 0; i < n; i++) {
            result[i] = found[i];
        }
        // biggest rise in ringgit first (insertion sort)
        for (int i = 1; i < n; i++) {
            Habit key = result[i];
            int j = i - 1;
            while (j >= 0 && result[j].thisMonth - result[j].usual < key.thisMonth - key.usual) {
                result[j + 1] = result[j];
                j--;
            }
            result[j + 1] = key;
        }
        return result;
    }

    private long categoryBetween(String category, LocalDate start, LocalDate end) {
        long sum = 0;
        for (int i = 0; i < all.length; i++) {
            LocalDate d = expenseDate(all[i]);
            if (d != null && category.equals(all[i].getCategory()) && !d.isBefore(start) && !d.isAfter(end)) {
                sum += all[i].getAmountSen();
            }
        }
        return sum;
    }

    // ----- subscriptions -----

    /**
     * Merchants that keep charging: a known subscription name (Netflix, Spotify, iCloud, a gym...), or
     * the same merchant charging once a month, in at least two different months, on about the same
     * day (within 5 days) and with amounts within 15% of each other. Transfers to people never count.
     * Still charging first, then highest monthly cost.
     */
    public Subscription[] subscriptions() {
        if (subscriptionsFound == null) {
            subscriptionsFound = findSubscriptions();
        }
        return subscriptionsFound;
    }

    private Subscription[] findSubscriptions() {
        // Group the expenses by normalised merchant, in parallel arrays.
        String[] names = new String[all.length];
        long[] minAmount = new long[all.length];
        long[] maxAmount = new long[all.length];
        int[] charges = new int[all.length];
        String[][] monthsSeen = new String[all.length][];
        int[] monthCount = new int[all.length];
        Transaction[] latest = new Transaction[all.length];
        int[] firstDay = new int[all.length];
        int[] lastDay = new int[all.length];
        boolean[] toPeople = new boolean[all.length];
        int groups = 0;
        for (int i = 0; i < all.length; i++) {
            if (expenseDate(all[i]) == null || expenseDate(all[i]).isAfter(today)) {
                continue;
            }
            String name = MerchantClassifier.normalize(all[i].getDescription());
            if (name.isEmpty()) {
                continue;
            }
            int g = indexOf(names, name, groups);
            if (g < 0) {
                g = groups++;
                names[g] = name;
                minAmount[g] = Long.MAX_VALUE;
                monthsSeen[g] = new String[all.length];
                firstDay[g] = 32;
            }
            int dom = expenseDate(all[i]).getDayOfMonth();
            firstDay[g] = Math.min(firstDay[g], dom);
            lastDay[g] = Math.max(lastDay[g], dom);
            if (Category.TRANSFER_OUT.equals(all[i].getCategory())) {
                toPeople[g] = true;
            }
            long amount = all[i].getAmountSen();
            minAmount[g] = Math.min(minAmount[g], amount);
            maxAmount[g] = Math.max(maxAmount[g], amount);
            charges[g]++;
            String ym = all[i].getDate().substring(0, 7);
            if (indexOf(monthsSeen[g], ym, monthCount[g]) < 0) {
                monthsSeen[g][monthCount[g]++] = ym;
            }
            if (latest[g] == null || all[i].getDate().compareTo(latest[g].getDate()) >= 0) {
                latest[g] = all[i];
            }
        }

        Subscription[] found = new Subscription[groups];
        int n = 0;
        for (int g = 0; g < groups; g++) {
            boolean known = isKnownSubscription(names[g]);
            boolean steady = maxAmount[g] * 100 <= minAmount[g] * 115;
            boolean oncePerMonth = charges[g] <= monthCount[g];
            boolean sameDay = lastDay[g] - firstDay[g] <= 5;
            boolean recurring = monthCount[g] >= 2 && steady && oncePerMonth && sameDay && !toPeople[g];
            if (!known && !recurring) {
                continue;
            }
            Subscription s = new Subscription();
            LocalDate last = LocalDate.parse(latest[g].getDate());
            s.merchant = names[g];
            s.displayName = latest[g].getDescription();
            s.monthlyCost = latest[g].getAmountSen();
            s.months = monthCount[g];
            s.lastDate = latest[g].getDate();
            s.nextExpected = last.plusMonths(1).toString();
            s.active = !last.isBefore(today.minusDays(40));
            s.category = latest[g].getCategory();
            s.app = latest[g].getSource();
            found[n++] = s;
        }
        Subscription[] result = new Subscription[n];
        for (int i = 0; i < n; i++) {
            result[i] = found[i];
        }
        // active first, then highest monthly cost (insertion sort)
        for (int i = 1; i < n; i++) {
            Subscription key = result[i];
            int j = i - 1;
            while (j >= 0 && comesAfter(result[j], key)) {
                result[j + 1] = result[j];
                j--;
            }
            result[j + 1] = key;
        }
        return result;
    }

    /** Sum of the monthly cost of the subscriptions that are still charging. */
    public long activeSubscriptionsMonthly() {
        Subscription[] subs = subscriptions();
        long sum = 0;
        for (int i = 0; i < subs.length; i++) {
            if (subs[i].active) {
                sum += subs[i].monthlyCost;
            }
        }
        return sum;
    }

    // ----- safe to spend -----

    /**
     * Subscriptions still to charge this month: still charging, not charged yet this month, and
     * expected by the month's last day. Their latest amount each.
     */
    public long subscriptionsDueThisMonth() {
        Subscription[] subs = subscriptions();
        String thisMonth = month.toString();
        String lastDay = month.atEndOfMonth().toString();
        long sum = 0;
        for (int i = 0; i < subs.length; i++) {
            Subscription s = subs[i];
            if (s.active && s.lastDate != null && !s.lastDate.startsWith(thisMonth) && s.nextExpected != null
                    && s.nextExpected.compareTo(lastDay) <= 0) {
                sum += s.monthlyCost;
            }
        }
        return sum;
    }

    /**
     * What is left to spend freely this month: the monthly income, minus what is already spent, minus
     * the subscriptions still to charge. Negative when spending is already past the income. An estimate
     * from the payments the app has captured, not a bank balance.
     */
    public long safeToSpend(long monthlyIncome) {
        return monthlyIncome - monthToDate() - subscriptionsDueThisMonth();
    }

    /** Days left in the month, today included. */
    public int daysLeftInMonth() {
        return month.lengthOfMonth() - today.getDayOfMonth() + 1;
    }

    /** True when a should be listed after b. */
    private static boolean comesAfter(Subscription a, Subscription b) {
        if (a.active != b.active) {
            return !a.active;
        }
        return a.monthlyCost < b.monthlyCost;
    }

    /** True when the normalised name contains a well-known subscription name. */
    static boolean isKnownSubscription(String normalised) {
        for (int i = 0; i < SUBSCRIPTION_NAMES.length; i++) {
            if (normalised.contains(SUBSCRIPTION_NAMES[i])) {
                return true;
            }
        }
        return false;
    }

    // ----- helpers -----

    /** The date of an expense, or null when it is not an expense or the date is unreadable. */
    private static LocalDate expenseDate(Transaction t) {
        return t != null && "EXPENSE".equals(t.getType()) ? dateOf(t) : null;
    }

    private static LocalDate dateOf(Transaction t) {
        if (t == null) {
            return null;
        }
        try {
            return LocalDate.parse(t.getDate());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private boolean inThisMonthExpense(Transaction t) {
        LocalDate d = expenseDate(t);
        return d != null && YearMonth.from(d).equals(month) && !d.isAfter(today);
    }

    private static int indexOf(String[] items, String value) {
        return indexOf(items, value, items.length);
    }

    private static int indexOf(String[] items, String value, int count) {
        for (int i = 0; i < count; i++) {
            if (value.equals(items[i])) {
                return i;
            }
        }
        return -1;
    }
}
