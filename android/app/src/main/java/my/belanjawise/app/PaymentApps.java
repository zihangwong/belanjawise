package my.belanjawise.app;

/**
 * The payment apps whose notifications BelanjaWise reads, by Android package name, with the
 * PaymentApp code the server uses. Notifications of every other app are ignored and never leave the
 * phone. Plain arrays.
 */
final class PaymentApps {

    /** {package name, PaymentApp code on the server}. */
    private static final String[][] KNOWN = {
        {"my.com.tngdigital.ewallet", "TNG"},          // Touch 'n Go eWallet
        {"com.shopeepay.my", "SHOPEEPAY"},             // ShopeePay
        {"com.shopee.my", "SHOPEEPAY"},                // Shopee (ShopeePay inside Shopee)
        {"com.grabtaxi.passenger", "GRABPAY"},         // Grab (GrabPay)
        {"my.com.myboost", "BOOST"},                   // Boost
        {"com.maybank2u.life", "MAE"},                 // MAE by Maybank2u
        {"com.cimbmalaysia", "CIMB"},                  // CIMB Clicks
        {"com.cimb.octo.my", "CIMB"},                  // CIMB OCTO
        {"com.rhbgroup.rhbmobilebanking", "OTHER_BANK"}, // RHB Mobile Banking
        {"com.hongleong.hlb.connect", "OTHER_BANK"},   // Hong Leong Connect
        {"my.com.pbebank.pbengage", "OTHER_BANK"},     // Public Bank PB engage
        {"com.bigpay.android", "OTHER_BANK"},          // BigPay
    };

    /** In test builds, notifications posted with "adb shell cmd notification post" count too. */
    private static final String TEST_PACKAGE = "com.android.shell";

    private PaymentApps() {
    }

    /** The server's app code for this package, "" for the test package in debug builds, or null to ignore it. */
    static String codeFor(String packageName) {
        for (int i = 0; i < KNOWN.length; i++) {
            if (KNOWN[i][0].equals(packageName)) {
                return KNOWN[i][1];
            }
        }
        if (BuildConfig.DEBUG && TEST_PACKAGE.equals(packageName)) {
            return "";
        }
        return null;
    }

    /** True when the text has an amount like "RM12.50" or "RM 1,200": the only notifications worth sending. */
    static boolean hasAmount(String text) {
        String upper = text.toUpperCase();
        int at = upper.indexOf("RM");
        while (at >= 0) {
            int i = at + 2;
            while (i < upper.length() && upper.charAt(i) == ' ') {
                i++;
            }
            if (i < upper.length() && Character.isDigit(upper.charAt(i))) {
                return true;
            }
            at = upper.indexOf("RM", at + 2);
        }
        return false;
    }
}
