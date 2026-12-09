package belanjawise.web;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import belanjawise.MerchantClassifier;
import belanjawise.PaymentApp;
import belanjawise.Transaction;

/**
 * Finds payments that may have been recorded twice: the same amount on the same day at the same
 * shop (pasted or sent twice), or the same amount within a day from two different apps where one
 * of them names no shop or both name the same one (for example a GrabPay payment that the bank card
 * behind it also reported). It never deletes anything: the user chooses to delete one or keep both.
 */
public class DuplicateDetector extends Detector {

    /** How far back to look, in days. */
    static final int DAYS = 62;

    /** {@inheritDoc} */
    @Override
    public String kind() {
        return "duplicate";
    }

    /** {@inheritDoc} */
    @Override
    public Finding[] detect(UserData d, String lang) {
        LocalDate from = d.today.minusDays(DAYS - 1);
        Transaction[] recent = new Transaction[d.mine.length];
        int n = 0;
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            if (isExpense(t)) {
                LocalDate day = dateOf(t);
                if (day != null && !day.isBefore(from) && !day.isAfter(d.today)) {
                    recent[n++] = t;
                }
            }
        }
        Finding[] found = new Finding[n];
        int count = 0;
        boolean[] used = new boolean[n];
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n && !used[i]; j++) {
                if (!used[j] && same(recent[i], recent[j])) {
                    Transaction a = recent[i].getId() < recent[j].getId() ? recent[i] : recent[j];
                    Transaction b = a == recent[i] ? recent[j] : recent[i];
                    String key = "dup:" + a.getId() + "-" + b.getId();
                    if (d.dismissed(key)) {
                        continue;
                    }
                    used[i] = true;
                    used[j] = true;
                    String shop = a.getDescription().isEmpty() ? b.getDescription() : a.getDescription();
                    found[count++] = new Finding(key, kind(), Finding.WARN,
                            t(lang, "Possible duplicate: {0} at {1}", rm(a.getAmountSen()), shop),
                            t(lang, "Recorded twice: #{0} on {1} ({2}) and #{3} on {4} ({5}).", a.getId(), a.getDate(),
                                    PaymentApp.label(a.getSource()), b.getId(), b.getDate(), PaymentApp.label(b.getSource())),
                            t(lang, "If you paid once, your spending is {0} too high.", rm(a.getAmountSen())),
                            t(lang, "Delete the extra one, or keep both if you really paid twice."),
                            null, null, a.getAmountSen(), new int[] {a.getId(), b.getId()});
                }
            }
        }
        return first(found, count, count);
    }

    /** True when two expenses look like one payment recorded twice. */
    static boolean same(Transaction a, Transaction b) {
        if (a.getAmountSen() != b.getAmountSen()) {
            return false;
        }
        LocalDate da = dateOf(a);
        LocalDate db = dateOf(b);
        if (da == null || db == null) {
            return false;
        }
        long apart = Math.abs(ChronoUnit.DAYS.between(da, db));
        String na = MerchantClassifier.normalize(a.getDescription());
        String nb = MerchantClassifier.normalize(b.getDescription());
        boolean sameSource = a.getSource().equals(b.getSource());
        if (sameSource) {
            return apart == 0 && !na.isEmpty() && na.equals(nb);
        }
        if (apart > 1) {
            return false;
        }
        return generic(a) || generic(b) || !na.isEmpty() && na.equals(nb) || shareWord(na, nb);
    }

    /** True when the transaction names no shop: no description, or only the app's own name. */
    private static boolean generic(Transaction t) {
        String desc = t.getDescription().trim();
        return desc.isEmpty() || desc.equalsIgnoreCase(PaymentApp.label(t.getSource()));
    }

    /** True when the two normalised names share a word of 4 letters or more (GRAB FOOD and GRAB, no; GRABFOOD and GRABFOOD MY, yes). */
    private static boolean shareWord(String a, String b) {
        String[] wa = a.split(" ");
        String[] wb = b.split(" ");
        for (int i = 0; i < wa.length; i++) {
            if (wa[i].length() < 4) {
                continue;
            }
            for (int j = 0; j < wb.length; j++) {
                if (wa[i].equals(wb[j])) {
                    return true;
                }
            }
        }
        return false;
    }

    private static LocalDate dateOf(Transaction t) {
        try {
            return LocalDate.parse(t.getDate());
        } catch (RuntimeException e) {
            return null;
        }
    }
}
