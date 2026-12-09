package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.Income;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import belanjawise.Transfer;

/**
 * Tests for the web dashboard's Insights (no network, no files). Run with web/test.sh or
 * web/test.ps1; prints PASSED n, FAILED m and exits 1 when anything fails.
 */
public class InsightsTest {

    private static int passed = 0;
    private static int failed = 0;
    private static int nextId = 1;

    /** Runs every check. */
    public static void main(String[] args) {
        forecastAndToday();
        weekComparison();
        transfersAndIncomeAreNotSpending();
        appsUsedMost();
        subscriptionsAreFound();
        risingHabits();
        safeToSpend();
        emptyDataNeverFails();
        splitBlocksAndOwnTransfers();
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // 2026-12-10 is a Thursday.
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static Transaction ex(String date, long sen, String category, String merchant, String app) {
        return new Expense(nextId++, "ali", date, sen, category, merchant, app);
    }

    private static void forecastAndToday() {
        Transaction[] t = {
            ex("2026-12-01", 10000, Category.FOOD, "A", PaymentApp.TNG),
            ex("2026-12-09", 2000, Category.FOOD, "B", PaymentApp.TNG),
            ex("2026-12-10", 3000, Category.FOOD, "C", PaymentApp.TNG),
            ex("2026-11-05", 9000, Category.FOOD, "D", PaymentApp.TNG),
            ex("2026-11-20", 9000, Category.FOOD, "E", PaymentApp.TNG),
        };
        Insights in = new Insights(t, TODAY);
        equal("month to date", 15000, in.monthToDate());
        equal("forecast = 150 / 10 days * 31", 46500, in.forecastMonth());
        equal("last month total", 18000, in.lastMonthTotal());
        equal("last month by the same day", 9000, in.lastMonthSameDay());
        equal("today", 3000, in.spentToday());
        equal("yesterday", 2000, in.spentYesterday());
        equal("average per day so far", 1500, in.averagePerDay());
        long[] daily = in.dailyThisMonth();
        equal("31 days in December", 31, daily.length);
        equal("day 1", 10000, daily[0]);
        equal("day 10", 3000, daily[9]);
    }

    private static void weekComparison() {
        Transaction[] t = {
            ex("2026-12-07", 1000, Category.FOOD, "Mon", PaymentApp.TNG),   // this week Monday
            ex("2026-12-10", 2000, Category.FOOD, "Thu", PaymentApp.TNG),   // this week Thursday
            ex("2026-11-30", 500, Category.FOOD, "Mon", PaymentApp.TNG),    // last week Monday
            ex("2026-12-03", 700, Category.FOOD, "Thu", PaymentApp.TNG),    // last week Thursday
            ex("2026-12-05", 4000, Category.FOOD, "Sat", PaymentApp.TNG),   // last week Saturday
        };
        Insights in = new Insights(t, TODAY);
        equal("this week so far", 3000, in.thisWeekToDate());
        equal("last week, same days", 1200, in.lastWeekSamePeriod());
        equal("last week, whole", 5200, in.lastWeekTotal());
        long[] weeks = in.weeklyTotals(4);
        equal("4 weeks", 4, weeks.length);
        equal("newest week is this week", 3000, weeks[3]);
        equal("week before", 5200, weeks[2]);
        equal("week label", "7 Dec", in.weekLabels(4)[3]);
    }

    private static void transfersAndIncomeAreNotSpending() {
        Transaction[] t = {
            ex("2026-12-02", 1000, Category.FOOD, "A", PaymentApp.TNG),
            new Transfer(nextId++, "ali", "2026-12-02", 50000, Category.INTERNAL, "Reload", PaymentApp.MAE),
            new Income(nextId++, "ali", "2026-12-03", 300000, Category.OTHER_INCOME, "Salary", PaymentApp.MAE),
        };
        Insights in = new Insights(t, TODAY);
        equal("transfer not spending", 1000, in.monthToDate());
        equal("income counted as received", 300000, in.receivedMonthToDate());
        equal("transfer counted separately", 50000, in.internalMonthToDate());
    }

    private static void appsUsedMost() {
        Transaction[] t = {
            ex("2026-12-02", 1000, Category.FOOD, "A", PaymentApp.TNG),
            ex("2026-12-03", 1000, Category.FOOD, "B", PaymentApp.TNG),
            ex("2026-12-04", 1000, Category.FOOD, "C", PaymentApp.TNG),
            ex("2026-12-05", 9000, Category.SHOPPING, "D", PaymentApp.SHOPEEPAY),
            ex("2026-11-05", 99000, Category.SHOPPING, "Old", PaymentApp.CIMB),
        };
        Insights in = new Insights(t, TODAY);
        equal("most money through", PaymentApp.SHOPEEPAY, in.topAppByAmount());
        equal("most payments through", PaymentApp.TNG, in.topAppByCount());
        equal("TNG count", 3, in.appCount(PaymentApp.TNG));
        equal("ShopeePay amount", 9000, in.appSpent(PaymentApp.SHOPEEPAY));
        equal("last month's app not counted", 0, in.appSpent(PaymentApp.CIMB));
    }

    private static void subscriptionsAreFound() {
        Transaction[] t = {
            // Spotify: same amount three months running -> recurring
            ex("2026-10-03", 1590, Category.ENTERTAINMENT, "Spotify AB", PaymentApp.CIMB),
            ex("2026-11-03", 1590, Category.ENTERTAINMENT, "Spotify AB", PaymentApp.CIMB),
            ex("2026-12-03", 1590, Category.ENTERTAINMENT, "Spotify AB", PaymentApp.CIMB),
            // Netflix: known service, seen once
            ex("2026-12-05", 5500, Category.ENTERTAINMENT, "NETFLIX.COM", PaymentApp.CIMB),
            // A gym charged two months, same amount -> recurring
            ex("2026-11-01", 9900, Category.OTHER, "Anytime Fitness", PaymentApp.MAE),
            ex("2026-12-01", 9900, Category.OTHER, "Anytime Fitness", PaymentApp.MAE),
            // Groceries every month but different amounts -> not a subscription
            ex("2026-10-10", 4500, Category.SHOPPING, "99 Speedmart", PaymentApp.TNG),
            ex("2026-11-10", 12000, Category.SHOPPING, "99 Speedmart", PaymentApp.TNG),
            ex("2026-12-08", 3000, Category.SHOPPING, "99 Speedmart", PaymentApp.TNG),
            // Cinema now and then, same ticket price, but on different days -> not a subscription
            ex("2026-10-03", 2800, Category.ENTERTAINMENT, "GSC Cinemas", PaymentApp.TNG),
            ex("2026-11-21", 2800, Category.ENTERTAINMENT, "GSC Cinemas", PaymentApp.TNG),
            ex("2026-12-06", 2800, Category.ENTERTAINMENT, "GSC Cinemas", PaymentApp.TNG),
            // Monthly money to family -> a transfer to people, not a subscription
            ex("2026-10-25", 5000, Category.TRANSFER_OUT, "Transfer to Mak", PaymentApp.MAE),
            ex("2026-11-25", 5000, Category.TRANSFER_OUT, "Transfer to Mak", PaymentApp.MAE),
            // Old cancelled subscription: last charge in August
            ex("2026-07-15", 2990, Category.ENTERTAINMENT, "Disney+ Hotstar", PaymentApp.CIMB),
            ex("2026-08-15", 2990, Category.ENTERTAINMENT, "Disney+ Hotstar", PaymentApp.CIMB),
        };
        Insights in = new Insights(t, TODAY);
        Insights.Subscription[] subs = in.subscriptions();
        equal("four subscriptions", 4, subs.length);
        equal("most expensive first", "ANYTIME FITNESS", subs[0].merchant);
        Insights.Subscription spotify = find(subs, "SPOTIFY AB");
        isTrue("spotify found", spotify != null);
        if (spotify != null) {
            equal("spotify monthly", 1590, spotify.monthlyCost);
            equal("spotify months", 3, spotify.months);
            isTrue("spotify active", spotify.active);
            equal("spotify next charge", "2027-01-03", spotify.nextExpected);
        }
        Insights.Subscription netflix = find(subs, "NETFLIXCOM");
        isTrue("netflix found by name", netflix != null || find(subs, "NETFLIX.COM") != null);
        Insights.Subscription disney = find(subs, "DISNEY+ HOTSTAR");
        isTrue("disney found", disney != null);
        if (disney != null) {
            isTrue("disney no longer active", !disney.active);
        }
        isTrue("groceries are not a subscription", find(subs, "99 SPEEDMART") == null);
        isTrue("cinema on different days is not a subscription", find(subs, "GSC CINEMAS") == null);
        isTrue("money to family is not a subscription", find(subs, "TRANSFER TO MAK") == null);
        equal("active monthly total", 1590 + 5500 + 9900, in.activeSubscriptionsMonthly());
    }

    private static void risingHabits() {
        Transaction[] t = {
            // Food: usually RM100 by the 10th, this month RM300 -> rising
            ex("2026-09-05", 10000, Category.FOOD, "A", PaymentApp.TNG),
            ex("2026-10-05", 10000, Category.FOOD, "A", PaymentApp.TNG),
            ex("2026-11-05", 10000, Category.FOOD, "A", PaymentApp.TNG),
            ex("2026-12-05", 30000, Category.FOOD, "A", PaymentApp.TNG),
            // Transport: steady every month -> not rising
            ex("2026-09-06", 5000, Category.TRANSPORT, "Grab", PaymentApp.GRABPAY),
            ex("2026-10-06", 5000, Category.TRANSPORT, "Grab", PaymentApp.GRABPAY),
            ex("2026-11-06", 5000, Category.TRANSPORT, "Grab", PaymentApp.GRABPAY),
            ex("2026-12-06", 5200, Category.TRANSPORT, "Grab", PaymentApp.GRABPAY),
            // Shopping: +150% but only RM15 more -> too small to mention
            ex("2026-09-07", 1000, Category.SHOPPING, "X", PaymentApp.TNG),
            ex("2026-10-07", 1000, Category.SHOPPING, "X", PaymentApp.TNG),
            ex("2026-11-07", 1000, Category.SHOPPING, "X", PaymentApp.TNG),
            ex("2026-12-07", 2500, Category.SHOPPING, "X", PaymentApp.TNG),
        };
        Insights in = new Insights(t, TODAY);
        Insights.Habit[] habits = in.risingHabits();
        equal("one rising habit", 1, habits.length);
        if (habits.length == 1) {
            equal("food is rising", Category.FOOD, habits[0].category);
            equal("this month so far", 30000, habits[0].thisMonth);
            equal("usual by this day", 10000, habits[0].usual);
            equal("percent more", 200, habits[0].percentMore);
        }
        Insights fresh = new Insights(new Transaction[] {ex("2026-12-05", 99999, Category.FOOD, "A", PaymentApp.TNG)}, TODAY);
        equal("no history, no habit warnings", 0, fresh.risingHabits().length);
    }

    private static void safeToSpend() {
        Transaction[] t = {
            // Netflix last charged 20 Nov -> due again 20 Dec, still to come
            ex("2026-10-20", 5500, Category.ENTERTAINMENT, "NETFLIX.COM", PaymentApp.CIMB),
            ex("2026-11-20", 5500, Category.ENTERTAINMENT, "NETFLIX.COM", PaymentApp.CIMB),
            // Spotify already charged this month -> part of spent, not still to come
            ex("2026-11-03", 1590, Category.ENTERTAINMENT, "Spotify AB", PaymentApp.CIMB),
            ex("2026-12-03", 1590, Category.ENTERTAINMENT, "Spotify AB", PaymentApp.CIMB),
            // cancelled in August -> not due
            ex("2026-07-15", 2990, Category.ENTERTAINMENT, "Disney+ Hotstar", PaymentApp.CIMB),
            ex("2026-08-15", 2990, Category.ENTERTAINMENT, "Disney+ Hotstar", PaymentApp.CIMB),
            ex("2026-12-02", 10000, Category.FOOD, "Mamak", PaymentApp.TNG),
            ex("2026-12-08", 5000, Category.FOOD, "Kopitiam", PaymentApp.TNG),
            // moving money to an e-wallet is not spending
            new Transfer(nextId++, "ali", "2026-12-04", 20000, Category.INTERNAL, "Reload", PaymentApp.MAE),
        };
        Insights in = new Insights(t, TODAY);
        equal("bills still to come", 5500L, in.subscriptionsDueThisMonth());
        equal("safe to spend", 100000L - 16590 - 5500, in.safeToSpend(100000));
        equal("days left, today included", 22, in.daysLeftInMonth());
        isTrue("past the income is negative", in.safeToSpend(20000) < 0);
        equal("nothing at all", 50000L, new Insights(null, TODAY).safeToSpend(50000));
    }

    private static void emptyDataNeverFails() {
        Insights in = new Insights(new Transaction[0], TODAY);
        equal("empty forecast", 0, in.forecastMonth());
        equal("empty subscriptions", 0, in.subscriptions().length);
        equal("empty top app", null, in.topAppByAmount());
        Insights nulls = new Insights(null, TODAY);
        equal("null data", 0, nulls.monthToDate());
        Insights firstDay = new Insights(new Transaction[] {ex("2026-12-01", 500, Category.FOOD, "A", PaymentApp.TNG)},
                LocalDate.of(2026, 12, 1));
        equal("first day forecast", 15500, firstDay.forecastMonth());
    }

    private static void splitBlocksAndOwnTransfers() {
        equal("blocks", 2, WebLedger.splitBlocks("a\nb\n\n\nc").length);
        isTrue("own account is internal", WebLedger.isOwnTransfer("Transfer RM500.00 to own account CIMB"));
        isTrue("bank to TNG is internal", WebLedger.isOwnTransfer("You have transferred RM100.00 to Touch 'n Go eWallet"));
        isTrue("paying a shop is not internal", !WebLedger.isOwnTransfer("Payment of RM12.00 to Restoran Ali"));
    }

    private static Insights.Subscription find(Insights.Subscription[] subs, String merchant) {
        for (int i = 0; i < subs.length; i++) {
            if (subs[i].merchant.equals(merchant)) {
                return subs[i];
            }
        }
        return null;
    }

    private static void equal(String name, Object expected, Object actual) {
        boolean same = expected instanceof Number && actual instanceof Number
                ? expected.toString().equals(actual.toString())
                : expected == null ? actual == null : expected.equals(actual);
        if (same) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL  " + name + ": expected <" + expected + "> but got <" + actual + ">");
        }
    }

    private static void isTrue(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }
}
