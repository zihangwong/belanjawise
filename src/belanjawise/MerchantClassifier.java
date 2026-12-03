package belanjawise;

/**
 * Picks a category for a merchant name: first the user's learned rule,
 * then the Malaysian keyword table. (Task 4, Person C)
 */
public class MerchantClassifier {

    private final RuleStore rules;

    /** @param rules keyword and merchant rules */
    public MerchantClassifier(RuleStore rules) {
        this.rules = rules;
    }

    /**
     * Upper-cases, removes text in parentheses, '.' and ',', collapses spaces and
     * drops a trailing SDN BHD / BHD / PLT. "Restoran Ah Seng Sdn. Bhd." becomes "RESTORAN AH SENG".
     */
    public static String normalize(String merchant) {
        throw new UnsupportedOperationException("TODO Task 4");
    }

    /** The category for this merchant (learned rule, then keyword as a whole word), or null if unknown. */
    public String classify(String username, String merchant) {
        throw new UnsupportedOperationException("TODO Task 4");
    }

    /** Remembers the user's choice for this merchant (normalised first). */
    public void learn(String username, String merchant, String category) {
        throw new UnsupportedOperationException("TODO Task 4");
    }

    /** Adds the default Malaysian keyword table to the rules. */
    public static void seedDefaultKeywords(RuleStore rules) {
        throw new UnsupportedOperationException("TODO Task 4");
    }
}
