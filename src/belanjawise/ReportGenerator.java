package belanjawise;

/** Builds the monthly report, budget warnings, the admin system report and the AI summary. (Task 4, Person C) */
public class ReportGenerator {

    private final TransactionStore transactions;
    private final BudgetStore budgets;
    private final UserStore users;

    /** Reads from these stores; never changes them. */
    public ReportGenerator(TransactionStore transactions, BudgetStore budgets, UserStore users) {
        this.transactions = transactions;
        this.budgets = budgets;
        this.users = users;
    }

    /** Totals, spending by category with '#' bars, and budget usage for one user and month ("yyyy-MM"). */
    public String monthlyReport(String username, String month) {
        throw new UnsupportedOperationException("TODO Task 4");
    }

    /** "Warning: Food RM25.00 of RM30.00 used (83%)", or null below 80% or with no budget. */
    public String budgetWarning(String username, String category, String month) {
        throw new UnsupportedOperationException("TODO Task 4");
    }

    /** Users, transactions and spending by category across all users for a month. */
    public String systemReport(String month) {
        throw new UnsupportedOperationException("TODO Task 4");
    }

    /** A short plain-text summary (totals, categories, budgets) to send to the AI. */
    public String monthSummaryForAi(String username, String month) {
        throw new UnsupportedOperationException("TODO Task 4");
    }
}
