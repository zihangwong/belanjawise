package belanjawise;

import java.util.regex.Pattern;

/** Recognizes completed bank alerts before they are queued or saved. */
public final class BankNotification {

    private static final Pattern AMOUNT = Pattern.compile(
            "(?iu)(?<![\\p{L}\\p{N}])(?:RM|MYR)[\\s\\p{Z}]*[0-9]");
    private static final Pattern NOT_PAYMENT = Pattern.compile(
            "(?iu)\\b(?:otp|tac|passcode|verification code|security code|one[- ]time(?: password| code)?"
            + "|approve|approval request|authorize|authorise|verify|confirm(?: your| this| payment| transaction)"
            + "|request received|received your request|pending|processing|will be|will receive|not completed"
            + "|not successful|unsuccessful|declined|failed|rejected|cancelled|canceled|scheduled|due|reminder"
            + "|promo|promotion|offer|claim|earn|gagal|ditolak|belum selesai|kod pengesahan|luluskan"
            + "|sahkan|kelulusan|peringatan|tuntut|promosi)\\b");
    private static final Pattern COMPLETED = Pattern.compile(
            "(?iu)\\b(?:paid|debited|credited|transferred|received|refunded|was charged|has been charged"
            + "|(?:payment|purchase|transfer|transaction|refund|cashback|duitnow|fpx)\\b.{0,160}"
            + "\\b(?:successful(?:ly)?|completed|approved)"
            + "|successful (?:payment|purchase|transfer|transaction)"
            + "|(?:bayaran|pembayaran|pindahan|pemindahan|transaksi|duitnow)\\s+(?:(?:anda|telah)\\s+){0,2}berjaya"
            + "|diterima|dikreditkan|didebitkan|dipindahkan|dibayar)\\b");

    private BankNotification() {
    }

    /** True for an RM or MYR amount in a completed payment alert without an approval or offer prompt. */
    public static boolean looksCompleted(String text) {
        return text != null && AMOUNT.matcher(text).find()
                && !NOT_PAYMENT.matcher(text).find() && COMPLETED.matcher(text).find();
    }
}
