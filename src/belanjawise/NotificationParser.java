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

    /** Weaker merchant markers, used only when none of the markers above gives a name ("Auto-debit RM54.90 for Netflix"). */
    private static final String[] LATE_MARKERS = {" for ", " di ", " untuk "};

    /** Words that end the merchant, e.g. "to 99 Speedmart successful" or "to SHOP via DuitNow". */
    private static final String[] MERCHANT_ENDINGS = {
        " to ", " from ", " at ", " via ", " melalui ", " using ", " with ", " on ", " for ", " is successful",
        " was successful", " successful", " has been", " berjaya", " telah", " pada ", " ref", ". ", "!", "\n",
        "支付", "付款", "转账", "，", "。"
    };

    /** Words that mean the payment did not go through. */
    private static final String[] FAILED_WORDS = {"unsuccessful", "failed", "declined", "gagal", "失败"};

    /** Words that mean the user paid or sent money. */
    private static final String[] PAID_WORDS = {
        "paid", "payment", "purchase", "spent", "charged", "debit", "deducted", "transferred", "you sent", "sent rm",
        "bayaran", "pembayaran", "dibayar", "didebitkan", "dipindahkan", "membayar", "belian",
        "支付", "付款", "消费", "扣款", "转账"
    };

    /** Words that clearly say money came in. */
    private static final String[] INCOME_STRONG = {
        "you have received", "you've received", "you received", "received from", "received rm", "has been credited",
        "credited to your", "credited into your", "money in", "transfer in", "incoming", "anda telah menerima",
        "anda menerima", "diterima daripada", "dikreditkan", "收到", "入账"
    };

    /** Words that may say money came in, when nothing says it was a payment. */
    private static final String[] INCOME_WEAK = {"received", "credited", "diterima", "terima"};

    /** Words of a refund: always money back, even when the text also mentions the payment. */
    private static final String[] REFUND_WORDS = {"refund", "bayaran balik", "pemulangan", "退款", "退还"};

    /** Words of cashback: money back only when the text is not about a payment. */
    private static final String[] CASHBACK_WORDS = {"cashback", "cash back", "pulangan tunai", "rebate", "返现"};

    /** Words of sending money to a person (not paying a shop). */
    private static final String[] SENT_WORDS = {
        "transferred", "transfer to", "transfer of", "you sent", "sent rm", "dipindahkan", "pindahan", "转账"
    };

    /** Words of paying a shop: with these, a "transfer" is a payment, not money to a person. */
    private static final String[] SHOP_WORDS = {"payment", "paid at", "purchase", "spent", "charged", "pembayaran", "支付", "消费"};

    /** Words of putting money into a wallet. */
    private static final String[] RELOAD_WORDS = {"reload", "top up", "top-up", "topup", "tambah nilai", "充值"};

    /** Mobile networks and prepaid words: a "reload" of these is a phone bill, not a move between own accounts. */
    private static final String[] TELCO_WORDS = {
        "hotlink", "prepaid", "pre-paid", "prabayar", "digi", "celcom", "maxis", "umobile", "u mobile", "unifi mobile",
        "yes4g", "xox", "tune talk", "tunetalk", "redone", "yoodo", "ookyo", "airtime", "phone credit",
        "kredit telefon", "话费"
    };

    /** Phrases that name a move between the user's own accounts. */
    private static final String[] OWN_ACCOUNT_PHRASES = {
        "own account", "own acc", "to own", "akaun sendiri", "between your accounts", "go+",
        "own transfer", "self transfer", "transfer to self", "to myself",
        "akaun saya", "pindahan sendiri", "pindahan ke akaun sendiri", "本人账户", "自己的账户", "转给自己", "转账至本人",
        "credit card payment", "payment to credit card", "card bill payment", "bayaran kad kredit"
    };

    /** Payees that are the user's own wallets: paying them is a reload, not spending. */
    private static final String[] WALLET_PAYEES = {
        "touch 'n go", "touch n go", "touch'n go", "touchngo", "tng", "tng digital", "shopeepay", "shopee pay",
        "grabpay", "grab pay", "boost", "bigpay", "mae", "setel",
        // a bank on its own (not a person or a shop) is the user's own account there
        "maybank", "maybank2u", "cimb", "cimb bank", "rhb", "rhb bank", "public bank", "pbe", "hong leong", "hong leong bank",
        "hlb", "ambank", "bank islam", "bank rakyat", "bsn", "affin", "affin bank", "alliance bank", "uob", "ocbc",
        "hsbc", "standard chartered", "gxbank", "gx bank", "aeon bank", "boost bank", "kaf", "agrobank", "muamalat",
        "bank muamalat", "tng goplus", "asnb"
    };

    /** Words in a payee that mean the user's own credit card (paying it off moves money, it is not new spending). */
    private static final String[] CARD_PAYEES = {"credit card", "kad kredit", "card account", "信用卡"};

    /** Words right before an amount that make it a side amount (a balance, a reward), not the payment. */
    private static final String[] SIDE_BEFORE = {
        "balance", "bal:", "bal.", "bal ", "baki", "available", "limit", "remaining", "余额", "earned", "earn ",
        "cashback", "cash back", "rebate", "pulangan tunai", "points", "saved", "save ", "discount", "diskaun",
        "voucher"
    };

    /** Words right after an amount that make it a side amount ("RM0.50 cashback"). */
    private static final String[] SIDE_AFTER = {"cashback", "cash back", "rebate", "pulangan tunai", "返现"};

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
     * True when this parser's app is named in a notification's header (the sender line). The header
     * names the app that sent it more reliably than the body, which may mention other apps and banks.
     */
    public boolean namedIn(String header) {
        return canParse(header);
    }

    /**
     * Reads a notification for the given app. In order: a refund is money back; cashback without a
     * payment is money back; a mobile prepaid reload is a phone bill; a move between the user's own
     * accounts or wallets is TRANSFER/INTERNAL; a payment is an EXPENSE (also when it mentions cashback
     * earned); money received is INCOME; anything else is an EXPENSE whose category is chosen later.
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
        long amountSen = findPaymentAmount(text);
        if (amountSen <= 0) {
            throw new InvalidInputException(
                    "No RM amount found in the notification. Please paste a notification that shows an amount like RM12.50.");
        }
        String merchant = findMerchant(text);
        String rest = withoutMerchant(lower, merchant);
        boolean paid = containsAny(rest, PAID_WORDS);
        boolean cashback = containsAny(rest, CASHBACK_WORDS);

        if (containsAny(rest, REFUND_WORDS)) {
            return new ParsedNotification(app, "INCOME", amountSen, merchant, Category.REFUND);
        }
        if (cashback && !paid) {
            return new ParsedNotification(app, "INCOME", amountSen, merchant, Category.REFUND);
        }
        String telco = telcoIn(lower);
        if (telco != null && containsAny(rest, RELOAD_WORDS)) {
            return new ParsedNotification(app, "EXPENSE", amountSen, merchant.isEmpty() ? telco + " reload" : merchant,
                    Category.BILLS);
        }
        if (isOwnAccountMove(text)) {
            return new ParsedNotification(app, "TRANSFER", amountSen, merchant, Category.INTERNAL);
        }
        boolean incomeStrong = containsAny(rest, INCOME_STRONG);
        if (paid && (cashback || !incomeStrong)) {
            return new ParsedNotification(app, "EXPENSE", amountSen, merchant, sentToPerson(rest) ? Category.TRANSFER_OUT : null);
        }
        if (incomeStrong || containsAny(rest, INCOME_WEAK) && !paid) {
            return new ParsedNotification(app, "INCOME", amountSen, merchant, Category.TRANSFER_IN);
        }
        return new ParsedNotification(app, "EXPENSE", amountSen, merchant, null);
    }

    /** True when the text sends money to someone rather than paying a shop. */
    static boolean sentToPerson(String rest) {
        return containsAny(rest, SENT_WORDS) && !containsAny(rest, SHOP_WORDS);
    }

    /**
     * True when the notification moves money between the user's own accounts: a named own-account
     * transfer, paying off the user's credit card, a reload of a wallet (not of a phone plan), or a
     * payment whose payee is one of the user's wallets ("to Touch 'n Go eWallet", but not "to Boost Juice").
     */
    public static boolean isOwnAccountMove(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase();
        String merchant = findMerchant(text);
        String rest = withoutMerchant(lower, merchant);
        if (containsAny(lower, OWN_ACCOUNT_PHRASES) || isCardPayee(merchant) || isWalletPayee(merchant)) {
            return true;
        }
        return containsAny(rest, RELOAD_WORDS) && telcoIn(lower) == null;
    }

    /** True when the payee is one of the user's wallets, e.g. "Touch 'n Go eWallet" or "TNG DIGITAL SDN BHD". */
    static boolean isWalletPayee(String merchant) {
        String name = merchant == null ? "" : merchant.toLowerCase().replace('\u2019', '\'').trim();
        String[] tails = {" sdn bhd", " sdn. bhd.", " berhad", " bhd", " e-wallet", " ewallet", " wallet", " account",
            " savings", " savings account", " current account", " (malaysia)", " malaysia"};
        boolean cut = true;
        while (cut) {
            cut = false;
            for (int i = 0; i < tails.length; i++) {
                if (name.endsWith(tails[i])) {
                    name = name.substring(0, name.length() - tails[i].length()).trim();
                    cut = true;
                }
            }
        }
        for (int i = 0; i < WALLET_PAYEES.length; i++) {
            if (name.equals(WALLET_PAYEES[i]) || name.equals("my " + WALLET_PAYEES[i])) {
                return true;
            }
        }
        return false;
    }

    /** True when the payee is the user's own credit card. */
    static boolean isCardPayee(String merchant) {
        return merchant != null && containsAny(merchant.toLowerCase(), CARD_PAYEES);
    }

    /** The mobile network or prepaid word in the text, capitalised ("Hotlink"), or null when there is none. */
    public static String telcoIn(String lower) {
        for (int i = 0; i < TELCO_WORDS.length; i++) {
            if (containsWord(lower, TELCO_WORDS[i])) {
                String w = TELCO_WORDS[i];
                return Character.toUpperCase(w.charAt(0)) + w.substring(1);
            }
        }
        return null;
    }

    /** The lower-case text with the merchant's name taken out, so words inside a shop's name ("TOP UP CAFE") are not read. */
    private static String withoutMerchant(String lower, String merchant) {
        if (merchant == null || merchant.isEmpty()) {
            return lower;
        }
        int at = lower.indexOf(merchant.toLowerCase());
        return at < 0 ? lower : lower.substring(0, at) + " " + lower.substring(at + merchant.length());
    }

    /**
     * The payment's amount in sen: the first RM or MYR amount that is not a side amount such as a
     * balance ("Available balance RM120.30") or a reward ("You earned RM0.50 cashback"). When every
     * amount looks like a side amount (a cashback-only notification), the first amount. 0 when there is none.
     */
    protected static long findPaymentAmount(String text) {
        String normal = text.replaceAll("(?iu)(?<![\\p{L}\\p{N}])MYR(?=[\\s\\p{Z}]*[0-9])", "RM");
        String lower = normal.toLowerCase(java.util.Locale.ROOT);
        long first = 0;
        int at = lower.indexOf("rm");
        while (at >= 0) {
            boolean startOk = at == 0 || !Character.isLetter(normal.charAt(at - 1));
            int i = at + 2;
            while (i < normal.length()
                    && (Character.isWhitespace(normal.charAt(i)) || Character.isSpaceChar(normal.charAt(i)))) {
                i++;
            }
            long sen = 0;
            int digits = 0;
            while (i < normal.length() && (Character.isDigit(normal.charAt(i)) || normal.charAt(i) == ',')) {
                if (Character.isDigit(normal.charAt(i))) {
                    sen = sen * 10 + (normal.charAt(i) - '0');
                    digits++;
                }
                i++;
            }
            sen = sen * 100;
            if (digits > 0 && i + 1 < normal.length() && normal.charAt(i) == '.' && Character.isDigit(normal.charAt(i + 1))) {
                sen += (normal.charAt(i + 1) - '0') * 10;
                i += 2;
                if (i < normal.length() && Character.isDigit(normal.charAt(i))) {
                    sen += normal.charAt(i) - '0';
                    i++;
                }
            }
            if (startOk && digits > 0 && sen > 0) {
                if (first == 0) {
                    first = sen;
                }
                if (!isSideAmount(lower, at, i)) {
                    return sen;
                }
            }
            at = lower.indexOf("rm", at + 2);
        }
        return first;
    }

    /** True when the words just before or after the amount make it a balance or a reward, in the same sentence. */
    private static boolean isSideAmount(String lower, int start, int end) {
        String before = lower.substring(Math.max(0, start - 24), start);
        int cut = Math.max(before.lastIndexOf(". "), Math.max(before.lastIndexOf('\n'), before.lastIndexOf("! ")));
        if (cut >= 0) {
            before = before.substring(cut + 1);
        }
        String after = lower.substring(end, Math.min(lower.length(), end + 14));
        return containsAny(before, SIDE_BEFORE) || containsAny(after, SIDE_AFTER);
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
     * The merchant or person: the text after the earliest " to ", " from ", " at ", "给" or "向", up to
     * the next marker or ending word ("successful", " via ", ". " ...), trimmed, with trailing '.' and
     * '!' removed. A name that is the user's own account ("from your account") is skipped for the next
     * marker; " for " / " di " are tried last. Long numbers (phone or account numbers) keep only their
     * last 4 digits. "" when there is none.
     */
    protected static String findMerchant(String text) {
        String lower = text.toLowerCase();
        String found = merchantAfter(text, lower, MERCHANT_MARKERS);
        if (found.isEmpty()) {
            found = merchantAfter(text, lower, LATE_MARKERS);
        }
        return maskNumbers(found);
    }

    /** The first usable name after any of the markers, trying the markers in the order they appear in the text. */
    private static String merchantAfter(String text, String lower, String[] markers) {
        int from = 0;
        while (true) {
            int best = -1;
            int bestLen = 0;
            for (int m = 0; m < markers.length; m++) {
                int at = lower.indexOf(markers[m], from);
                if (at >= 0 && (best < 0 || at < best)) {
                    best = at;
                    bestLen = markers[m].length();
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
            while (merchant.endsWith(".") || merchant.endsWith("!") || merchant.endsWith(",")) {
                merchant = merchant.substring(0, merchant.length() - 1).trim();
            }
            String m = merchant.toLowerCase();
            boolean own = m.startsWith("your ") || m.equals("you") || m.startsWith("akaun anda") || m.startsWith("anda ")
                    || m.startsWith("account") || m.startsWith("rm") && m.length() > 2 && Character.isDigit(m.charAt(2));
            if (!merchant.isEmpty() && !own) {
                return merchant;
            }
            from = start;
        }
    }

    /** Replaces each run of 6 or more digits with "***" and its last 4 digits, so phone and account numbers are not kept. */
    static String maskNumbers(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            if (Character.isDigit(s.charAt(i))) {
                int j = i;
                while (j < s.length() && Character.isDigit(s.charAt(j))) {
                    j++;
                }
                out.append(j - i >= 6 ? "***" + s.substring(j - 4, j) : s.substring(i, j));
                i = j;
            } else {
                out.append(s.charAt(i));
                i++;
            }
        }
        return out.toString();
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
