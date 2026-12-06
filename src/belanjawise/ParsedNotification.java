package belanjawise;

/** What a NotificationParser understood from one pasted or imported payment notification. */
public class ParsedNotification {

    private final String app;
    private final String type;
    private final long amountSen;
    private final String merchant;
    private final String fixedCategory;

    /**
     * @param app           a PaymentApp code: which app sent the notification
     * @param type          "EXPENSE", "INCOME" or "TRANSFER"
     * @param merchant      the name after "to"/"from"/"at", or "" if none was found
     * @param fixedCategory the category when the type decides it (TRANSFER_IN, REFUND, INTERNAL);
     *                      null for an expense, which still has to be classified
     */
    public ParsedNotification(String app, String type, long amountSen, String merchant, String fixedCategory) {
        this.app = app;
        this.type = type;
        this.amountSen = amountSen;
        this.merchant = merchant;
        this.fixedCategory = fixedCategory;
    }

    /** Older form for Touch 'n Go notifications; same as passing PaymentApp.TNG as the app. */
    public ParsedNotification(String type, long amountSen, String merchant, String fixedCategory) {
        this(PaymentApp.TNG, type, amountSen, merchant, fixedCategory);
    }

    /** The PaymentApp code of the app that sent the notification. */
    public String getApp() {
        return app;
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
