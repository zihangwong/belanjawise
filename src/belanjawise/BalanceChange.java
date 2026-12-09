package belanjawise;

/**
 * One line of an account's history in Unified Money: the account was opened with a balance, or the
 * user checked the real balance and BelanjaWise's estimate was replaced (a reconciliation). Both the
 * estimate and the real amount are kept, so the difference stays visible.
 */
public class BalanceChange {

    /** The account was added with its first balance. */
    public static final String OPENED = "OPENED";
    /** The user entered the real balance in place of the estimate. */
    public static final String RECONCILED = "RECONCILED";

    private final int id;
    private final String username;
    private final int accountId;
    private final String accountName;
    private final String dateTime;
    private final String kind;
    private final long estimatedSen;
    private final long actualSen;

    /**
     * @param dateTime     yyyy-MM-dd HH:mm
     * @param kind         OPENED or RECONCILED
     * @param estimatedSen what BelanjaWise estimated just before (equal to actualSen when opened)
     * @param actualSen    the balance the user entered
     */
    public BalanceChange(int id, String username, int accountId, String accountName, String dateTime, String kind,
                         long estimatedSen, long actualSen) {
        this.id = id;
        this.username = username;
        this.accountId = accountId;
        this.accountName = accountName;
        this.dateTime = dateTime;
        this.kind = kind;
        this.estimatedSen = estimatedSen;
        this.actualSen = actualSen;
    }

    /** The change's id. */
    public int getId() {
        return id;
    }

    /** The owner. */
    public String getUsername() {
        return username;
    }

    /** The account it belongs to. */
    public int getAccountId() {
        return accountId;
    }

    /** The account's name at the time. */
    public String getAccountName() {
        return accountName;
    }

    /** When, as yyyy-MM-dd HH:mm. */
    public String getDateTime() {
        return dateTime;
    }

    /** OPENED or RECONCILED. */
    public String getKind() {
        return kind;
    }

    /** What BelanjaWise estimated just before. */
    public long getEstimatedSen() {
        return estimatedSen;
    }

    /** The real balance the user entered. */
    public long getActualSen() {
        return actualSen;
    }

    /** actual - estimated: how far the estimate was off (0 when opened). */
    public long difference() {
        return actualSen - estimatedSen;
    }

    /** The balance_log.txt line: id|username|accountId|dateTime|KIND|estimatedSen|actualSen|accountName. */
    public String toFileLine() {
        return id + "|" + Transaction.sanitize(username) + "|" + accountId + "|" + dateTime + "|" + kind + "|" + estimatedSen
                + "|" + actualSen + "|" + Transaction.sanitize(accountName);
    }
}
