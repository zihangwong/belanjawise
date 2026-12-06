package belanjawise;

/** Reads the text of a Touch 'n Go eWallet notification the user pasted. (Task 4, Person C) */
public class TngNotificationParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.TNG;
    }

    @Override
    public boolean canParse(String text) {
        throw new UnsupportedOperationException("TODO Multi-app (Person C)");
    }

    /**
     * Finds the amount, the type (expense, income, transfer) and the merchant.
     *
     * @throws InvalidInputException if the text has no RM amount
     */
    @Override
    public ParsedNotification parse(String text) throws InvalidInputException {
        if (text == null) {
            throw new InvalidInputException("The notification text is empty.");
        }
        long amountSen = findFirstAmount(text);
        if (amountSen <= 0) {
            throw new InvalidInputException(
                    "No RM amount found in the notification. Please paste a Touch 'n Go notification that shows an amount like RM12.50.");
        }

        String lower = text.toLowerCase();
        String type;
        String fixedCategory;
        if (containsAny(lower, "received", "收到")) {
            type = "INCOME";
            fixedCategory = Category.TRANSFER_IN;
        } else if (containsAny(lower, "refund", "cashback", "退款")) {
            type = "INCOME";
            fixedCategory = Category.REFUND;
        } else if (containsAny(lower, "reload", "top up", "top-up", "go+", "充值")) {
            type = "TRANSFER";
            fixedCategory = Category.INTERNAL;
        } else {
            type = "EXPENSE";
            fixedCategory = null;
        }

        return new ParsedNotification(type, amountSen, findMerchant(text, lower), fixedCategory);
    }

    /** The first RM amount in sen, or 0 when there is none (for example "RM12.3x"). */
    private long findFirstAmount(String text) {
        int from = 0;
        while (true) {
            int at = indexOfIgnoreCase(text, "RM", from);
            if (at < 0) {
                return 0;
            }
            int i = at + 2;
            while (i < text.length() && text.charAt(i) == ' ') {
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
            if (digits > 0 && i < text.length() && text.charAt(i) == '.'
                    && i + 2 < text.length() && Character.isDigit(text.charAt(i + 1))
                    && Character.isDigit(text.charAt(i + 2))) {
                sen = sen * 100 + (text.charAt(i + 1) - '0') * 10 + (text.charAt(i + 2) - '0');
                i += 3;
            } else {
                sen = sen * 100;
            }
            if (digits > 0 && sen > 0) {
                return sen;
            }
            from = at + 2;
        }
    }

    /**
     * The text after the first " to ", " from ", " at ", "给" or "向", trimmed,
     * with trailing '.'/'!' removed; "" if there is none or nothing follows.
     */
    private String findMerchant(String text, String lower) {
        String[] markers = {" to ", " from ", " at ", "给", "向"};
        int best = -1;
        int bestLen = 0;
        for (int m = 0; m < markers.length; m++) {
            int at = lower.indexOf(markers[m]);
            if (at >= 0 && (best < 0 || markers[m].length() > bestLen)) {
                best = at;
                bestLen = markers[m].length();
            }
        }
        if (best < 0) {
            return "";
        }
        String merchant = text.substring(best + bestLen).trim();
        while (merchant.endsWith(".") || merchant.endsWith("!")) {
            merchant = merchant.substring(0, merchant.length() - 1).trim();
        }
        return merchant;
    }

    /** True when the lower-case text contains any of the keywords. */
    private static boolean containsAny(String lower, String... keywords) {
        for (int i = 0; i < keywords.length; i++) {
            if (lower.contains(keywords[i])) {
                return true;
            }
        }
        return false;
    }

    /** The first position of key in text at or after from, ignoring case. */
    private static int indexOfIgnoreCase(String text, String key, int from) {
        String lowerKey = key.toLowerCase();
        String lowerText = text.toLowerCase();
        return lowerText.indexOf(lowerKey, from);
    }
}
