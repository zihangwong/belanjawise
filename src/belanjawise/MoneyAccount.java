package belanjawise;

/**
 * One place where the user keeps money: a bank account, an e-wallet or cash (Unified Money).
 *
 * BelanjaWise can't read a bank's live balance. The user tells it the real balance (the "confirmed"
 * balance, with the moment it was confirmed); after that the balance is estimated from the payment
 * notifications of this account's app. Each kind of account decides which transactions are its own
 * and which way an own-account transfer usually goes (polymorphism).
 */
public abstract class MoneyAccount {

    /** Kind code of a bank account. */
    public static final String BANK = "BANK";
    /** Kind code of an e-wallet. */
    public static final String EWALLET = "EWALLET";
    /** Kind code of cash. */
    public static final String CASH = "CASH";

    private final int id;
    private final String username;
    private String name;
    private final String app;
    private long confirmedSen;
    private String confirmedDate;
    private int confirmedAfterTx;

    /**
     * @param app              the PaymentApp code whose notifications belong to this account ("" for none)
     * @param confirmedSen     the last balance the user confirmed
     * @param confirmedDate    the day it was confirmed, yyyy-MM-dd
     * @param confirmedAfterTx the highest transaction id that already existed then (later ids change the balance)
     */
    protected MoneyAccount(int id, String username, String name, String app, long confirmedSen, String confirmedDate,
                           int confirmedAfterTx) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.app = app == null ? "" : app;
        this.confirmedSen = confirmedSen;
        this.confirmedDate = confirmedDate;
        this.confirmedAfterTx = confirmedAfterTx;
    }

    /** BANK, EWALLET or CASH. */
    public abstract String getKind();

    /**
     * Which way an own-account transfer goes when its notification does not say: true when money
     * usually comes in (e-wallet reloads, cash withdrawals), false when it usually goes out (a bank).
     */
    public abstract boolean transfersUsuallyComeIn();

    /** True when this transaction is this account's: it came from this account's app. */
    public boolean owns(Transaction t) {
        return t != null && !app.isEmpty() && app.equals(t.getSource());
    }

    /** True when a transaction changes this account's estimate: made after the balance was confirmed. */
    public boolean isAfterConfirmation(Transaction t) {
        return t.getId() > confirmedAfterTx && t.getDate() != null && t.getDate().compareTo(confirmedDate) >= 0;
    }

    /** Sets a new confirmed balance (the user checked the real one), as of today and the latest transaction. */
    public void confirm(long balanceSen, String date, int latestTxId) {
        this.confirmedSen = balanceSen;
        this.confirmedDate = date;
        this.confirmedAfterTx = latestTxId;
    }

    /** The account's id. */
    public int getId() {
        return id;
    }

    /** The owner. */
    public String getUsername() {
        return username;
    }

    /** The name the user gave it, e.g. "Maybank savings". */
    public String getName() {
        return name;
    }

    /** Renames the account (the caller checks the name). */
    public void setName(String name) {
        this.name = name;
    }

    /** The PaymentApp code whose notifications belong here, or "". */
    public String getApp() {
        return app;
    }

    /** The last confirmed balance, in sen. */
    public long getConfirmedSen() {
        return confirmedSen;
    }

    /** The day the balance was last confirmed, yyyy-MM-dd. */
    public String getConfirmedDate() {
        return confirmedDate;
    }

    /** The highest transaction id that existed when the balance was confirmed. */
    public int getConfirmedAfterTx() {
        return confirmedAfterTx;
    }

    /** The accounts.txt line: id|username|KIND|app|name|confirmedSen|confirmedDate|confirmedAfterTx. */
    public String toFileLine() {
        return id + "|" + Transaction.sanitize(username) + "|" + getKind() + "|" + app + "|" + Transaction.sanitize(name) + "|"
                + confirmedSen + "|" + confirmedDate + "|" + confirmedAfterTx;
    }

    /**
     * Creates an account of the given kind (the factory for the three subclasses).
     *
     * @throws InvalidInputException when the kind is not BANK, EWALLET or CASH
     */
    public static MoneyAccount create(String kind, int id, String username, String name, String app, long confirmedSen,
                                      String confirmedDate, int confirmedAfterTx) throws InvalidInputException {
        if (BANK.equals(kind)) {
            return new BankAccount(id, username, name, app, confirmedSen, confirmedDate, confirmedAfterTx);
        }
        if (EWALLET.equals(kind)) {
            return new EWalletAccount(id, username, name, app, confirmedSen, confirmedDate, confirmedAfterTx);
        }
        if (CASH.equals(kind)) {
            return new CashAccount(id, username, name, confirmedSen, confirmedDate, confirmedAfterTx);
        }
        throw new InvalidInputException("Unknown account type: " + kind);
    }
}
