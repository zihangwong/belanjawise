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

    public static final String RHB = "RHB";
    public static final String HLB = "HLB";
    public static final String PUBLIC_BANK = "PUBLIC_BANK";
    public static final String AMBANK = "AMBANK";
    public static final String BANK_RAKYAT = "BANK_RAKYAT";
    public static final String BANK_ISLAM = "BANK_ISLAM";
    public static final String UOB_MY = "UOB_MY";
    public static final String BSN = "BSN";
    public static final String ALLIANCE = "ALLIANCE";
    public static final String GXBANK = "GXBANK";
    public static final String AEON_BANK = "AEON_BANK";
    public static final String RYT_BANK = "RYT_BANK";
    public static final String BOOST_BANK = "BOOST_BANK";
    public static final String BIGPAY = "BIGPAY";

    /** Every source code, in report order. */
    public static final String[] ALL = {TNG, SHOPEEPAY, GRABPAY, BOOST, MAE, CIMB,
        RHB, HLB, PUBLIC_BANK, AMBANK, BANK_RAKYAT, BANK_ISLAM, UOB_MY, BSN, ALLIANCE, GXBANK, AEON_BANK,
        RYT_BANK, BOOST_BANK, BIGPAY, OTHER_BANK, MANUAL};

    private static final String[] LABELS = {
        "Touch 'n Go", "ShopeePay", "GrabPay", "Boost", "Maybank MAE", "CIMB",
        "RHB", "Hong Leong Bank", "Public Bank MyPB", "AmBank", "Bank Rakyat", "Bank Islam", "UOB Malaysia", "BSN",
        "Alliance Bank", "GXBank", "AEON Bank", "Ryt Bank", "Boost Bank", "BigPay", "Other bank / DuitNow", "Manual entry"
    };

    /** Whether this source uses the completed bank payment alert format. */
    public static boolean isBank(String code) {
        return isKnown(code) && !MANUAL.equals(code) && !TNG.equals(code)
                && !SHOPEEPAY.equals(code) && !GRABPAY.equals(code) && !BOOST.equals(code);
    }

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
