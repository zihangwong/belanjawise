package belanjawise;

/**
 * One money movement for one user. Abstract parent of Expense, Income and Transfer,
 * which each decide their own type, sign and one-line description (polymorphism).
 */
public abstract class Transaction {

    private final int id;
    private final String username;
    private final String date;
    private final long amountSen;
    private String category;
    private final String description;
    private final String source;

    /**
     * @param id          unique number, from TransactionStore.nextId()
     * @param date        yyyy-MM-dd
     * @param amountSen   always positive; the subclass decides the sign
     * @param category    a code from Category
     * @param description free text; '|' and line breaks are replaced so it fits on one file line
     * @param source      "MANUAL" or "TNG"
     */
    protected Transaction(int id, String username, String date, long amountSen,
                          String category, String description, String source) {
        this.id = id;
        this.username = username;
        this.date = date;
        this.amountSen = amountSen;
        this.category = category;
        this.description = sanitize(description);
        this.source = source;
    }

    /** Unique transaction number. */
    public int getId() {
        return id;
    }

    /** Owner of this transaction. */
    public String getUsername() {
        return username;
    }

    /** Date as yyyy-MM-dd. */
    public String getDate() {
        return date;
    }

    /** Amount in sen, always positive. */
    public long getAmountSen() {
        return amountSen;
    }

    /** Category code. */
    public String getCategory() {
        return category;
    }

    /** Changes the category code (used by "Change category"). */
    public void setCategory(String category) {
        this.category = category;
    }

    /** Description or merchant name, already sanitised. */
    public String getDescription() {
        return description;
    }

    /** "MANUAL" or "TNG". */
    public String getSource() {
        return source;
    }

    /** "EXPENSE", "INCOME" or "TRANSFER". */
    public abstract String getType();

    /** Effect on the user's balance: negative for expenses, positive for income, 0 for transfers. */
    public abstract long signedAmount();

    /** One display line, e.g. "#7  2026-12-03  -RM12.50  Food  Restoran A". */
    public abstract String describe();

    /** Builds the describe() line with the given sign character. Used by the subclasses. */
    protected String describeWithSign(String sign) {
        return "#" + id + "  " + date + "  " + sign + Money.format(amountSen) + "  "
                + Category.label(category) + "  " + description;
    }

    /** The line saved in transactions.txt: id|username|TYPE|date|amountSen|CATEGORY|description|source */
    public String toFileLine() {
        return id + "|" + username + "|" + getType() + "|" + date + "|" + amountSen + "|"
                + category + "|" + sanitize(description) + "|" + source;
    }

    /** Makes text safe for our '|'-separated files: '|' becomes '/', line breaks become spaces. */
    public static String sanitize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
