package belanjawise;

/** All Unified Money accounts, in an array with a counter (no collections). Ids are given out in order. */
public class AccountStore {

    /** The most accounts one user may have. */
    public static final int MAX_PER_USER = 12;

    private MoneyAccount[] accounts = new MoneyAccount[16];
    private int count = 0;
    private int nextId = 1;

    /** Adds an account read from the file (keeps its id). */
    public void add(MoneyAccount account) {
        if (count == accounts.length) {
            MoneyAccount[] bigger = new MoneyAccount[accounts.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = accounts[i];
            }
            accounts = bigger;
        }
        accounts[count] = account;
        count++;
        if (account.getId() >= nextId) {
            nextId = account.getId() + 1;
        }
    }

    /**
     * Creates a new account with the next id and its first confirmed balance.
     *
     * @param kind       MoneyAccount.BANK, EWALLET or CASH
     * @param app        the PaymentApp code of its notifications, or "" for none (cash always uses Manual entry)
     * @param latestTxId the highest transaction id now: only later transactions change the estimate
     * @throws InvalidInputException when the name is blank or too long, the balance is negative, the app
     *                               does not fit the kind, another account already uses this app, or the
     *                               user has MAX_PER_USER accounts
     */
    public MoneyAccount create(String kind, String username, String name, String app, long balanceSen, String date,
                               int latestTxId) throws InvalidInputException {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty()) {
            throw new InvalidInputException("Please give the account a name.");
        }
        if (clean.length() > 40) {
            throw new InvalidInputException("Please keep the account's name to 40 characters.");
        }
        if (balanceSen < 0) {
            throw new InvalidInputException("The balance cannot be below RM0.00.");
        }
        String code = app == null ? "" : app.trim();
        if (MoneyAccount.BANK.equals(kind) && !code.isEmpty() && !PaymentApp.isBank(code)) {
            throw new InvalidInputException("Choose a bank for a bank account.");
        }
        if (MoneyAccount.EWALLET.equals(kind) && !code.isEmpty() && (PaymentApp.isBank(code) || !PaymentApp.isKnown(code)
                || PaymentApp.MANUAL.equals(code))) {
            throw new InvalidInputException("Choose an e-wallet for an e-wallet account.");
        }
        if (MoneyAccount.CASH.equals(kind)) {
            code = PaymentApp.MANUAL;
        }
        if (!code.isEmpty() && forApp(username, code) != null) {
            throw new InvalidInputException("You already have an account for this app.");
        }
        if (forUser(username).length >= MAX_PER_USER) {
            throw new InvalidInputException("You can have up to " + MAX_PER_USER + " accounts.");
        }
        MoneyAccount account = MoneyAccount.create(kind, nextId, username, clean, code, balanceSen, date, latestTxId);
        add(account);
        return account;
    }

    /** This user's account with this id, or null. */
    public MoneyAccount find(int id, String username) {
        for (int i = 0; i < count; i++) {
            if (accounts[i].getId() == id && accounts[i].getUsername().equalsIgnoreCase(username)) {
                return accounts[i];
            }
        }
        return null;
    }

    /** This user's account whose notifications come from this app, or null. */
    public MoneyAccount forApp(String username, String app) {
        if (app == null || app.isEmpty()) {
            return null;
        }
        for (int i = 0; i < count; i++) {
            if (accounts[i].getApp().equals(app) && accounts[i].getUsername().equalsIgnoreCase(username)) {
                return accounts[i];
            }
        }
        return null;
    }

    /** This user's accounts, in the order they were added. */
    public MoneyAccount[] forUser(String username) {
        int matches = 0;
        for (int i = 0; i < count; i++) {
            if (accounts[i].getUsername().equalsIgnoreCase(username)) {
                matches++;
            }
        }
        MoneyAccount[] result = new MoneyAccount[matches];
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (accounts[i].getUsername().equalsIgnoreCase(username)) {
                result[next++] = accounts[i];
            }
        }
        return result;
    }

    /** Deletes this user's account. Returns false when there is no such account. */
    public boolean delete(int id, String username) {
        for (int i = 0; i < count; i++) {
            if (accounts[i].getId() == id && accounts[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < count - 1; j++) {
                    accounts[j] = accounts[j + 1];
                }
                count--;
                accounts[count] = null;
                return true;
            }
        }
        return false;
    }

    /** Deletes every account of this user; returns how many. */
    public int deleteAllForUser(String username) {
        int removed = 0;
        int i = 0;
        while (i < count) {
            if (accounts[i].getUsername().equalsIgnoreCase(username)) {
                delete(accounts[i].getId(), username);
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    /** How many accounts there are (all users). */
    public int size() {
        return count;
    }

    /** The account at this position (0 to size() - 1). */
    public MoneyAccount get(int index) {
        return accounts[index];
    }
}
