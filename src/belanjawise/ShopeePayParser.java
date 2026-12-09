package belanjawise;

/** Reads payment notifications from ShopeePay (including SPayLater). (Person C) */
public class ShopeePayParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.SHOPEEPAY;
    }

    /** True if the text names ShopeePay or SPayLater. */
    @Override
    public boolean canParse(String text) {
        return text != null && mentions(text.toLowerCase());
    }

    /** True when the lower-case text names ShopeePay. "Shopee" alone is a shop, not the wallet. */
    static boolean mentions(String lower) {
        return containsAny(lower, "shopeepay", "shopee pay", "spaylater");
    }
}
