package belanjawise;

/**
 * Reads the payment notifications of one app. Abstract parent of TngNotificationParser,
 * ShopeePayParser, GrabPayParser, BoostParser and BankParser: each app words its notifications
 * differently, so each subclass decides how to recognise them (polymorphism).
 * NotificationReader asks each parser in turn whether it can read a notification.
 * The reading that every app shares (amount, merchant, type) lives here in protected helpers.
 */
public abstract class NotificationParser {

    /** Words that start the merchant or person, e.g. "paid RM5.00 to KEDAI ALI". */
    private static final String[] MERCHANT_MARKERS = {" to ", " from ", " at ", " kepada ", " daripada ", "给", "向"};

    /** Words that end the merchant, e.g. "to 99 Speedmart successful" or "to SHOP via DuitNow". */
    private static final String[] MERCHANT_ENDINGS = {
        " to ", " from ", " at ", " via ", " melalui ", " using ", " with ", " on ", " is successful", " was successful",
        " successful", " has been", " ref", ". ", "!", "\n"
    };

    /** Words that mean the money moved between the user's own accounts (counted once, not as spending). */
    private static final String[] OWN_ACCOUNT_WORDS = {
        "reload", "top up", "top-up", "topup", "go+", "own account", "akaun sendiri", "充值",
        "to touch 'n go", "to touch n go", "to tng", "to shopeepay", "to grabpay", "to boost"
    };

    /** Words that mean the payment did not go through. */
    private static final String[] FAILED_WORDS = {"unsuccessful", "failed", "declined", "gagal", "失败"};

    /** The PaymentApp code this parser reads, e.g. PaymentApp.SHOPEEPAY. */
    public abstract String getApp();

    /** True if the text looks like a notification from this parser's app. Never throws. */
    public abstract boolean canParse(String text);

    /**
     * Finds the amount, the type (expense, income, transfer) and the merchant.
     *
     * @throws InvalidInputException if the text has no amount or cannot be read
     */
    public ParsedNotification parse(String text) throws InvalidInputException {
        return read(getApp(), text);
    }

    /**
     * Reads a notification for the given app: own-account moves become TRANSFER/INTERNAL,
     * money received becomes INCOME, refunds and cashback become INCOME/REFUND, anything else is an EXPENSE
     * whose category is chosen later by the classifier.
     *
     * @throws InvalidInputException if the text is empty, has no RM amount, or says the payment failed
     */
    protected static ParsedNotification read(String app, String text) throws InvalidInputException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidInputException("The notification text is empty.");
        }
        String lower = text.toLowerCase();
        if (containsAny(lower, FAILED_WORDS)) {
            throw new InvalidInputException("This payment did not go through, so it was not saved.");
        }
        long amountSen = findFirstAmount(text);
        if (amountSen <= 0) {
            throw new InvalidInputException(
                    "No RM amount found in the notification. Please paste a notification that shows an amount like RM12.50.");
        }

        String type;
        String fixedCategory;
        if (containsAny(lower, OWN_ACCOUNT_WORDS)) {
            type = "TRANSFER";
            fixedCategory = Category.INTERNAL;
        } else if (containsAny(lower, "refund", "cashback", "bayaran balik", "退款")) {
            type = "INCOME";
            fixedCategory = Category.REFUND;
        } else if (containsAny(lower, "received", "receive", "credited", "diterima", "dikreditkan", "收到")) {
            type = "INCOME";
            fixedCategory = Category.TRANSFER_IN;
        } else {
            type = "EXPENSE";
            fixedCategory = null;
        }
        return new ParsedNotification(app, type, amountSen, findMerchant(text), fixedCategory);
    }

    /**
     * The first RM or MYR amount in sen, or 0 when there is none. "RM" only counts when no letter is
     * right before it (so "confirm 2 items RM5.00" is 500). "RM12.5" is 1250, "RM 1,234.50" is 123450.
     */
    protected static long findFirstAmount(String text) {
        text = text.replaceAll("(?iu)(?<![\\p{L}\\p{N}])MYR(?=[\\s\\p{Z}]*[0-9])", "RM");
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        int at = lower.indexOf("rm");
        while (at >= 0) {
            boolean startOk = at == 0 || !Character.isLetter(text.charAt(at - 1));
            int i = at + 2;
            while (i < text.length()
                    && (Character.isWhitespace(text.charAt(i)) || Character.isSpaceChar(text.charAt(i)))) {
                i++;
            }
            long sen = 0;
            int digits = 0;
            while (i < text.length() && (Character.isDigit(text.charAt(i)) || text.charAt(i) == ',')) {
                if (Character.isDigit(text.charAt(i))) {
                    sen = sen * 10 + (text.charAt(i) - '0');
                    digits++;
                }
                i++;
            }
            sen = sen * 100;
            if (digits > 0 && i + 1 < text.length() && text.charAt(i) == '.' && Character.isDigit(text.charAt(i + 1))) {
                sen += (text.charAt(i + 1) - '0') * 10;
                if (i + 2 < text.length() && Character.isDigit(text.charAt(i + 2))) {
                    sen += text.charAt(i + 2) - '0';
                }
            }
            if (startOk && digits > 0 && sen > 0) {
                return sen;
            }
            at = lower.indexOf("rm", at + 2);
        }
        return 0;
    }

    /**
     * The merchant or person: the text after the earliest " to ", " from ", " at ", "给" or "向",
     * up to the next marker or ending word ("successful", " via ", ". " ...), trimmed,
     * with trailing '.' and '!' removed. "" when there is none.
     */
    protected static String findMerchant(String text) {
        String lower = text.toLowerCase();
        int best = -1;
        int bestLen = 0;
        for (int m = 0; m < MERCHANT_MARKERS.length; m++) {
            int at = lower.indexOf(MERCHANT_MARKERS[m]);
            if (at >= 0 && (best < 0 || at < best)) {
                best = at;
                bestLen = MERCHANT_MARKERS[m].length();
            }
        }
        if (best < 0) {
            return "";
        }
        int start = best + bestLen;
        int end = text.length();
        for (int e = 0; e < MERCHANT_ENDINGS.length; e++) {
            int at = lower.indexOf(MERCHANT_ENDINGS[e], start);
            if (at >= 0 && at < end) {
                end = at;
            }
        }
        String merchant = text.substring(start, end).trim();
        while (merchant.endsWith(".") || merchant.endsWith("!")) {
            merchant = merchant.substring(0, merchant.length() - 1).trim();
        }
        return merchant;
    }

    /** True when the lower-case text contains any of the keywords. */
    protected static boolean containsAny(String lower, String... keywords) {
        for (int i = 0; i < keywords.length; i++) {
            if (lower.contains(keywords[i])) {
                return true;
            }
        }
        return false;
    }

    /** True when word appears in the lower-case text with no letter or digit right before or after it. */
    protected static boolean containsWord(String lower, String word) {
        int at = lower.indexOf(word);
        while (at >= 0) {
            int after = at + word.length();
            boolean startOk = at == 0 || !Character.isLetterOrDigit(lower.charAt(at - 1));
            boolean endOk = after >= lower.length() || !Character.isLetterOrDigit(lower.charAt(after));
            if (startOk && endOk) {
                return true;
            }
            at = lower.indexOf(word, at + 1);
        }
        return false;
    }

    /** True when the lower-case text names any app other than Touch 'n Go (used by the TNG fallback). */
    protected static boolean mentionsOtherApp(String lower) {
        return ShopeePayParser.mentions(lower) || GrabPayParser.mentions(lower)
                || BoostParser.mentions(lower) || BankParser.mentions(lower);
    }
}
