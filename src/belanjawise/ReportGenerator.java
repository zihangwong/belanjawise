package belanjawise;

/** Builds the monthly report, budget warnings, the admin system report and the AI summary. (Task 4, Person C) */
public class ReportGenerator {

    private static final String[] EXPENSE_CODES = Category.EXPENSE;
    private static final int BAR_WIDTH = 20;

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
        Transaction[] inMonth = transactions.forUserInMonth(username, month);
        long[] amounts = new long[EXPENSE_CODES.length];
        long spending = 0;
        long income = 0;
        for (int i = 0; i < inMonth.length; i++) {
            Transaction t = inMonth[i];
            if (t instanceof Expense) {
                spending += t.getAmountSen();
            } else if (t instanceof Income) {
                income += t.getAmountSen();
            }
            int index = indexOfCode(EXPENSE_CODES, t.getCategory());
            if (index >= 0 && t instanceof Expense) {
                amounts[index] += t.getAmountSen();
            }
        }
        StringBuilder out = new StringBuilder();
        out.append("BelanjaWise monthly report - ").append(username).append(" - ").append(month).append("\n");
        out.append("Total spending: ").append(Money.format(spending)).append("\n");
        out.append("Total income:   ").append(Money.format(income)).append("\n");
        out.append("Spending by category:\n");
        appendCategoryBars(out, amounts, spending);
        out.append(spendingByApp(username, month));
        out.append("Budgets:\n");
        appendBudgetLines(out, username, amounts);
        return out.toString();
    }

    /**
     * "Spending by app:" followed by one line per PaymentApp with spending this month:
     * label, amount, a '#' bar (at most 20) and the share. Shows the user's spending across all apps in one place.
     */
    public String spendingByApp(String username, String month) {
        Transaction[] inMonth = transactions.forUserInMonth(username, month);
        String[] apps = PaymentApp.ALL;
        long[] amounts = new long[apps.length];
        long spending = 0;
        for (int i = 0; i < inMonth.length; i++) {
            Transaction t = inMonth[i];
            if (t instanceof Expense) {
                spending += t.getAmountSen();
                int index = indexOfCode(apps, t.getSource());
                if (index < 0) {
                    index = indexOfCode(apps, PaymentApp.MANUAL);
                }
                amounts[index] += t.getAmountSen();
            }
        }
        String[] labels = new String[apps.length];
        for (int i = 0; i < apps.length; i++) {
            labels[i] = PaymentApp.label(apps[i]);
        }
        StringBuilder out = new StringBuilder("Spending by app:\n");
        appendBars(out, labels, amounts, spending);
        return out.toString();
    }

    /** "Warning: Food RM25.00 of RM30.00 used (83%)", or null below 80% or with no budget. */
    public String budgetWarning(String username, String category, String month) {
        long limit = budgets.getLimit(username, category);
        if (limit <= 0) {
            return null;
        }
        long used = spendingFor(username, category, month);
        if (used * 100 < limit * 80) {
            return null;
        }
        int percent = (int) Math.round(used * 100.0 / limit);
        return "Warning: " + Category.label(category) + " " + Money.format(used)
                + " of " + Money.format(limit) + " used (" + percent + "%)";
    }

    /** Users, transactions and spending by category across all users for a month. */
    public String systemReport(String month) {
        Transaction[] inMonth = transactions.inMonth(month);
        long[] amounts = new long[EXPENSE_CODES.length];
        long spending = 0;
        long income = 0;
        int transferCount = 0;
        for (int i = 0; i < inMonth.length; i++) {
            Transaction t = inMonth[i];
            if (t instanceof Expense) {
                spending += t.getAmountSen();
                int index = indexOfCode(EXPENSE_CODES, t.getCategory());
                if (index >= 0) {
                    amounts[index] += t.getAmountSen();
                }
            } else if (t instanceof Income) {
                income += t.getAmountSen();
            } else {
                transferCount++;
            }
        }
        StringBuilder out = new StringBuilder();
        out.append("BelanjaWise system report - ").append(month).append("\n");
        out.append("Users: ").append(users.size()).append("\n");
        out.append("Transactions: ").append(inMonth.length).append("\n");
        out.append("Total spending: ").append(Money.format(spending)).append("\n");
        out.append("Total income:   ").append(Money.format(income)).append("\n");
        out.append("Spending by category:\n");
        appendCategoryBars(out, amounts, spending);
        return out.toString();
    }

    /** A short plain-text summary (totals, categories, budgets) to send to the AI. */
    public String monthSummaryForAi(String username, String month) {
        Transaction[] inMonth = transactions.forUserInMonth(username, month);
        long[] amounts = new long[EXPENSE_CODES.length];
        long spending = 0;
        long income = 0;
        for (int i = 0; i < inMonth.length; i++) {
            Transaction t = inMonth[i];
            if (t instanceof Expense) {
                spending += t.getAmountSen();
                int index = indexOfCode(EXPENSE_CODES, t.getCategory());
                if (index >= 0) {
                    amounts[index] += t.getAmountSen();
                }
            } else if (t instanceof Income) {
                income += t.getAmountSen();
            }
        }
        StringBuilder out = new StringBuilder();
        out.append("Spending summary for ").append(username).append(" in ").append(month).append(". ");
        out.append("Total spending ").append(Money.format(spending));
        out.append(", total income ").append(Money.format(income)).append(". ");
        out.append("By category:");
        for (int i = 0; i < EXPENSE_CODES.length; i++) {
            if (amounts[i] > 0) {
                out.append(" ").append(Category.label(EXPENSE_CODES[i])).append(" ")
                        .append(Money.format(amounts[i])).append(";");
            }
        }
        out.append(" Budgets:");
        Budget[] userBudgets = budgets.forUser(username);
        for (int i = 0; i < userBudgets.length; i++) {
            Budget b = userBudgets[i];
            out.append(" ").append(Category.label(b.getCategory())).append(" limit ")
                    .append(Money.format(b.getLimitSen())).append(";");
        }
        return out.toString();
    }

    /** One line per category with spending: label, amount, a '#' bar and the share. */
    private void appendCategoryBars(StringBuilder out, long[] amounts, long total) {
        String[] labels = new String[EXPENSE_CODES.length];
        for (int i = 0; i < EXPENSE_CODES.length; i++) {
            labels[i] = Category.label(EXPENSE_CODES[i]);
        }
        appendBars(out, labels, amounts, total);
    }

    /** One line per non-zero amount: label, amount, a '#' bar (the largest gets 20) and the share of total. */
    private void appendBars(StringBuilder out, String[] labels, long[] amounts, long total) {
        long largest = 0;
        for (int i = 0; i < amounts.length; i++) {
            if (amounts[i] > largest) {
                largest = amounts[i];
            }
        }
        for (int i = 0; i < amounts.length; i++) {
            if (amounts[i] <= 0) {
                continue;
            }
            out.append("  ").append(pad(labels[i], 20)).append(Money.format(amounts[i])).append("  ");
            int bars = largest == 0 ? 0 : (int) Math.round((double) BAR_WIDTH * amounts[i] / largest);
            for (int b = 0; b < bars; b++) {
                out.append('#');
            }
            int percent = total == 0 ? 0 : (int) Math.round(amounts[i] * 100.0 / total);
            out.append("  ").append(percent).append("%\n");
        }
    }

    /** One line per budget of this user: label, used amount, limit and percent. */
    private void appendBudgetLines(StringBuilder out, String username, long[] amounts) {
        Budget[] userBudgets = budgets.forUser(username);
        for (int i = 0; i < userBudgets.length; i++) {
            Budget b = userBudgets[i];
            int index = indexOfCode(EXPENSE_CODES, b.getCategory());
            long used = index < 0 ? 0 : amounts[index];
            int percent = b.getLimitSen() == 0
                    ? 0 : (int) Math.round(used * 100.0 / b.getLimitSen());
            out.append("  ").append(pad(Category.label(b.getCategory()), 20))
                    .append(Money.format(used)).append(" of ").append(Money.format(b.getLimitSen()))
                    .append(" (").append(percent).append("%)\n");
        }
    }

    /** This user's expense total in one category and month. */
    private long spendingFor(String username, String category, String month) {
        Transaction[] inMonth = transactions.forUserInMonth(username, month);
        long used = 0;
        for (int i = 0; i < inMonth.length; i++) {
            Transaction t = inMonth[i];
            if (t instanceof Expense && t.getCategory().equals(category)) {
                used += t.getAmountSen();
            }
        }
        return used;
    }

    /** Position of code in codes, or -1. */
    private static int indexOfCode(String[] codes, String code) {
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(code)) {
                return i;
            }
        }
        return -1;
    }

    /** The label padded with spaces to width characters (at least one space after it). */
    private static String pad(String text, int width) {
        String padded = text;
        while (padded.length() < width) {
            padded = padded + " ";
        }
        return padded + " ";
    }
}
