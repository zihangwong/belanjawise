package belanjawise;

/**
 * Simple money tips worked out without AI, from fixed rules (e.g. 50/30/20, an emergency fund).
 * Shown when the AI is unavailable, so the advice feature still helps. (Person D)
 *
 * For the 50/30/20 guide, Food, Transport and Bills count as needs; every other expense
 * category counts as wants; what is left of the income counts as savings.
 */
public final class AdviceRules {

    /** The last line of every tip list that talks about savings or investing. */
    public static final String DISCLAIMER = "This is general information, not financial advice.";

    private AdviceRules() {
    }

    /**
     * Plain-text tips for one month.
     *
     * @param monthTransactions the user's transactions in that month
     * @param monthlyIncomeSen  the user's monthly income, or 0 if unknown; when known, the tips also
     *                          cover the savings rate and general investment education
     */
    public static String basicAdvice(Transaction[] monthTransactions, long monthlyIncomeSen) {
        // Add up the expenses per category, in the same order as Category.EXPENSE.
        long[] byCategory = new long[Category.EXPENSE.length];
        long spent = 0;
        int count = 0;
        if (monthTransactions != null) {
            for (int i = 0; i < monthTransactions.length; i++) {
                Transaction t = monthTransactions[i];
                if (t == null || !"EXPENSE".equals(t.getType())) {
                    continue;
                }
                spent += t.getAmountSen();
                count++;
                for (int c = 0; c < Category.EXPENSE.length; c++) {
                    if (Category.EXPENSE[c].equals(t.getCategory())) {
                        byCategory[c] += t.getAmountSen();
                    }
                }
            }
        }

        String nl = System.lineSeparator();
        StringBuilder tips = new StringBuilder();
        tips.append("Basic tips (worked out without AI):").append(nl);
        if (count == 0) {
            tips.append("- No spending recorded this month.").append(nl);
        } else {
            int top = 0;
            for (int c = 1; c < byCategory.length; c++) {
                if (byCategory[c] > byCategory[top]) {
                    top = c;
                }
            }
            tips.append("- You spent ").append(Money.format(spent)).append(" in ").append(count)
                    .append(count == 1 ? " expense" : " expenses").append(" this month.").append(nl);
            tips.append("- Your top category is ").append(Category.label(Category.EXPENSE[top])).append(" at ")
                    .append(Money.format(byCategory[top])).append(" (").append(percent(byCategory[top], spent))
                    .append("% of your spending). Setting a monthly budget for it helps you notice")
                    .append(" when it grows.").append(nl);
        }

        if (monthlyIncomeSen <= 0) {
            tips.append("- Set your monthly income (member menu 13) to see your savings rate and savings tips.")
                    .append(nl);
            return tips.toString();
        }

        long saved = monthlyIncomeSen - spent;
        long needs = byCategory[indexOf(Category.FOOD)] + byCategory[indexOf(Category.TRANSPORT)]
                + byCategory[indexOf(Category.BILLS)];
        long wants = spent - needs;
        tips.append("- Monthly income: ").append(Money.format(monthlyIncomeSen)).append(".").append(nl);
        if (saved >= 0) {
            tips.append("- Savings rate: ").append(percent(saved, monthlyIncomeSen)).append("% (")
                    .append(Money.format(saved)).append(" left after spending).").append(nl);
        } else {
            tips.append("- Savings rate: 0%. You spent ").append(Money.format(-saved))
                    .append(" more than your income this month. Look at your top category first.").append(nl);
        }
        tips.append("- 50/30/20 guide (needs / wants / savings): you are at ")
                .append(percent(needs, monthlyIncomeSen)).append("% / ")
                .append(percent(wants, monthlyIncomeSen)).append("% / ")
                .append(saved > 0 ? percent(saved, monthlyIncomeSen) : 0)
                .append("% of your income (needs = Food, Transport, Bills).").append(nl);
        if (saved * 5 < monthlyIncomeSen) {
            tips.append("- Try to keep at least 20% of your income as savings; cut wants before needs.").append(nl);
        } else {
            tips.append("- Good job: you are saving at least 20% of your income.").append(nl);
        }
        tips.append("Savings and investing:").append(nl);
        tips.append("- First, build an emergency fund of 3-6 months of expenses");
        if (spent > 0) {
            tips.append(" (about ").append(Money.format(spent * 3)).append(" to ")
                    .append(Money.format(spent * 6)).append(")");
        }
        tips.append(" in a savings account you can reach quickly.").append(nl);
        tips.append("- After that, learn how long-term options work, such as EPF (KWSP) contributions, ASB")
                .append(" and fixed deposits, and compare their risks, fees and how easily you can withdraw.")
                .append(nl);
        tips.append(DISCLAIMER).append(nl);
        return tips.toString();
    }

    /** part as a whole-number percentage of total, rounded; 0 when total is 0. */
    private static long percent(long part, long total) {
        if (total <= 0) {
            return 0;
        }
        return (part * 100 + total / 2) / total;
    }

    /** The position of a code in Category.EXPENSE. */
    private static int indexOf(String code) {
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            if (Category.EXPENSE[i].equals(code)) {
                return i;
            }
        }
        return 0;
    }
}
