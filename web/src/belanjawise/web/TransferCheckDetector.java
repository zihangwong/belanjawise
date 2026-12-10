package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.NotificationParser;
import belanjawise.PaymentApp;
import belanjawise.Transaction;

/**
 * Finds transactions an older version may have recorded as the wrong type, so the user can fix
 * them with one tap: a phone prepaid reload or a shop's payment saved as a move between own accounts
 * (so it was left out of spending), paying off a credit card saved as income, and money sent from one
 * app and received in another (same amount, a day apart at most) that is really one move between the
 * user's own accounts.
 */
public class TransferCheckDetector extends Detector {

    /** How far back to look, in days. */
    static final int DAYS = 92;

    /** Words that say a description is about moving money, not about a shop. */
    private static final String[] MONEY_MOVE_WORDS = {
        "reload", "top up", "top-up", "topup", "tambah nilai", "transfer", "own", "akaun", "wallet", "account", "go+",
        "card", "touch 'n go", "touch n go", "tng", "shopeepay", "grabpay", "mae", "maybank", "cimb", "rhb", "bank",
        "duitnow", "bigpay", "setel", "充值", "转账"
    };

    /** {@inheritDoc} */
    @Override
    public String kind() {
        return "type-check";
    }

    /** {@inheritDoc} */
    @Override
    public Finding[] detect(UserData d, String lang) {
        LocalDate from = d.today.minusDays(DAYS - 1);
        Finding[] found = new Finding[d.mine.length * 2];
        int count = 0;
        boolean[] used = new boolean[d.mine.length];
        for (int i = d.mine.length - 1; i >= 0; i--) {
            Transaction out = d.mine[i];
            if (used[i] || out == null || !"EXPENSE".equals(out.getType()) || !WebLedger.isPersonTransfer(out)
                    || out.getDate() == null || out.getDate().compareTo(from.toString()) < 0) {
                continue;
            }
            for (int j = d.mine.length - 1; j >= 0; j--) {
                Transaction in = d.mine[j];
                if (used[j] || in == null || !"INCOME".equals(in.getType()) || !WebLedger.isPersonTransfer(in)
                        || in.getAmountSen() != out.getAmountSen() || in.getSource().equals(out.getSource())
                        || !withinADay(in.getDate(), out.getDate())) {
                    continue;
                }
                used[i] = true;
                used[j] = true;
                String key = "own-pair:" + out.getId() + "-" + in.getId();
                if (!d.dismissed(key)) {
                    found[count++] = new Finding(key, "own-pair", Finding.WARN,
                            t(lang, "Moved between your own accounts? {0} from {1} to {2}", rm(out.getAmountSen()),
                                    PaymentApp.label(out.getSource()), PaymentApp.label(in.getSource())),
                            t(lang, "#{0} was sent on {1} and #{2} with the same amount arrived in another app.", out.getId(),
                                    out.getDate(), in.getId()),
                            t(lang, "If it is your own money, it is counted as both spending and income: {0} each.",
                                    rm(out.getAmountSen())),
                            t(lang, "Make both a transfer between your own accounts, or keep them."),
                            null, null, out.getAmountSen(), new int[] {out.getId(), in.getId()});
                }
                break;
            }
        }
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            if (t == null || t.getDate() == null || t.getDate().compareTo(from.toString()) < 0) {
                continue;
            }
            if ("TRANSFER".equals(t.getType()) && looksLikeSpending(t.getDescription())) {
                String key = "transfer:" + t.getId();
                if (!d.dismissed(key)) {
                    found[count++] = new Finding(key, "transfer-check", Finding.WARN,
                            t(lang, "Was this spending? {0} at {1}", rm(t.getAmountSen()), t.getDescription()),
                            t(lang, "#{0} on {1} is saved as a move between your own accounts, so it is not counted as "
                                    + "spending.", t.getId(), t.getDate()),
                            t(lang, "If it was a payment, your spending is {0} too low.", rm(t.getAmountSen())),
                            t(lang, "Count it as spending, or keep it as a transfer."),
                            null, null, t.getAmountSen(), new int[] {t.getId()});
                }
            } else if ("INCOME".equals(t.getType()) && Category.TRANSFER_IN.equals(t.getCategory())
                    && isCardPayment(t.getDescription())) {
                String key = "income:" + t.getId();
                if (!d.dismissed(key)) {
                    found[count++] = new Finding(key, "income-check", Finding.WARN,
                            t(lang, "Was this a card payment? {0} from {1}", rm(t.getAmountSen()), t.getDescription()),
                            t(lang, "#{0} on {1} is saved as money received.", t.getId(), t.getDate()),
                            t(lang, "Paying off your own card is not income: your income looks {0} too high.",
                                    rm(t.getAmountSen())),
                            t(lang, "Make it a transfer between your own accounts, or keep it as income."),
                            null, null, t.getAmountSen(), new int[] {t.getId()});
                }
            }
        }
        return first(found, count, count);
    }

    /**
     * True when a transfer's description looks like a payment to a shop or a phone reload: it names a
     * mobile network, or it names something that is not about moving money ("Boost Juice Bars").
     */
    static boolean looksLikeSpending(String description) {
        String lower = description == null ? "" : description.toLowerCase().trim();
        if (NotificationParser.telcoIn(lower) != null) {
            return true;
        }
        if (lower.contains("boost juice")) {
            return true;
        }
        if (lower.isEmpty() || isAppLabel(lower)) {
            return false;
        }
        for (int i = 0; i < MONEY_MOVE_WORDS.length; i++) {
            if (lower.contains(MONEY_MOVE_WORDS[i])) {
                return false;
            }
        }
        return !lower.equals("boost");
    }

    private static boolean withinADay(String a, String b) {
        try {
            return Math.abs(LocalDate.parse(a).toEpochDay() - LocalDate.parse(b).toEpochDay()) <= WebLedger.PAIR_DAYS;
        } catch (java.time.format.DateTimeParseException | NullPointerException e) {
            return false;
        }
    }

    /** True when an income's description names a credit card. */
    static boolean isCardPayment(String description) {
        String lower = description == null ? "" : description.toLowerCase();
        return lower.contains("credit card") || lower.contains("kad kredit") || lower.contains("信用卡");
    }

    private static boolean isAppLabel(String lower) {
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            if (PaymentApp.label(PaymentApp.ALL[i]).toLowerCase().equals(lower)) {
                return true;
            }
        }
        return false;
    }
}
