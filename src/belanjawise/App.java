package belanjawise;

import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Holds every store and service, runs the main menu (Login / Register / Exit)
 * and the shared add-expense flow. (Task 3, Person B)
 */
public class App {

    private final Scanner in;
    private final String dataDir;
    private final String configPath;

    private UserStore users;
    private TransactionStore transactions;
    private BudgetStore budgets;
    private RuleStore rules;
    private ProfileStore profiles;
    private FileManager files;
    private MerchantClassifier classifier;
    private TngNotificationParser parser;
    private NotificationReader notifications;
    private ReportGenerator reports;
    private AIAdvisor advisor;
    private InputHelper input;

    /**
     * @param in         keyboard input
     * @param dataDir    folder for data files, normally "data"
     * @param configPath AI settings file, normally "config.txt"
     */
    public App(Scanner in, String dataDir, String configPath) {
        this.in = in;
        this.dataDir = dataDir;
        this.configPath = configPath;
    }

    /**
     * Loads the data, creates admin/admin123 and the default keywords on first run,
     * shows the main menu until Exit, then saves.
     */
    public void run() {
        try {
            int skipped = files().loadAll(users(), transactions(), budgets(), rules(), profiles());
            if (skipped > 0) {
                System.out.println("Skipped " + skipped + " bad data line(s).");
            }
            if (users().size() == 0) {
                users().add(new AdminUser("admin", PasswordUtil.hashSecure("admin123")));
                System.out.println("First run: created the admin account admin / admin123. Please change its password.");
            }
            if (rules().keywordCount() == 0) {
                MerchantClassifier.seedDefaultKeywords(rules());
            }
            mainMenu();
        } catch (NoSuchElementException e) {
            // input ended: fall through to the save below and finish quietly
        }
        save();
    }

    /** The main menu: 1 Login, 2 Register, 0 Exit. */
    private void mainMenu() {
        while (true) {
            System.out.println();
            System.out.println("=== BelanjaWise ===");
            int choice = input().readMenuChoice("1) Login  2) Register  0) Exit > ", 0, 2);
            if (choice == 0) {
                return;
            }
            if (choice == 1) {
                login();
            } else {
                register();
            }
        }
    }

    /** Asks for a username and password, then hands over to the user's own menu. */
    private void login() {
        String username = input().readNonEmpty("Username: ");
        String password = input().readNonEmpty("Password: ");
        User user = users().find(username);
        if (user == null || !user.checkPassword(password)) {
            System.out.println("Wrong username or password.");
            return;
        }
        System.out.println("Welcome, " + user.getUsername() + " (" + user.getRole() + ").");
        user.runMenu(this); // polymorphism: AdminUser and MemberUser each show their own menu
    }

    /** Creates a new MEMBER account, optionally with a monthly income, and returns to the main menu. */
    private void register() {
        String username = input().readUsername("Choose a username: ");
        if (users().find(username) != null) {
            System.out.println("That username is already taken.");
            return;
        }
        String password = input().readNonEmpty("Choose a password: ");
        long incomeSen = input().readIncomeSen("Monthly income in RM (optional, press Enter to skip): ");
        users().add(new MemberUser(username, PasswordUtil.hashSecure(password)));
        if (incomeSen > 0) {
            profiles().setIncome(username, incomeSen);
        }
        save();
        System.out.println("Account created. You can log in now.");
    }

    /** Saves every store to its file. */
    public void save() {
        files().saveAll(users(), transactions(), budgets(), rules(), profiles());
    }

    /** All users. */
    public UserStore users() {
        if (users == null) {
            users = new UserStore();
        }
        return users;
    }

    /** All transactions. */
    public TransactionStore transactions() {
        if (transactions == null) {
            transactions = new TransactionStore();
        }
        return transactions;
    }

    /** All budgets. */
    public BudgetStore budgets() {
        if (budgets == null) {
            budgets = new BudgetStore();
        }
        return budgets;
    }

    /** Keyword and merchant rules. */
    public RuleStore rules() {
        if (rules == null) {
            rules = new RuleStore();
        }
        return rules;
    }

    /** Every user's optional profile (monthly income). */
    public ProfileStore profiles() {
        if (profiles == null) {
            profiles = new ProfileStore();
        }
        return profiles;
    }

    /** File loading and saving. */
    public FileManager files() {
        if (files == null) {
            files = new FileManager(dataDir);
        }
        return files;
    }

    /** Merchant classification. */
    public MerchantClassifier classifier() {
        if (classifier == null) {
            classifier = new MerchantClassifier(rules());
        }
        return classifier;
    }

    /** TNG notification parser. */
    public TngNotificationParser parser() {
        if (parser == null) {
            parser = new TngNotificationParser();
        }
        return parser;
    }

    /** Reads notifications from any supported payment app. */
    public NotificationReader notifications() {
        if (notifications == null) {
            notifications = new NotificationReader();
        }
        return notifications;
    }

    /** Report builder. */
    public ReportGenerator reports() {
        if (reports == null) {
            reports = new ReportGenerator(transactions(), budgets(), users());
        }
        return reports;
    }

    /** AI category suggestions and advice. */
    public AIAdvisor advisor() {
        if (advisor == null) {
            advisor = new AIAdvisor(new AIHelper(configPath), files());
        }
        return advisor;
    }

    /** Keyboard input helper. */
    public InputHelper input() {
        if (input == null) {
            input = new InputHelper(in);
        }
        return input;
    }

    /**
     * Records an expense: classify it (learned rule, keyword, AI suggestion, or ask the user),
     * learn the chosen category, store it, save, and show a budget warning if needed.
     *
     * @param source "MANUAL" or "TNG"
     * @return the stored expense
     */
    public Transaction addExpense(MemberUser user, String description, long amountSen, String date, String source) {
        String category = classifier().classify(user.getUsername(), description);
        if (category == null) {
            category = askForCategory(user, description, amountSen);
        }

        Expense expense = new Expense(transactions().nextId(), user.getUsername(), date,
                amountSen, category, description, source);
        transactions().add(expense);
        classifier().learn(user.getUsername(), description, category);
        save();

        String warning = reports().budgetWarning(user.getUsername(), category, monthOf(date));
        if (warning != null) {
            System.out.println(warning);
        }
        System.out.println("Expense saved: " + expense.describe());
        return expense;
    }

    /**
     * The fallback chain when no rule knows the merchant: try the AI ("AI suggests: <label>",
     * confirm with y/n), and on any AI failure (checked or unexpected) ask the user to pick
     * from the list, so nothing in the AI path can crash the app.
     */
    private String askForCategory(MemberUser user, String description, long amountSen) {
        try {
            String suggestion = advisor().suggestCategory(user.getUsername(), description, amountSen);
            if (suggestion != null && input().readYesNo("AI suggests: " + Category.label(suggestion)
                    + ". Use it? (y/n) ")) {
                return suggestion;
            }
        } catch (AIServiceException e) {
            System.out.println("AI is unavailable right now (" + e.getMessage()
                    + "). Please choose a category yourself.");
        } catch (RuntimeException e) {
            System.out.println("AI is unavailable right now (" + e
                    + "). Please choose a category yourself.");
        }
        return input().readCategory("Pick a category: ", Category.EXPENSE);
    }

    /** The "yyyy-MM" part of a "yyyy-MM-dd" date. */
    private String monthOf(String date) {
        return date.length() >= 7 ? date.substring(0, 7) : date;
    }
}
