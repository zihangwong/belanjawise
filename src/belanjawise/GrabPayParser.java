package belanjawise;

/** Reads payment notifications from GrabPay (including GrabPay Later). (Person C) */
public class GrabPayParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.GRABPAY;
    }

    /** True if the text names GrabPay. */
    @Override
    public boolean canParse(String text) {
        return text != null && mentions(text.toLowerCase());
    }

    /** True when the lower-case text names GrabPay. "Grab" alone is a ride or food order, not the wallet. */
    static boolean mentions(String lower) {
        return containsAny(lower, "grabpay", "grab pay");
    }
}
