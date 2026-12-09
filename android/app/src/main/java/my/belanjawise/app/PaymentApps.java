package my.belanjawise.app;

import belanjawise.PaymentApp;

/**
 * The payment apps whose notifications BelanjaWise reads, by Android package name, with the
 * PaymentApp code the server uses. Notifications of every other app are ignored and never leave the
 * phone. Plain arrays.
 */
final class PaymentApps {

    /** {package name, PaymentApp code on the server}. */
    private static final String[][] KNOWN = {
        {"my.com.tngdigital.ewallet", PaymentApp.TNG},
        {"com.shopeepay.my", PaymentApp.SHOPEEPAY},
        {"com.shopee.my", PaymentApp.SHOPEEPAY},
        {"com.grabtaxi.passenger", PaymentApp.GRABPAY},
        {"my.com.myboost", PaymentApp.BOOST},
        {"com.maybank2u.life", PaymentApp.MAE},
        {"com.cimbmalaysia", PaymentApp.CIMB},
        {"com.cimb.octo.my", PaymentApp.CIMB},
        {"com.cimb.cimbocto", PaymentApp.CIMB},
        {"com.rhbgroup.rhbmobilebanking", PaymentApp.RHB},
        {"com.hongleong.hlb.connect", PaymentApp.HLB},
        {"my.com.hongleongconnect.mobileconnect", PaymentApp.HLB},
        {"my.com.pbebank.pbengage", PaymentApp.PUBLIC_BANK},
        {"com.pbb.mypb", PaymentApp.PUBLIC_BANK},
        {"com.ambank.ambankonline", PaymentApp.AMBANK},
        {"com.irakyatmob.bkrm", PaymentApp.BANK_RAKYAT},
        {"com.bankislam.bimbmobile", PaymentApp.BANK_ISLAM},
        {"com.uob.mightymy", PaymentApp.UOB_MY},
        {"com.bsn.mybsn", PaymentApp.BSN},
        {"com.alliance.AOPMobileApp", PaymentApp.ALLIANCE},
        {"my.com.gxbank.app", PaymentApp.GXBANK},
        {"com.personal.adb", PaymentApp.AEON_BANK},
        {"my.rytbank.app", PaymentApp.RYT_BANK},
        {"co.myboostbank.boostberhad", PaymentApp.BOOST_BANK},
        {"com.bigpay.android", PaymentApp.BIGPAY},
        {"com.tpaay.bigpay", PaymentApp.BIGPAY},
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
