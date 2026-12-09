package belanjawise;

/**
 * Reads Touch 'n Go eWallet notifications. TNG notifications often do not name the app
 * ("You have paid RM12.50 to RESTORAN AH SENG."), so this parser also takes any text with an
 * RM amount that names no other app. NotificationReader therefore asks it last. (Person C)
 */
public class TngNotificationParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.TNG;
    }

    /** True if the text names Touch 'n Go, or has an RM amount and names no other app. */
    @Override
    public boolean canParse(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase();
        if (mentions(lower)) {
            return true;
        }
        return findFirstAmount(text) > 0 && !mentionsOtherApp(lower);
    }

    /** True when the lower-case text names Touch 'n Go. */
    /** The sender line names Touch 'n Go only when it says so: an amount alone does not make it a TNG header. */
    @Override
    public boolean namedIn(String header) {
        return header != null && mentions(header.toLowerCase());
    }

    static boolean mentions(String lower) {
        return containsAny(lower, "touch 'n go", "touch n go", "touch'n go", "touchngo", "go+")
                || containsWord(lower, "tng");
    }
}
