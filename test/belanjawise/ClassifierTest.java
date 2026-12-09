package belanjawise;

/** Tests for Task 4 (Person C): MerchantClassifier. */
public class ClassifierTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        normalizeChecks();

        RuleStore rules = new RuleStore();
        MerchantClassifier.seedDefaultKeywords(rules);
        MerchantClassifier classifier = new MerchantClassifier(rules);

        Check.equal("keyword: restoran", "FOOD", classifier.classify("ali", "Restoran Ah Seng"));
        Check.equal("keyword: petronas", "TRANSPORT", classifier.classify("ali", "Petronas SS2"));
        Check.equal("whole word: PLUSH TOYS is not PLUS", null, classifier.classify("ali", "Plush Toys"));
        Check.equal("unknown merchant", null, classifier.classify("ali", "Tan Ah Kow"));
        Check.equal("food delivery: Grab Food is FOOD", "FOOD", classifier.classify("ali", "Grab Food"));
        Check.equal("food delivery: ShopeeFood is FOOD", "FOOD", classifier.classify("ali", "ShopeeFood"));
        Check.equal("food delivery: foodpanda is FOOD", "FOOD", classifier.classify("ali", "foodpanda"));
        Check.equal("a Grab ride stays TRANSPORT", "TRANSPORT", classifier.classify("ali", "Grab Car"));

        classifier.learn("ali", "Restoran Ah Seng", "SHOPPING");
        Check.equal("learned rule wins for ali", "SHOPPING", classifier.classify("ali", "RESTORAN AH SENG"));
        Check.equal("learned rule is per user", "FOOD", classifier.classify("bob", "Restoran Ah Seng"));
    }

    private static void normalizeChecks() {
        Check.equal("normalize: parentheses and spaces",
                "99 SPEEDMART", MerchantClassifier.normalize("  99 Speedmart  (Taman Megah) "));
        Check.equal("normalize: sdn bhd",
                "RESTORAN AH SENG", MerchantClassifier.normalize("Restoran Ah Seng Sdn. Bhd."));
        Check.equal("normalize: (M) sdn bhd",
                "MR DIY", MerchantClassifier.normalize("MR. DIY (M) SDN BHD"));
    }
}
