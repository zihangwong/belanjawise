package belanjawise;

import java.util.Scanner;

/**
 * Holds every store and service, runs the main menu (Login / Register / Exit)
 * and the shared add-expense flow. (Task 3, Person B)
 */
public class App {

    private final Scanner in;
    private final String dataDir;
    private final String configPath;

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
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Saves every store to its file. */
    public void save() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** All users. */
    public UserStore users() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** All transactions. */
    public TransactionStore transactions() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** All budgets. */
    public BudgetStore budgets() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Keyword and merchant rules. */
    public RuleStore rules() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** File loading and saving. */
    public FileManager files() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Merchant classification. */
    public MerchantClassifier classifier() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** TNG notification parser. */
    public TngNotificationParser parser() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Report builder. */
    public ReportGenerator reports() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** AI category suggestions and advice. */
    public AIAdvisor advisor() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /** Keyboard input helper. */
    public InputHelper input() {
        throw new UnsupportedOperationException("TODO Task 3");
    }

    /**
     * Records an expense: classify it (learned rule, keyword, AI suggestion, or ask the user),
     * learn the chosen category, store it, save, and show a budget warning if needed.
     *
     * @param source "MANUAL" or "TNG"
     * @return the stored expense
     */
    public Transaction addExpense(MemberUser user, String description, long amountSen, String date, String source) {
        throw new UnsupportedOperationException("TODO Task 3");
    }
}
