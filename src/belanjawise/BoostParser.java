package belanjawise;

/** Reads payment notifications from the Boost e-wallet. (Person C) */
public class BoostParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.BOOST;
    }

    /** True if the text names the Boost wallet. */
    @Override
    public boolean canParse(String text) {
        return text != null && mentions(text.toLowerCase());
    }

    /** True when the lower-case text names Boost as a word, but not the Boost Juice shop. */
    static boolean mentions(String lower) {
        return containsWord(lower, "boost") && !lower.contains("boost juice");
    }
}
