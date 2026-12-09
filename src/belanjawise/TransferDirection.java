package belanjawise;

/**
 * Reads from a notification which way money moved between the user's own accounts and which app was
 * on the other side ("reloaded with RM50.00 via Maybank": in, from Maybank MAE; "reload RM50.00 to
 * Touch 'n Go eWallet": out, to Touch 'n Go), and whether a credit card was involved. Used by
 * Unified Money so an own-account transfer moves money between two balances and never changes the
 * total. Only String methods; English, Malay and Chinese wording.
 */
public final class TransferDirection {

    /** Names of banks and wallets in notifications, with their PaymentApp code. Longer names first. */
    private static final String[][] NAMES = {
        {"boost bank", PaymentApp.BOOST_BANK}, {"touch 'n go", PaymentApp.TNG}, {"touch n go", PaymentApp.TNG},
        {"touchngo", PaymentApp.TNG}, {"tng", PaymentApp.TNG}, {"shopeepay", PaymentApp.SHOPEEPAY},
        {"shopee pay", PaymentApp.SHOPEEPAY}, {"grabpay", PaymentApp.GRABPAY}, {"grab pay", PaymentApp.GRABPAY},
        {"boost", PaymentApp.BOOST}, {"maybank", PaymentApp.MAE}, {"mae", PaymentApp.MAE}, {"m2u", PaymentApp.MAE},
        {"cimb", PaymentApp.CIMB}, {"rhb", PaymentApp.RHB}, {"hong leong", PaymentApp.HLB}, {"hlb", PaymentApp.HLB},
        {"public bank", PaymentApp.PUBLIC_BANK}, {"ambank", PaymentApp.AMBANK}, {"bank rakyat", PaymentApp.BANK_RAKYAT},
        {"bank islam", PaymentApp.BANK_ISLAM}, {"uob", PaymentApp.UOB_MY}, {"bsn", PaymentApp.BSN},
        {"alliance bank", PaymentApp.ALLIANCE}, {"gxbank", PaymentApp.GXBANK}, {"gx bank", PaymentApp.GXBANK},
        {"aeon bank", PaymentApp.AEON_BANK}, {"ryt bank", PaymentApp.RYT_BANK}, {"bigpay", PaymentApp.BIGPAY},
    };

    /** Words just before the other side's name that mean money went there. */
    private static final String[] TO_WORDS = {" to ", " ke ", "kepada", "至", "到", "给"};
    /** Words just before the other side's name that mean money came from there. */
    private static final String[] FROM_WORDS = {" from ", " via ", " dari ", "melalui", "从", "由"};
    /** Words that mean money went out, when no other side is named. */
    private static final String[] OUT_WORDS = {"transferred to", "transfer to", "sent to", "reload to", " to your", " to own",
        "cash out", "withdraw", "debited", "deducted", "pindahan ke", "dipindahkan ke", "didebitkan", "转出", "转账至",
        "转账到", "提现"};
    /** Words that mean money came in, when no other side is named. */
    private static final String[] IN_WORDS = {"received", "credited", "reloaded with", "has been reloaded", "cash in",
        "diterima", "dikreditkan", "masuk", "转入", "收到", "已充值"};
    /** Words that mean a credit card is involved. */
    private static final String[] CARD_WORDS = {"credit card", "kad kredit", "信用卡", "card ending", "kad berakhir"};

    private TransferDirection() {
    }

    /**
     * MoneyMoves.IN or OUT for the account of sourceApp, or null when the text does not say. The
     * word just before the other side's name counts first ("to Touch 'n Go" is out), then words like
     * "received" or "transferred to".
     */
    public static String of(String text, String sourceApp) {
        String lower = " " + (text == null ? "" : text.toLowerCase().replace('\n', ' ')) + " ";
        int at = otherSideAt(lower, sourceApp);
        if (at >= 0) {
            String before = lower.substring(Math.max(0, at - 14), at + 1);
            if (containsAny(before, TO_WORDS)) {
                return MoneyMoves.OUT;
            }
            if (containsAny(before, FROM_WORDS)) {
                return MoneyMoves.IN;
            }
        }
        boolean out = containsAny(lower, OUT_WORDS);
        boolean in = containsAny(lower, IN_WORDS);
        if (out != in) {
            return out ? MoneyMoves.OUT : MoneyMoves.IN;
        }
        return null;
    }

    /**
     * The PaymentApp code of the other side, MoneyMoves.CARD_SIDE for a credit card, the source app
     * itself for a move inside one wallet (Touch 'n Go GO+), or "" when the text names nothing.
     */
    public static String counterpart(String text, String sourceApp) {
        String lower = " " + (text == null ? "" : text.toLowerCase().replace('\n', ' ')) + " ";
        if (mentionsCard(lower)) {
            return MoneyMoves.CARD_SIDE;
        }
        if (PaymentApp.TNG.equals(sourceApp) && (lower.contains("go+") || lower.contains("goplus"))) {
            return PaymentApp.TNG;
        }
        int at = otherSideAt(lower, sourceApp);
        return at < 0 ? "" : codeAt(lower, at, sourceApp);
    }

    /** True when the text is about a credit card. */
    public static boolean mentionsCard(String text) {
        return containsAny(text == null ? "" : text.toLowerCase(), CARD_WORDS);
    }

    /** Where the first name of a bank or wallet other than sourceApp starts, or -1. */
    private static int otherSideAt(String lower, String sourceApp) {
        int best = -1;
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i][1].equals(sourceApp)) {
                continue;
            }
            int at = wordAt(lower, NAMES[i][0]);
            if (at >= 0 && !(NAMES[i][0].equals("boost") && lower.startsWith("boost juice", at))
                    && (best < 0 || at < best)) {
                best = at;
            }
        }
        return best;
    }

    private static String codeAt(String lower, int at, String sourceApp) {
        for (int i = 0; i < NAMES.length; i++) {
            if (!NAMES[i][1].equals(sourceApp) && lower.startsWith(NAMES[i][0], at) && wordAt(lower, NAMES[i][0]) >= 0) {
                return NAMES[i][1];
            }
        }
        return "";
    }

    /** Where name appears as a whole word (no letter or digit on either side), or -1. */
    private static int wordAt(String lower, String name) {
        int from = 0;
        while (true) {
            int at = lower.indexOf(name, from);
            if (at < 0) {
                return -1;
            }
            int end = at + name.length();
            boolean startOk = at == 0 || !Character.isLetterOrDigit(lower.charAt(at - 1));
            boolean endOk = end >= lower.length() || !Character.isLetterOrDigit(lower.charAt(end));
            if (startOk && endOk) {
                return at;
            }
            from = at + 1;
        }
    }

    private static boolean containsAny(String text, String[] words) {
        for (int i = 0; i < words.length; i++) {
            if (text.contains(words[i])) {
                return true;
            }
        }
        return false;
    }
}
