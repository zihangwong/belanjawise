package belanjawise.web;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import belanjawise.AIAdvisor;
import belanjawise.AIHelper;
import belanjawise.AccountStore;
import belanjawise.AdminUser;
import belanjawise.BalanceChange;
import belanjawise.BalanceLog;
import belanjawise.Budget;
import belanjawise.BudgetStore;
import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.FileManager;
import belanjawise.Goal;
import belanjawise.GoalStore;
import belanjawise.Income;
import belanjawise.InvalidInputException;
import belanjawise.MemberUser;
import belanjawise.MerchantClassifier;
import belanjawise.MerchantRule;
import belanjawise.Money;
import belanjawise.MoneyAccount;
import belanjawise.MoneyMoves;
import belanjawise.NotificationParser;
import belanjawise.NotificationReader;
import belanjawise.ParsedNotification;
import belanjawise.PasswordUtil;
import belanjawise.PaymentApp;
import belanjawise.ProfileStore;
import belanjawise.ReportGenerator;
import belanjawise.RuleStore;
import belanjawise.TngNotificationParser;
import belanjawise.Transaction;
import belanjawise.TransactionStore;
import belanjawise.Transfer;
import belanjawise.TransferDirection;
import belanjawise.User;
import belanjawise.UserStore;

/**
 * The web version's data: the same stores, files and rules as the console App, loaded from the same
 * data/ folder and config.txt. Every rule (classification, parsing, reports, AI, advice) comes
 * unchanged from package belanjawise; this class only wires them together for the web pages.
 */
public class WebLedger {

    private final FileManager files;
    private final String configPath;
    private final UserStore users = new UserStore();
    private final TransactionStore transactions = new TransactionStore();
    private final BudgetStore budgets = new BudgetStore();
    private final GoalStore goals = new GoalStore();
    private final AccountStore accounts = new AccountStore();
    private final BalanceLog balanceLog = new BalanceLog();
    private final MoneyMoves moves = new MoneyMoves();
    private final ReviewStore reviews;
    private final RuleStore rules = new RuleStore();
    private final ProfileStore profiles = new ProfileStore();
    private final MerchantClassifier classifier;
    private final ReportGenerator reports;
    private final int skippedLines;
    /** Copies the data files to Supabase after every save, or null when Supabase is not set up. */
    private final SupabaseSync cloud;
    private final String dataDir;

    /**
     * Loads every file, and on the first run creates the admin account and the Malaysian keywords.
     * The admin password is the ADMIN_PASSWORD environment variable when it is set (always set it on a
     * public server), otherwise admin123.
     *
     * @param dataDir    normally "data", shared with the console version
     * @param configPath normally "config.txt", shared with the console version
     */
    public WebLedger(String dataDir, String configPath) {
        this(dataDir, configPath, null);
    }

    /**
     * Like WebLedger(dataDir, configPath), but first downloads the data files from Supabase, and
     * uploads them again after every save.
     *
     * @param cloud the Supabase sync, or null for local files only
     * @throws IllegalStateException when Supabase can't be read; starting with empty data would make
     *                               the next save overwrite everything stored there
     */
    public WebLedger(String dataDir, String configPath, SupabaseSync cloud) {
        this.files = new FileManager(dataDir);
        this.configPath = configPath;
        this.cloud = cloud;
        this.dataDir = dataDir;
        if (cloud != null) {
            try {
                cloud.pull();
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Can't read the data from Supabase (" + e.getMessage()
                        + "). Not starting, so nothing there gets overwritten.", e);
            }
        }
        skippedLines = files.loadAll(users, transactions, budgets, rules, profiles) + files.loadGoals(goals)
                + files.loadMoney(accounts, balanceLog, moves);
        reviews = new ReviewStore(new File(dataDir, "reviews.txt"), this::pushToCloud);
        if (users.size() == 0) {
            users.add(new AdminUser("admin", PasswordUtil.hashSecure(adminPassword())));
        }
        if (rules.keywordCount() == 0) {
            MerchantClassifier.seedDefaultKeywords(rules);
        }
        classifier = new MerchantClassifier(rules);
        reports = new ReportGenerator(transactions, budgets, users);
        save();
    }

    /** The first-run admin password: ADMIN_PASSWORD when set, otherwise admin123. */
    static String adminPassword() {
        String fromEnv = System.getenv("ADMIN_PASSWORD");
        return fromEnv == null || fromEnv.isBlank() ? "admin123" : fromEnv.trim();
    }

    /** How many unreadable lines were skipped while loading. */
    public int skippedLines() {
        return skippedLines;
    }

    /** Writes every store to its file, and to Supabase when it is set up. */
    public synchronized void save() {
        files.saveAll(users, transactions, budgets, rules, profiles);
        files.saveGoals(goals);
        files.saveMoney(accounts, balanceLog, moves);
        if (cloud != null) {
            cloud.push();
        }
    }

    /** The data folder (data/ normally). */
    public String dataDir() {
        return dataDir;
    }

    /** Uploads changed data files to Supabase now (used for files other classes write, like sessions.txt). */
    public synchronized void pushToCloud() {
        if (cloud != null) {
            cloud.push();
        }
    }

    /** True when the data is also kept in Supabase. */
    public boolean usesCloud() {
        return cloud != null;
    }

    // ----- accounts -----

    /** The user with this name and password, or null. */
    public synchronized User login(String username, String password) {
        User user = users.find(username == null ? "" : username.trim());
        if (user == null || password == null || !user.checkPassword(password)) {
            return null;
        }
        if (PasswordUtil.needsUpgrade(user.getPasswordHash())) {
            // an older SHA-256 hash: store the password again, salted and slow
            user.setPasswordHash(PasswordUtil.hashSecure(password));
            save();
        }
        return user;
    }

    /** The user with this name, or null. */
    public synchronized User find(String username) {
        return users.find(username);
    }

    /**
     * Creates a member account.
     *
     * @param incomeText optional monthly income such as "3000"; blank skips it
     * @return null when created, otherwise what is wrong
     */
    public synchronized String register(String username, String password, String incomeText) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty() || password == null || password.isEmpty()) {
            return "Please enter a username and a password.";
        }
        for (int i = 0; i < name.length(); i++) {
            if (name.charAt(i) == '|' || Character.isWhitespace(name.charAt(i))) {
                return "A username cannot contain spaces or '|'.";
            }
        }
        if (users.find(name) != null) {
            return "That username is already taken.";
        }
        long income = 0;
        if (incomeText != null && !incomeText.trim().isEmpty()) {
            try {
                income = Money.parseSen(incomeText.trim());
            } catch (InvalidInputException e) {
                return "Monthly income: " + e.getMessage();
            }
        }
        users.add(new MemberUser(name, PasswordUtil.hashSecure(password)));
        if (income > 0) {
            profiles.setIncome(name, income);
        }
        save();
        return null;
    }

    /** All users, for the admin page. */
    public synchronized User[] allUsers() {
        User[] all = new User[users.size()];
        for (int i = 0; i < all.length; i++) {
            all[i] = users.get(i);
        }
        return all;
    }

    /**
     * Everything stored for this user as plain text, for "Download my data": income, payments,
     * budgets, goals, money accounts and their history, transfer directions, shop categories they
     * set, alerts they answered and their AI replies. The password is never included (only a salted
     * hash of it is stored).
     */
    public synchronized String exportText(String username, String lang) {
        StringBuilder b = new StringBuilder("BelanjaWise - ").append(I18n.t(lang, "All your data")).append('\n')
                .append(I18n.t(lang, "Username")).append(": ").append(username).append('\n')
                .append(I18n.t(lang, "Downloaded")).append(": ").append(now()).append(" (Asia/Kuala_Lumpur)\n")
                .append(I18n.t(lang, "Your password is not included: BelanjaWise keeps only a salted hash of it.")).append('\n');
        long income = profiles.getIncome(username);
        long target = profiles.getSavingsTarget(username);
        b.append('\n').append(I18n.t(lang, "Monthly income")).append(": ").append(income > 0 ? Money.format(income) : "-")
                .append('\n').append(I18n.t(lang, "Monthly savings target")).append(": ")
                .append(target >= 0 ? Money.format(target) : "-").append('\n').append(I18n.t(lang, "Monthly spending limit"))
                .append(": ").append(profiles.getSpendingLimit(username) > 0 ? Money.format(profiles.getSpendingLimit(username)) : "-")
                .append('\n');

        Transaction[] mine = transactions.forUser(username);
        section(b, lang, "Payments", mine.length, "id | date | type | amount | category | description | app");
        for (int i = 0; i < mine.length; i++) {
            Transaction t = mine[i];
            b.append(t.getId()).append(" | ").append(t.getDate()).append(" | ").append(t.getType()).append(" | ")
                    .append(Money.format(t.getAmountSen())).append(" | ").append(t.getCategory()).append(" | ")
                    .append(Transaction.sanitize(t.getDescription())).append(" | ").append(t.getSource()).append('\n');
        }
        Budget[] myBudgets = budgets.forUser(username);
        section(b, lang, "Budgets", myBudgets.length, "category | monthly limit");
        for (int i = 0; i < myBudgets.length; i++) {
            b.append(myBudgets[i].getCategory()).append(" | ").append(Money.format(myBudgets[i].getLimitSen())).append('\n');
        }
        Goal[] myGoals = goals.forUser(username);
        section(b, lang, "Goals", myGoals.length, "name | target | saved | deadline");
        for (int i = 0; i < myGoals.length; i++) {
            Goal g = myGoals[i];
            b.append(Transaction.sanitize(g.getName())).append(" | ").append(Money.format(g.getTargetSen())).append(" | ")
                    .append(Money.format(g.getSavedSen())).append(" | ").append(g.getDeadline() == null ? "-" : g.getDeadline())
                    .append('\n');
        }
        MoneyAccount[] myAccounts = accounts.forUser(username);
        section(b, lang, "Money accounts", myAccounts.length, "id | name | kind | app | confirmed balance | confirmed on");
        for (int i = 0; i < myAccounts.length; i++) {
            MoneyAccount a = myAccounts[i];
            b.append(a.getId()).append(" | ").append(Transaction.sanitize(a.getName())).append(" | ").append(a.getKind())
                    .append(" | ").append(a.getApp()).append(" | ").append(Money.format(a.getConfirmedSen())).append(" | ")
                    .append(a.getConfirmedDate()).append('\n');
        }
        BalanceChange[] history = balanceLog.forUser(username);
        section(b, lang, "Balance history", history.length, "date and time | account | kind | estimated | actual");
        for (int i = 0; i < history.length; i++) {
            BalanceChange c = history[i];
            b.append(c.getDateTime()).append(" | ").append(Transaction.sanitize(c.getAccountName())).append(" | ")
                    .append(c.getKind()).append(" | ").append(Money.format(c.getEstimatedSen())).append(" | ")
                    .append(Money.format(c.getActualSen())).append('\n');
        }
        String[] directions = new String[moves.size()];
        int n = 0;
        for (int i = 0; i < moves.size(); i++) {
            String[] parts = moves.lineAt(i).split("\\|", -1);
            if (parts.length == 4 && parts[1].equals(username)) {
                directions[n++] = parts[0] + " | " + parts[2] + " | " + parts[3];
            }
        }
        section(b, lang, "Transfer directions", n, "payment id | direction | other side");
        for (int i = 0; i < n; i++) {
            b.append(directions[i]).append('\n');
        }
        String[] shops = new String[rules.merchantRuleCount()];
        n = 0;
        for (int i = 0; i < rules.merchantRuleCount(); i++) {
            MerchantRule r = rules.merchantRuleAt(i);
            if (r.getUsername().equals(username)) {
                shops[n++] = r.getMerchantNorm() + " | " + r.getCategory();
            }
        }
        section(b, lang, "Shop categories you set", n, "shop | category");
        for (int i = 0; i < n; i++) {
            b.append(shops[i]).append('\n');
        }
        String[] answered = reviews.keysFor(username);
        section(b, lang, "Alerts and checks you answered", answered.length, "key");
        for (int i = 0; i < answered.length; i++) {
            b.append(answered[i]).append('\n');
        }
        String[] ai = files.aiLogFor(username);
        section(b, lang, "AI replies", ai.length, "date and time | feature | reply");
        for (int i = 0; i < ai.length; i++) {
            String[] parts = ai[i].split("\\|", 4);
            b.append(parts[0]).append(" | ").append(parts.length > 2 ? parts[2] : "").append(" | ")
                    .append(parts.length > 3 ? parts[3] : "").append('\n');
        }
        return b.toString();
    }

    /** A section title with its count, and the column names when there is something to list. */
    private static void section(StringBuilder b, String lang, String title, int count, String columns) {
        b.append('\n').append(I18n.t(lang, title)).append(" (").append(count).append(")\n");
        if (count > 0) {
            b.append(columns).append('\n');
        }
    }

    /**
     * Deletes everything stored for this user: payments, budgets, goals, money accounts and their
     * history, transfer directions, shop categories, income, answered alerts and their AI replies.
     * With withLogin the login goes too (never an admin's).
     *
     * @return how many records were deleted
     */
    public synchronized int deleteAllData(String username, boolean withLogin) {
        int deleted = transactions.deleteAllForUser(username) + budgets.deleteAllForUser(username)
                + goals.deleteAllForUser(username) + accounts.deleteAllForUser(username)
                + balanceLog.deleteAllForUser(username) + moves.deleteAllForUser(username)
                + rules.deleteAllForUser(username) + files.deleteAiLogFor(username) + reviews.keysFor(username).length;
        if (profiles.deleteForUser(username)) {
            deleted++;
        }
        reviews.deleteForUser(username);
        User user = users.find(username);
        if (withLogin && user != null && !(user instanceof AdminUser)) {
            users.delete(username);
        }
        save();
        return deleted;
    }

    // ----- services -----

    /** Transactions. */
    public TransactionStore transactions() {
        return transactions;
    }

    /** Budgets. */
    public BudgetStore budgets() {
        return budgets;
    }

    /** Optional monthly incomes. */
    public ProfileStore profiles() {
        return profiles;
    }

    /** Reports, budget warnings and the month summary for the AI. */
    public ReportGenerator reports() {
        return reports;
    }

    /** Files: reports, ai_log.txt. */
    public FileManager files() {
        return files;
    }

    /** A fresh advisor, so a config.txt added while the server runs is picked up. */
    public AIAdvisor advisor() {
        return new AIAdvisor(new AIHelper(configPath), files);
    }

    /** True when config.txt exists with an api_key line that is not blank. */
    public boolean aiConfigured() {
        File config = new File(configPath);
        if (!config.isFile()) {
            return false;
        }
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(config),
                StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                String t = line.trim();
                if (t.startsWith("api_key") && t.indexOf('=') > 0
                        && !t.substring(t.indexOf('=') + 1).trim().isEmpty()) {
                    return true;
                }
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }

    /** The rule-based category (learned rule, then keyword), or null. */
    public synchronized String classify(String username, String merchant) {
        String category = classifier.classify(username, merchant);
        return Category.INTERNAL.equals(category) ? null : category;
    }

    /** True when the user marked a payment to or from this name as a move between their own accounts before. */
    synchronized boolean isOwnAccountName(String username, String name) {
        return Category.INTERNAL.equals(classifier.classify(username, name));
    }

    /** Days apart that the two halves of one own transfer (out of one app, into another) may be. */
    static final int PAIR_DAYS = 1;

    /**
     * The other half of an own transfer: money sent to a person from one app and the same amount
     * received from a person in another app within PAIR_DAYS. Returns the newest match, or null.
     */
    synchronized Transaction pairOf(String username, Transaction t) {
        if (!isPersonTransfer(t)) {
            return null;
        }
        Transaction[] mine = transactions.forUser(username);
        for (int i = mine.length - 1; i >= 0; i--) {
            Transaction o = mine[i];
            if (o.getId() != t.getId() && isPersonTransfer(o) && !o.getType().equals(t.getType())
                    && o.getAmountSen() == t.getAmountSen() && !o.getSource().equals(t.getSource())
                    && daysApart(o.getDate(), t.getDate()) <= PAIR_DAYS) {
                return o;
            }
        }
        return null;
    }

    /** Money sent to a person, or received from one. */
    static boolean isPersonTransfer(Transaction t) {
        return t != null && ("EXPENSE".equals(t.getType()) && Category.TRANSFER_OUT.equals(t.getCategory())
                || "INCOME".equals(t.getType()) && Category.TRANSFER_IN.equals(t.getCategory()));
    }

    private static long daysApart(String a, String b) {
        try {
            return Math.abs(LocalDate.parse(a).toEpochDay() - LocalDate.parse(b).toEpochDay());
        } catch (java.time.format.DateTimeParseException | NullPointerException e) {
            return Long.MAX_VALUE;
        }
    }

    // ----- changing data -----

    /** Stores an expense, learns its category for next time, and saves. */
    public synchronized Transaction addExpense(String username, String description, long amountSen,
                                               String date, String source, String category) {
        Expense expense = new Expense(transactions.nextId(), username, date, amountSen, category,
                description, source);
        transactions.add(expense);
        classifier.learn(username, description, category);
        save();
        return expense;
    }

    /** Stores an income and saves. */
    public synchronized Transaction addIncome(String username, String description, long amountSen,
                                              String date, String source, String category) {
        Income income = new Income(transactions.nextId(), username, date, amountSen, category,
                description, source);
        transactions.add(income);
        save();
        return income;
    }

    /** Stores an internal transfer (reload, top-up, own account) and saves. */
    public synchronized Transaction addTransfer(String username, String description, long amountSen,
                                                String date, String source) {
        Transfer transfer = new Transfer(transactions.nextId(), username, date, amountSen,
                Category.INTERNAL, description, source);
        transactions.add(transfer);
        save();
        return transfer;
    }

    /** One of this user's transactions, or null. */
    public synchronized Transaction findOwn(String username, int id) {
        Transaction t = transactions.findById(id);
        return t != null && t.getUsername().equals(username) ? t : null;
    }

    /**
     * Changes one of the user's transactions: date, amount, description, category and payment app.
     * It keeps its id and type (expense, income or transfer; a transfer's category stays Internal).
     * For an expense the category is learned for the merchant. The caller checks the values.
     *
     * @return the changed transaction, or null when the user has no transaction with this id
     */
    public synchronized Transaction edit(String username, int id, String date, long amountSen, String description,
                                         String category, String source) {
        Transaction old = findOwn(username, id);
        if (old == null) {
            return null;
        }
        Transaction changed;
        if ("EXPENSE".equals(old.getType())) {
            changed = new Expense(id, username, date, amountSen, category, description, source);
            classifier.learn(username, description, category);
        } else if ("INCOME".equals(old.getType())) {
            changed = new Income(id, username, date, amountSen, category, description, source);
        } else {
            changed = new Transfer(id, username, date, amountSen, Category.INTERNAL, description, source);
        }
        transactions.delete(id, username);
        transactions.add(changed);
        save();
        return changed;
    }

    /** Changes a transaction's category (learning the merchant rule for an expense) and saves. */
    public synchronized void changeCategory(Transaction t, String category) {
        t.setCategory(category);
        if ("EXPENSE".equals(t.getType())) {
            classifier.learn(t.getUsername(), t.getDescription(), category);
        }
        save();
    }

    /**
     * Turns one of the user's expenses or incomes into an internal transfer (same id, date, amount and
     * description), for money moved between the user's own accounts. Returns the new transfer, or null.
     */
    public synchronized Transaction convertToTransfer(String username, int id) {
        Transaction t = findOwn(username, id);
        if (t == null || "TRANSFER".equals(t.getType())) {
            return null;
        }
        transactions.delete(id, username);
        Transfer transfer = new Transfer(t.getId(), username, t.getDate(), t.getAmountSen(), Category.INTERNAL,
                t.getDescription(), t.getSource());
        transactions.add(transfer);
        // money to or from this name is the user's own from now on (usually their own name at another bank)
        if (isPersonTransfer(t)) {
            classifier.learn(username, t.getDescription(), Category.INTERNAL);
        }
        // the money still went the same way: received means in, paid means out
        moves.record(id, username, "INCOME".equals(t.getType()) ? MoneyMoves.IN : MoneyMoves.OUT,
                TransferDirection.counterpart(t.getDescription(), t.getSource()));
        save();
        return transfer;
    }

    /**
     * Turns one of the user's transfers or incomes into an expense (same id, date, amount and
     * description), for a payment that was recorded as the wrong type. The category is a phone bill
     * for a mobile reload, otherwise what the user's rules and the keywords say, otherwise Other.
     * Returns the new expense, or null.
     */
    public synchronized Transaction convertToExpense(String username, int id) {
        Transaction t = findOwn(username, id);
        if (t == null || "EXPENSE".equals(t.getType())) {
            return null;
        }
        boolean wasOwnName = isOwnAccountName(username, t.getDescription());
        String category = NotificationParser.telcoIn(t.getDescription().toLowerCase()) != null ? Category.BILLS
                : classify(username, t.getDescription());
        if (category == null) {
            category = wasOwnName ? Category.TRANSFER_OUT : Category.OTHER;
        }
        if (wasOwnName) {
            classifier.learn(username, t.getDescription(), category);
        }
        transactions.delete(id, username);
        Expense expense = new Expense(t.getId(), username, t.getDate(), t.getAmountSen(), category, t.getDescription(),
                t.getSource());
        transactions.add(expense);
        moves.forget(id);
        save();
        return expense;
    }

    // ----- savings goals -----

    /** The savings goals of all users. */
    public GoalStore goals() {
        return goals;
    }

    /** The findings each user already answered. */
    public ReviewStore reviews() {
        return reviews;
    }

    /**
     * Creates a savings goal.
     *
     * @param targetText   the amount, e.g. "1500"
     * @param deadlineText yyyy-MM-dd, or blank for none
     * @return null when created, otherwise what is wrong
     */
    public synchronized String createGoal(String username, String name, String targetText, String deadlineText) {
        long target;
        try {
            target = Money.parseSen(targetText == null ? "" : targetText.trim());
        } catch (InvalidInputException e) {
            return e.getMessage();
        }
        String deadline = deadlineText == null ? "" : deadlineText.trim();
        if (!deadline.isEmpty()) {
            try {
                if (LocalDate.parse(deadline).isBefore(LocalDate.now())) {
                    return "The deadline is in the past.";
                }
            } catch (RuntimeException e) {
                return "The deadline must be a date like 2027-06-30.";
            }
        }
        try {
            goals.create(username, name, target, deadline);
        } catch (InvalidInputException e) {
            return e.getMessage();
        }
        save();
        return null;
    }

    /**
     * Puts money aside for a goal (or takes it out).
     *
     * @return null when done, otherwise what is wrong
     */
    public synchronized String addToGoal(String username, int id, String amountText, boolean takeOut) {
        Goal goal = goals.find(id, username);
        if (goal == null) {
            return "That goal does not exist.";
        }
        long amount;
        try {
            amount = Money.parseSen(amountText == null ? "" : amountText.trim());
        } catch (InvalidInputException e) {
            return e.getMessage();
        }
        goal.addSaved(takeOut ? -amount : amount, LocalDate.now().toString().substring(0, 7));
        save();
        return null;
    }

    /** Deletes one of the user's goals; false when there is no such goal. */
    public synchronized boolean deleteGoal(String username, int id) {
        boolean deleted = goals.delete(id, username);
        if (deleted) {
            save();
        }
        return deleted;
    }

    /** Everything the detectors and planners need about this user, as of today. */
    public synchronized UserData userData(String username) {
        return new UserData(username, transactions.forUser(username), LocalDate.now(), profiles.getIncome(username),
                profiles.getSavingsTarget(username), profiles.getSpendingLimit(username), budgets.forUser(username),
                goals.forUser(username), reviews);
    }

    /** Deletes one of the user's transactions and saves. */
    public synchronized boolean delete(String username, int id) {
        boolean deleted = transactions.delete(id, username);
        if (deleted) {
            moves.forget(id);
        }
        save();
        return deleted;
    }

    // ----- Unified Money -----

    /** All users' money accounts. */
    public AccountStore accounts() {
        return accounts;
    }

    /** The history of confirmed balances. */
    public BalanceLog balanceLog() {
        return balanceLog;
    }

    /** What notifications said about money moving. */
    public MoneyMoves moneyMoves() {
        return moves;
    }

    /** This user's balances now, worked out from their accounts and transactions. */
    public synchronized UnifiedMoney money(String username) {
        return UnifiedMoney.of(accounts.forUser(username), transactions.forUser(username), moves, LocalDate.now());
    }

    /**
     * Adds a bank, e-wallet or cash account with its balance now.
     *
     * @param kind        MoneyAccount.BANK, EWALLET or CASH
     * @param app         the PaymentApp code of its notifications, or "" for none
     * @param balanceText the balance now, e.g. "1250.40" or "0"
     * @return null when added, otherwise what is wrong
     */
    public synchronized String addAccount(String username, String kind, String app, String name, String balanceText) {
        long balance;
        try {
            balance = parseBalance(balanceText);
        } catch (InvalidInputException e) {
            return e.getMessage();
        }
        try {
            MoneyAccount account = accounts.create(kind, username, name, app, balance, LocalDate.now().toString(),
                    transactions.nextId() - 1);
            balanceLog.record(account, now(), BalanceChange.OPENED, balance, balance);
        } catch (InvalidInputException e) {
            return e.getMessage();
        }
        save();
        return null;
    }

    /**
     * Sets an account's real balance (and name): the estimate is replaced, and both are kept in the
     * history.
     *
     * @return the history line, or null when the account does not exist or the input is wrong
     *         (problem[0] then says what is wrong)
     */
    public synchronized BalanceChange reconcile(String username, int id, String balanceText, String name, String[] problem) {
        MoneyAccount account = accounts.find(id, username);
        if (account == null) {
            problem[0] = "That account does not exist.";
            return null;
        }
        long balance;
        try {
            balance = parseBalance(balanceText);
        } catch (InvalidInputException e) {
            problem[0] = e.getMessage();
            return null;
        }
        String clean = name == null ? "" : name.trim();
        if (!clean.isEmpty() && clean.length() <= 40) {
            account.setName(clean);
        }
        long estimate = money(username).balanceOf(id);
        account.confirm(balance, LocalDate.now().toString(), transactions.nextId() - 1);
        BalanceChange change = balanceLog.record(account, now(), BalanceChange.RECONCILED, estimate, balance);
        save();
        return change;
    }

    /** Deletes one of the user's accounts and its history (transactions stay). False when there is none. */
    public synchronized boolean deleteAccount(String username, int id) {
        if (!accounts.delete(id, username)) {
            return false;
        }
        balanceLog.deleteForAccount(username, id);
        save();
        return true;
    }

    /** A balance: "0" is allowed, otherwise a normal amount. */
    static long parseBalance(String text) throws InvalidInputException {
        String clean = text == null ? "" : text.trim().replace(",", "");
        if (clean.startsWith("RM") || clean.startsWith("rm")) {
            clean = clean.substring(2).trim();
        }
        if (clean.equals("0") || clean.equals("0.0") || clean.equals("0.00")) {
            return 0;
        }
        return Money.parseSen(clean);
    }

    /** Now as yyyy-MM-dd HH:mm, Malaysia time. */
    private static String now() {
        return java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Kuala_Lumpur")).toString().replace('T', ' ')
                .substring(0, 16);
    }

    /** Sets the monthly income (0 clears it) and saves. */
    public synchronized void setIncome(String username, long incomeSen) {
        profiles.setIncome(username, incomeSen);
        save();
    }

    /** Sets the monthly spending limit in sen (0 clears it) and saves. */
    public synchronized void setSpendingLimit(String username, long limitSen) {
        profiles.setSpendingLimit(username, limitSen);
        save();
    }

    /** Sets the monthly savings target in sen (-1 clears it, so 20% of the income is kept) and saves. */
    public synchronized void setSavingsTarget(String username, long targetSen) {
        profiles.setSavingsTarget(username, targetSen);
        save();
    }

    /** Sets a monthly budget and saves. */
    public synchronized void setBudget(String username, String category, long limitSen) {
        budgets.setLimit(username, category, limitSen);
        save();
    }

    // ----- notifications -----

    /**
     * Reads one notification with the team's NotificationReader (every app). Until that class is
     * finished it falls back to the TNG parser and guesses the app from the text.
     */
    public static ParsedNotification parseNotification(String text) throws InvalidInputException {
        ParsedNotification n;
        try {
            n = new NotificationReader().read(text);
        } catch (RuntimeException notReadyYet) {
            ParsedNotification tng = new TngNotificationParser().parse(text);
            n = new ParsedNotification(guessApp(text), tng.getType(), tng.getAmountSen(), tng.getMerchant(),
                    tng.getFixedCategory());
        }
        return normalizeTransfer(n, text);
    }

    private static ParsedNotification normalizeTransfer(ParsedNotification n, String text) {
        // Money moved between the user's own accounts is never spending.
        if ("EXPENSE".equals(n.getType()) && n.getFixedCategory() == null && isOwnTransfer(text)) {
            return new ParsedNotification(n.getApp(), "TRANSFER", n.getAmountSen(), n.getMerchant(),
                    Category.INTERNAL);
        }
        return n;
    }

    /**
     * True when the notification moves money between the user's own accounts (bank to e-wallet, a
     * wallet reload, paying off the user's credit card). A phone-plan reload or a shop whose name has
     * "top up" or "Boost" in it is not one.
     */
    static boolean isOwnTransfer(String text) {
        return NotificationParser.isOwnAccountMove(text);
    }

    /** The payment app a notification's text most likely came from (TNG when unsure). */
    static String guessApp(String text) {
        String lower = text == null ? "" : text.toLowerCase();
        if (lower.contains("shopee")) {
            return PaymentApp.SHOPEEPAY;
        }
        if (lower.contains("grab")) {
            return PaymentApp.GRABPAY;
        }
        if (lower.contains("boost")) {
            return PaymentApp.BOOST;
        }
        if (lower.contains("maybank") || containsWord(lower, "mae")) {
            return PaymentApp.MAE;
        }
        if (lower.contains("cimb")) {
            return PaymentApp.CIMB;
        }
        if (lower.contains("touch 'n go") || lower.contains("touch n go") || containsWord(lower, "tng")) {
            return PaymentApp.TNG;
        }
        if (lower.contains("duitnow") || lower.contains("bank")) {
            return PaymentApp.OTHER_BANK;
        }
        return PaymentApp.TNG;
    }

    /** True when word appears with no letter or digit right before or after it. */
    private static boolean containsWord(String text, String word) {
        int at = text.indexOf(word);
        while (at >= 0) {
            int after = at + word.length();
            boolean startOk = at == 0 || !Character.isLetterOrDigit(text.charAt(at - 1));
            boolean endOk = after >= text.length() || !Character.isLetterOrDigit(text.charAt(after));
            if (startOk && endOk) {
                return true;
            }
            at = text.indexOf(word, at + 1);
        }
        return false;
    }

    /**
     * Imports pasted notifications (blank line between them). Known merchants use the rules; unknown
     * ones ask the AI, and go to Other when it cannot help, so the user can fix them later.
     *
     * @return one line per notification, then "Imported X, skipped Y"
     */
    public String importNotifications(String username, String pasted, String date) {
        Imported[] all = importEach(username, pasted, date);
        StringBuilder result = new StringBuilder();
        int imported = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i].transaction == null) {
                result.append("Skipped: ").append(all[i].error);
            } else {
                Transaction t = all[i].transaction;
                result.append(t.describe()).append("  [").append(PaymentApp.label(t.getSource())).append(']');
                if (all[i].checkCategory) {
                    result.append("  (check the category)");
                } else if (all[i].categoryFromAi) {
                    result.append("  (category from AI)");
                }
                if ("EXPENSE".equals(t.getType())) {
                    String warning = reports.budgetWarning(username, t.getCategory(), date.substring(0, 7));
                    if (warning != null) {
                        result.append("\n  ").append(warning);
                    }
                }
                imported++;
            }
            result.append('\n');
        }
        result.append("Imported ").append(imported).append(", skipped ").append(all.length - imported);
        return result.toString();
    }

    /** What happened to one pasted notification. */
    public static class Imported {
        /** The saved transaction, or null when it was skipped. */
        public Transaction transaction;
        /** Why it was skipped (English), or null. */
        public String error;
        /** True when the AI chose the category. */
        public boolean categoryFromAi;
        /** True when nothing knew the shop and it went to Other: the user should check it. */
        public boolean checkCategory;
        /** The id of the other half when this was matched as one own transfer across two apps, else 0. */
        public int pairedWith;
    }

    /**
     * Imports pasted notifications (blank line between them), like importNotifications, but returns
     * one result per notification so the page can show them in the user's language.
     */
    public Imported[] importEach(String username, String pasted, String date) {
        return importEach(username, pasted, date, null);
    }

    /**
     * Like importEach, but every notification is saved under this payment app (when it is a known app
     * other than Manual) instead of the app guessed from the text. The phone app sends it, because it
     * knows which app showed the notification.
     */
    public Imported[] importEach(String username, String pasted, String date, String appHint) {
        boolean useHint = PaymentApp.isKnown(appHint) && !PaymentApp.MANUAL.equals(appHint);
        String[] blocks = splitBlocks(pasted);
        Imported[] results = new Imported[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            Imported r = new Imported();
            try {
                ParsedNotification n = PaymentApp.isBank(appHint)
                        ? normalizeTransfer(new NotificationReader().readBankAlert(appHint, blocks[i]), blocks[i])
                        : parseNotification(blocks[i]);
                String app = useHint ? appHint : n.getApp();
                String merchant = n.getMerchant() == null || n.getMerchant().isEmpty()
                        ? PaymentApp.label(app) : n.getMerchant();
                String learnedOwn = !"TRANSFER".equals(n.getType()) && isOwnAccountName(username, merchant)
                        ? ("INCOME".equals(n.getType()) ? MoneyMoves.IN : MoneyMoves.OUT) : null;
                if (learnedOwn != null) {
                    r.transaction = addTransfer(username, merchant, n.getAmountSen(), date, app);
                } else if ("EXPENSE".equals(n.getType())) {
                    String category = n.getFixedCategory() != null ? n.getFixedCategory() : classify(username, merchant);
                    if (category == null) {
                        category = askAiOrOther(username, merchant, n.getAmountSen());
                        r.checkCategory = Category.OTHER.equals(category);
                        r.categoryFromAi = !r.checkCategory;
                    }
                    r.transaction = addExpense(username, merchant, n.getAmountSen(), date, app, category);
                } else if ("INCOME".equals(n.getType())) {
                    r.transaction = addIncome(username, merchant, n.getAmountSen(), date, app, n.getFixedCategory());
                } else {
                    r.transaction = addTransfer(username, merchant, n.getAmountSen(), date, app);
                }
                rememberMove(username, r.transaction, blocks[i]);
                if (learnedOwn != null) {
                    recordMove(username, r.transaction.getId(), learnedOwn, merchant);
                } else {
                    Transaction other = pairOf(username, r.transaction);
                    if (other != null) {
                        convertToTransfer(username, other.getId());
                        r.transaction = convertToTransfer(username, r.transaction.getId());
                        r.pairedWith = other.getId();
                    }
                }
            } catch (InvalidInputException | RuntimeException e) {
                r.error = e.getMessage();
            }
            results[i] = r;
        }
        return results;
    }

    /**
     * Keeps what the notification said about where the money went, for Unified Money: the direction
     * and other side of an own-account transfer, or that a payment was made with a credit card.
     */
    private synchronized void recordMove(String username, int id, String direction, String counterpart) {
        moves.record(id, username, direction, counterpart);
        save();
    }

    private synchronized void rememberMove(String username, Transaction t, String text) {
        if ("TRANSFER".equals(t.getType())) {
            moves.record(t.getId(), username, TransferDirection.of(text, t.getSource()),
                    TransferDirection.counterpart(text, t.getSource()));
        } else if (TransferDirection.mentionsCard(text)) {
            moves.record(t.getId(), username, MoneyMoves.CARD, "");
        } else {
            return;
        }
        save();
    }

    /** The AI's category for this merchant, or Other when the AI is unavailable or unsure. */
    private String askAiOrOther(String username, String merchant, long amountSen) {
        try {
            String suggestion = advisor().suggestCategory(username, merchant, amountSen);
            return suggestion == null ? Category.OTHER : suggestion;
        } catch (Exception e) {
            return Category.OTHER;
        }
    }

    /** Splits pasted text into notifications at blank lines; lines inside one are kept. */
    static String[] splitBlocks(String text) {
        String[] lines = (text == null ? "" : text).split("\\r?\\n", -1);
        String[] blocks = new String[lines.length + 1];
        int count = 0;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i <= lines.length; i++) {
            boolean blank = i == lines.length || lines[i].trim().isEmpty();
            if (blank) {
                if (current.length() > 0) {
                    blocks[count] = current.toString();
                    count++;
                    current = new StringBuilder();
                }
            } else {
                if (current.length() > 0) {
                    current.append('\n');
                }
                current.append(lines[i].trim());
            }
        }
        String[] result = new String[count];
        for (int i = 0; i < count; i++) {
            result[i] = blocks[i];
        }
        return result;
    }
}
