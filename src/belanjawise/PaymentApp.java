package belanjawise;

/**
 * The payment apps BelanjaWise can read notifications from, plus MANUAL for entries typed by hand.
 * The code is saved as the "source" of each transaction; the label is shown to the user.
 */
public final class PaymentApp {

    public static final String MANUAL = "MANUAL";
    public static final String TNG = "TNG";
    public static final String SHOPEEPAY = "SHOPEEPAY";
    public static final String GRABPAY = "GRABPAY";
    public static final String BOOST = "BOOST";
    public static final String MAE = "MAE";
    public static final String CIMB = "CIMB";
    public static final String OTHER_BANK = "OTHER_BANK";

    /** Every source code, in report order. */
    public static final String[] ALL = {TNG, SHOPEEPAY, GRABPAY, BOOST, MAE, CIMB, OTHER_BANK, MANUAL};

    private static final String[] LABELS = {
        "Touch 'n Go", "ShopeePay", "GrabPay", "Boost", "Maybank MAE", "CIMB", "Other bank / DuitNow", "Manual entry"
    };

    private PaymentApp() {
    }

    /** Display label for a source code, or the code itself if it is unknown. */
    public static String label(String code) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].equals(code)) {
                return LABELS[i];
            }
        }
        return code;
    }

    /** True if the code is one of the sources above. */
    public static boolean isKnown(String code) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].equals(code)) {
                return true;
            }
        }
        return false;
    }
}
