package belanjawise;

/**
 * Saves every store to .txt files in the data folder and loads them back.
 * File formats are listed in README.md. (Task 2, Person A)
 */
public class FileManager {

    private final String dataDir;

    /** @param dataDir folder for all data files, normally "data" */
    public FileManager(String dataDir) {
        this.dataDir = dataDir;
    }

    /**
     * Loads all data files into the stores. A missing file means no data.
     * Lines that cannot be read are skipped.
     *
     * @return how many lines were skipped
     */
    public int loadAll(UserStore users, TransactionStore transactions, BudgetStore budgets, RuleStore rules) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Writes every store to its file, replacing the old contents. */
    public void saveAll(UserStore users, TransactionStore transactions, BudgetStore budgets, RuleStore rules) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /**
     * Reads one transactions.txt line and creates an Expense, Income or Transfer by its TYPE.
     *
     * @throws InvalidInputException if the line is not in the expected format
     */
    public static Transaction parseTransaction(String line) throws InvalidInputException {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Writes a report to dataDir/reports/fileName and returns the file's path. */
    public String saveReport(String fileName, String content) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Appends one AI reply to ai_log.txt: "yyyy-MM-dd HH:mm:ss|username|feature|reply" (newlines as \n). */
    public void appendAiLog(String username, String feature, String reply) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The whole AI log, or "(no AI replies yet)". */
    public String readAiLog() {
        throw new UnsupportedOperationException("TODO Task 2");
    }
}
