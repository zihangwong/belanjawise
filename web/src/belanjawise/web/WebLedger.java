package belanjawise.web;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import belanjawise.AIAdvisor;
import belanjawise.AIHelper;
import belanjawise.AdminUser;
import belanjawise.BudgetStore;
import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.FileManager;
import belanjawise.Income;
import belanjawise.InvalidInputException;
import belanjawise.MemberUser;
import belanjawise.MerchantClassifier;
import belanjawise.Money;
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
        skippedLines = files.loadAll(users, transactions, budgets, rules, profiles);
        if (users.size() == 0) {
            users.add(new AdminUser("admin", PasswordUtil.hash(adminPassword())));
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
        users.add(new MemberUser(name, PasswordUtil.hash(password)));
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
        return classifier.classify(username, merchant);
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
        save();
        return transfer;
    }

    /**
     * Adds four months of demo transactions to an account that has none yet.
     *
     * @return how many were added (0 when the account already has transactions)
     */
    public synchronized int addDemoData(String username, java.time.LocalDate today) {
        if (transactions.forUser(username).length > 0) {
            return 0;
        }
        Transaction[] demo = DemoData.generate(username, today, transactions.nextId());
        for (int i = 0; i < demo.length; i++) {
            transactions.add(demo[i]);
            if ("EXPENSE".equals(demo[i].getType())) {
                classifier.learn(username, demo[i].getDescription(), demo[i].getCategory());
            }
        }
        if (profiles.getIncome(username) == 0) {
            profiles.setIncome(username, 350000);
        }
        save();
        return demo.length;
    }

    /** Deletes one of the user's transactions and saves. */
    public synchronized boolean delete(String username, int id) {
        boolean deleted = transactions.delete(id, username);
        save();
        return deleted;
    }

    /** Sets the monthly income (0 clears it) and saves. */
    public synchronized void setIncome(String username, long incomeSen) {
        profiles.setIncome(username, incomeSen);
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
        // Money moved between the user's own accounts is never spending or income.
        if (!"TRANSFER".equals(n.getType()) && isOwnTransfer(text)) {
            return new ParsedNotification(n.getApp(), "TRANSFER", n.getAmountSen(), n.getMerchant(),
                    Category.INTERNAL);
        }
        return n;
    }

    /** Words that mean money went to another of the user's own accounts or wallets. */
    private static final String[] OWN_TRANSFER_WORDS = {
        "own account", "own acc", "to own", "to my account", "transfer to touch 'n go", "transferred to touch 'n go",
        "to touch 'n go ewallet", "to tng ewallet", "to shopeepay wallet", "to grabpay wallet", "to boost wallet",
        "top up", "top-up", "topup", "reload",
    };

    /** True when the notification moves money between the user's own accounts (bank to e-wallet, reload...). */
    static boolean isOwnTransfer(String text) {
        String lower = text == null ? "" : text.toLowerCase();
        for (int i = 0; i < OWN_TRANSFER_WORDS.length; i++) {
            if (lower.contains(OWN_TRANSFER_WORDS[i])) {
                return true;
            }
        }
        return false;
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
                ParsedNotification n = parseNotification(blocks[i]);
                String app = useHint ? appHint : n.getApp();
                String merchant = n.getMerchant() == null || n.getMerchant().isEmpty()
                        ? PaymentApp.label(app) : n.getMerchant();
                if ("EXPENSE".equals(n.getType())) {
                    String category = classify(username, merchant);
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
            } catch (InvalidInputException | RuntimeException e) {
                r.error = e.getMessage();
            }
            results[i] = r;
        }
        return results;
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
