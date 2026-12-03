package belanjawise;

/** A category one user chose for one merchant; used first the next time that merchant appears. */
public class MerchantRule {

    private final String username;
    private final String merchantNorm;
    private String category;

    /** @param merchantNorm the merchant name after MerchantClassifier.normalize() */
    public MerchantRule(String username, String merchantNorm, String category) {
        this.username = username;
        this.merchantNorm = merchantNorm;
        this.category = category;
    }

    /** Owner of this rule. */
    public String getUsername() {
        return username;
    }

    /** Normalised merchant name. */
    public String getMerchantNorm() {
        return merchantNorm;
    }

    /** Category code. */
    public String getCategory() {
        return category;
    }

    /** Changes the category (the user corrected it again). */
    public void setCategory(String category) {
        this.category = category;
    }
}
