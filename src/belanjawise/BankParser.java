package belanjawise;

/**
 * Reads payment notifications from bank apps: Maybank MAE, CIMB and other banks paying by
 * DuitNow or FPX. The result's app is MAE, CIMB or OTHER_BANK, read from the text. (Person C)
 */
public class BankParser extends NotificationParser {

    /** Bank names and payment rails that mark a bank notification (besides Maybank and CIMB). */
    private static final String[] OTHER_BANK_WORDS = {
        "duitnow", "fpx", "rhb", "public bank", "hong leong", "ambank", "bank islam", "bank rakyat",
        "bsn", "affin", "alliance bank", "uob", "ocbc", "hsbc", "gxbank", "hlb", "bank"
    };

    /** OTHER_BANK: the parser covers every bank; parse() narrows it to MAE or CIMB when the text says so. */
    @Override
    public String getApp() {
        return PaymentApp.OTHER_BANK;
    }

    /** True if the text names a bank, DuitNow or FPX. */
    @Override
    public boolean canParse(String text) {
        return text != null && mentions(text.toLowerCase());
    }

    /** Reads the notification like every app, but records which bank it came from. */
    @Override
    public ParsedNotification parse(String text) throws InvalidInputException {
        String lower = text == null ? "" : text.toLowerCase();
        return read(bankOf(lower), text);
    }

    /** MAE for Maybank, CIMB for CIMB or OCTO, otherwise OTHER_BANK. */
    static String bankOf(String lower) {
        if (lower.contains("maybank") || containsWord(lower, "mae")) {
            return PaymentApp.MAE;
        }
        if (lower.contains("cimb") || containsWord(lower, "octo")) {
            return PaymentApp.CIMB;
        }
        return PaymentApp.OTHER_BANK;
    }

    /** True when the lower-case text names a bank, DuitNow or FPX. */
    static boolean mentions(String lower) {
        if (lower.contains("maybank") || containsWord(lower, "mae") || lower.contains("cimb")
                || containsWord(lower, "octo")) {
            return true;
        }
        for (int i = 0; i < OTHER_BANK_WORDS.length; i++) {
            if (containsWord(lower, OTHER_BANK_WORDS[i])) {
                return true;
            }
        }
        return false;
    }
}
