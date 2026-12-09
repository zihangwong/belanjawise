package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.MerchantClassifier;
import belanjawise.Transaction;

/**
 * Unusual payments: a payment in the last 14 days that is far bigger than the user's usual payment
 * in the same category (at least 3 times the median of the 90 days before, and at least RM50). Bills
 * and transfers to people are left out. It may be a planned one-off, or a mistake worth checking.
 */
public class SpikeDetector extends Detector {

    /** How recent a payment must be, in days. */
    static final int RECENT_DAYS = 14;
    /** How far back the usual payment size looks, in days. */
    static final int HISTORY_DAYS = 90;
    /** How many earlier payments in the category are needed to know what is usual. */
    static final int MIN_SAMPLES = 5;
    /** At least this many times the usual size... */
    static final int TIMES = 3;
    /** ...and at least this much (RM50). */
    static final long MIN_AMOUNT = 5000;

    /** {@inheritDoc} */
    @Override
    public String kind() {
        return "spike";
    }

    /** {@inheritDoc} */
    @Override
    public Finding[] detect(UserData d, String lang) {
        LocalDate recentFrom = d.today.minusDays(RECENT_DAYS - 1);
        Finding[] found = new Finding[d.mine.length];
        int n = 0;
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            LocalDate when = Forecast.expenseDate(t);
            if (when == null || when.isBefore(recentFrom) || when.isAfter(d.today) || t.getAmountSen() < MIN_AMOUNT
                    || Category.BILLS.equals(t.getCategory()) || Category.TRANSFER_OUT.equals(t.getCategory())) {
                continue;
            }
            long usual = usualSize(d, t, when);
            if (usual <= 0 || t.getAmountSen() < usual * TIMES || usualAtMerchant(d, t, when)) {
                continue;
            }
            String category = I18n.category(lang, t.getCategory());
            found[n++] = new Finding("spike:" + t.getId(), kind(), Finding.WARN,
                    t(lang, "Unusual payment: {0} at {1}", rm(t.getAmountSen()), t.getDescription()),
                    t(lang, "On {0}, #{1}. Your usual {2} payment is about {3}.", t.getDate(), t.getId(), category,
                            rm(usual)),
                    t(lang, "{0} more than a usual {1} payment.", rm(t.getAmountSen() - usual), category),
                    t(lang, "Check that it was you and that the amount is right. If it was planned, nothing to do."),
                    t(lang, "Check it"), "/transactions/edit?id=" + t.getId(), t.getAmountSen() - usual,
                    new int[] {t.getId()});
        }
        Finding[] result = first(found, n, n);
        Findings.sort(result);
        return first(result, result.length, 3);
    }

    /**
     * True when the same merchant had at least two other payments of at least half this size in the
     * HISTORY_DAYS before: then this size is normal there (a fuel fill-up, a monthly grocery run).
     */
    private static boolean usualAtMerchant(UserData d, Transaction t, LocalDate when) {
        String norm = MerchantClassifier.normalize(t.getDescription());
        LocalDate from = when.minusDays(HISTORY_DAYS);
        int similar = 0;
        for (int i = 0; i < d.mine.length && similar < 2; i++) {
            Transaction o = d.mine[i];
            LocalDate w = Forecast.expenseDate(o);
            if (o != t && w != null && !w.isBefore(from) && !w.isAfter(when) && o.getAmountSen() * 2 >= t.getAmountSen()
                    && MerchantClassifier.normalize(o.getDescription()).equals(norm)) {
                similar++;
            }
        }
        return similar >= 2;
    }

    /** The median payment in t's category over the HISTORY_DAYS before it (other payments only), or 0. */
    private static long usualSize(UserData d, Transaction t, LocalDate when) {
        LocalDate from = when.minusDays(HISTORY_DAYS);
        long[] sizes = new long[d.mine.length];
        int n = 0;
        for (int i = 0; i < d.mine.length; i++) {
            Transaction o = d.mine[i];
            LocalDate w = Forecast.expenseDate(o);
            if (o != t && w != null && !w.isBefore(from) && w.isBefore(when.plusDays(1))
                    && t.getCategory().equals(o.getCategory())) {
                sizes[n++] = o.getAmountSen();
            }
        }
        return n < MIN_SAMPLES ? 0 : Forecast.median(sizes, n);
    }
}
