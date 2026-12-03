package belanjawise;

/** What TngNotificationParser understood from one pasted TNG notification. */
public class ParsedNotification {

    private final String type;
    private final long amountSen;
    private final String merchant;
    private final String fixedCategory;

    /**
     * @param type          "EXPENSE", "INCOME" or "TRANSFER"
     * @param merchant      the name after "to"/"from"/"at", or "" if none was found
     * @param fixedCategory the category when the type decides it (TRANSFER_IN, REFUND, INTERNAL);
     *                      null for an expense, which still has to be classified
     */
    public ParsedNotification(String type, long amountSen, String merchant, String fixedCategory) {
        this.type = type;
        this.amountSen = amountSen;
        this.merchant = merchant;
        this.fixedCategory = fixedCategory;
    }

    /** "EXPENSE", "INCOME" or "TRANSFER". */
    public String getType() {
        return type;
    }

    /** Amount in sen. */
    public long getAmountSen() {
        return amountSen;
    }

    /** Merchant or person name, or "". */
    public String getMerchant() {
        return merchant;
    }

    /** Category decided by the type, or null when it must be classified. */
    public String getFixedCategory() {
        return fixedCategory;
    }
}
