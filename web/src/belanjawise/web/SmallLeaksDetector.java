package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.MerchantClassifier;
import belanjawise.Transaction;

/**
 * Small payments that add up: many payments of RM20 or less at the same place in the last 30 days
 * (coffee, snacks, small buys), in the categories the user chooses day to day. Each one is easy to
 * ignore; together they are a real monthly cost.
 */
public class SmallLeaksDetector extends Detector {

    /** A payment this size or smaller is small (RM20). */
    static final long SMALL = 2000;
    /** At least this many small payments at one place... */
    static final int MIN_COUNT = 6;
    /** ...adding up to at least this much (RM40). */
    static final long MIN_TOTAL = 4000;
    /** The window, in days. */
    static final int DAYS = 30;

    /** {@inheritDoc} */
    @Override
    public String kind() {
        return "leak";
    }

    /** {@inheritDoc} */
    @Override
    public Finding[] detect(UserData d, String lang) {
        LocalDate from = d.today.minusDays(DAYS - 1);
        String[] names = new String[d.mine.length];
        String[] shown = new String[d.mine.length];
        int[] counts = new int[d.mine.length];
        long[] totals = new long[d.mine.length];
        int groups = 0;
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            LocalDate when = Forecast.expenseDate(t);
            if (when == null || when.isBefore(from) || when.isAfter(d.today) || t.getAmountSen() > SMALL
                    || !isChosen(t.getCategory())) {
                continue;
            }
            String norm = MerchantClassifier.normalize(t.getDescription());
            if (norm.isEmpty()) {
                continue;
            }
            int g = 0;
            while (g < groups && !names[g].equals(norm)) {
                g++;
            }
            if (g == groups) {
                names[groups] = norm;
                shown[groups] = t.getDescription();
                groups++;
            }
            counts[g]++;
            totals[g] += t.getAmountSen();
        }
        Finding[] found = new Finding[groups];
        int n = 0;
        String month = d.today.toString().substring(0, 7);
        for (int g = 0; g < groups; g++) {
            if (counts[g] < MIN_COUNT || totals[g] < MIN_TOTAL) {
                continue;
            }
            long each = totals[g] / counts[g];
            long keep = totals[g] / 3;
            found[n++] = new Finding("leak:" + slug(names[g]) + "-" + month, kind(), Finding.INFO,
                    t(lang, "Small payments add up: {0} at {1}", rm(totals[g]), shown[g]),
                    t(lang, "{0} payments of {1} or less in the last 30 days, about {2} each.", counts[g], rm(SMALL),
                            rm(each)),
                    t(lang, "That is about {0} a year.", rm((totals[g] * 365 / DAYS + 50) / 100 * 100)),
                    t(lang, "Skip one in three and you keep about {0} a month.", rm(keep)),
                    null, null, totals[g], new int[0]);
        }
        Finding[] result = first(found, n, n);
        Findings.sort(result);
        return first(result, result.length, 3);
    }

    /** True for spending the user chooses day to day: food, shopping, entertainment and other. */
    static boolean isChosen(String category) {
        return Category.FOOD.equals(category) || Category.SHOPPING.equals(category)
                || Category.ENTERTAINMENT.equals(category) || Category.OTHER.equals(category);
    }

    /** A key-safe name: lower-case letters and digits, other characters as '-' (at most 30). */
    static String slug(String name) {
        StringBuilder b = new StringBuilder();
        String lower = name.toLowerCase();
        for (int i = 0; i < lower.length() && b.length() < 30; i++) {
            char c = lower.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
            if (ok) {
                b.append(c);
            } else if (b.length() > 0 && b.charAt(b.length() - 1) != '-') {
                b.append('-');
            }
        }
        String s = b.toString();
        while (s.endsWith("-")) {
            s = s.substring(0, s.length() - 1);
        }
        return s.isEmpty() ? "x" : s;
    }
}
