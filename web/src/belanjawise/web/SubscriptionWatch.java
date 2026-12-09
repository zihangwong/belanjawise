package belanjawise.web;

import java.time.LocalDate;

import belanjawise.MerchantClassifier;
import belanjawise.Transaction;

/**
 * Watches the user's subscriptions (found by Insights from charges that repeat every month): a price
 * that went up since the charge before, and a charge that did not come when it was due (cancelled, or
 * paid from a card or app BelanjaWise does not see), and the charges due in the next few days. All
 * from the user's own payments.
 */
public class SubscriptionWatch extends Detector {

    /** A price change counts from this many sen (RM0.50), so rounding never raises an alert. */
    static final long MIN_RISE = 50;

    /** Charges due from today to this many days ahead are announced. */
    static final int DUE_DAYS = 3;

    /** {@inheritDoc} */
    @Override
    public String kind() {
        return "subscription";
    }

    /** Price rises, missed charges and charges coming up, most important first. */
    @Override
    public Finding[] detect(UserData d, String lang) {
        Insights.Subscription[] subs = d.insights.subscriptions();
        Finding[] found = new Finding[subs.length * 2 + 1];
        int n = 0;
        for (int i = 0; i < subs.length; i++) {
            Insights.Subscription s = subs[i];
            String slug = SmallLeaksDetector.slug(s.displayName);
            LocalDate last = LocalDate.parse(s.lastDate);
            LocalDate next = LocalDate.parse(s.nextExpected);
            Transaction[] two = lastTwo(d.mine, s.merchant, d.today);
            if (s.active && two[1] != null && two[0].getAmountSen() - two[1].getAmountSen() >= MIN_RISE) {
                long now = two[0].getAmountSen();
                long before = two[1].getAmountSen();
                found[n++] = new Finding("sub-price:" + slug + "-" + s.lastDate.substring(0, 7), kind(), Finding.WARN,
                        t(lang, "{0} now costs {1} a month", s.displayName, rm(now)),
                        t(lang, "The charge on {0} was {1}; the one before, on {2}, was {3}.", day(lang, last), rm(now),
                                day(lang, LocalDate.parse(two[1].getDate())), rm(before)),
                        t(lang, "{0} more a month, about {1} a year.", rm(now - before), rm((now - before) * 12)),
                        t(lang, "If you still use it, nothing to do. If not, cancel before {0} to stop the next charge.",
                                day(lang, next)),
                        t(lang, "Subscriptions"), "/subscriptions", (now - before) * 12, new int[] {two[0].getId()});
            }
            boolean overdue = next.plusDays(7).isBefore(d.today);
            boolean recent = !last.isBefore(d.today.minusDays(70));
            if (s.months >= 2 && overdue && recent) {
                found[n++] = new Finding("sub-missed:" + slug + "-" + s.nextExpected.substring(0, 7), kind(), Finding.INFO,
                        t(lang, "No charge from {0} this time", s.displayName),
                        t(lang, "It charged about {0} a month; the last charge was on {1} and the next was due around {2}.",
                                rm(s.monthlyCost), day(lang, last), day(lang, next)),
                        t(lang, "If you cancelled it, you now keep {0} a month.", rm(s.monthlyCost)),
                        t(lang, "If you did not cancel it, check whether it is now paid from a card or app BelanjaWise "
                                + "does not see."),
                        t(lang, "Subscriptions"), "/subscriptions", s.monthlyCost, new int[0]);
            }
        }
        Insights.Subscription[] soon = upcoming(d, DUE_DAYS);
        if (soon.length > 0) {
            long total = 0;
            StringBuilder list = new StringBuilder();
            for (int i = 0; i < soon.length; i++) {
                total += soon[i].monthlyCost;
                list.append(i == 0 ? "" : ", ").append(soon[i].displayName).append(' ').append(rm(soon[i].monthlyCost))
                        .append(" (").append(day(lang, LocalDate.parse(soon[i].nextExpected))).append(')');
            }
            String lastDue = day(lang, LocalDate.parse(soon[soon.length - 1].nextExpected));
            String title = soon.length == 1 ? t(lang, "{0} charges about {1} on {2}", soon[0].displayName, rm(total), lastDue)
                    : t(lang, "{0} subscriptions charge about {1} in the next {2} days", soon.length, rm(total), DUE_DAYS);
            found[n++] = new Finding("sub-due:" + soon[0].nextExpected, kind(), Finding.INFO, title,
                    t(lang, "Expected from the last charge dates: {0}.", list.toString()),
                    t(lang, "About {0} will leave your accounts by {1}.", rm(total), lastDue),
                    t(lang, "Keep enough in the account that pays. If you no longer use one, cancel it before it charges."),
                    t(lang, "Subscriptions"), "/subscriptions", 0, new int[0]);
        }
        Finding[] result = first(found, n, n);
        Findings.sort(result);
        return result;
    }

    /**
     * Active subscriptions due from today to today + days, soonest first: what is about to be charged.
     */
    public static Insights.Subscription[] upcoming(UserData d, int days) {
        Insights.Subscription[] subs = d.insights.subscriptions();
        String from = d.today.toString();
        String to = d.today.plusDays(days).toString();
        Insights.Subscription[] found = new Insights.Subscription[subs.length];
        int n = 0;
        for (int i = 0; i < subs.length; i++) {
            Insights.Subscription s = subs[i];
            if (s.active && s.nextExpected.compareTo(from) >= 0 && s.nextExpected.compareTo(to) <= 0) {
                int j = n++;
                while (j > 0 && found[j - 1].nextExpected.compareTo(s.nextExpected) > 0) {
                    found[j] = found[j - 1];
                    j--;
                }
                found[j] = s;
            }
        }
        Insights.Subscription[] result = new Insights.Subscription[n];
        for (int i = 0; i < n; i++) {
            result[i] = found[i];
        }
        return result;
    }

    /** The latest and the one-before-latest expense at this (normalised) merchant up to today; [1] may be null. */
    static Transaction[] lastTwo(Transaction[] mine, String merchant, LocalDate today) {
        Transaction[] two = new Transaction[2];
        String todayText = today.toString();
        for (int i = 0; i < mine.length; i++) {
            Transaction t = mine[i];
            if (!isExpense(t) || t.getDate() == null || t.getDate().compareTo(todayText) > 0
                    || !merchant.equals(MerchantClassifier.normalize(t.getDescription()))) {
                continue;
            }
            if (two[0] == null || t.getDate().compareTo(two[0].getDate()) > 0
                    || t.getDate().equals(two[0].getDate()) && t.getId() > two[0].getId()) {
                two[1] = two[0];
                two[0] = t;
            } else if (two[1] == null || t.getDate().compareTo(two[1].getDate()) > 0) {
                two[1] = t;
            }
        }
        return two;
    }

    private static String day(String lang, LocalDate d) {
        return I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
    }
}
