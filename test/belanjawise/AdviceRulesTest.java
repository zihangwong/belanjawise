package belanjawise;

/** Tests for Person D: AdviceRules, the rule-based tips shown when the AI is unavailable. */
public class AdviceRulesTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        withIncomeShowsSavingsRate();
        withoutIncomeInvitesUserToSetIt();
        emptyOrMissingDataNeverThrows();
    }

    /** A month with RM2,400 of spending: Food 900, Bills 600, Shopping 500, Entertainment 400, plus income and a transfer. */
    private static Transaction[] sampleMonth() {
        return new Transaction[] {
            new Expense(1, "ali", "2026-12-01", 90000, "FOOD", "Mamak", "TNG"),
            new Expense(2, "ali", "2026-12-02", 60000, "BILLS", "TNB", "MAE"),
            new Expense(3, "ali", "2026-12-03", 50000, "SHOPPING", "99 Speedmart", "SHOPEEPAY"),
            new Expense(4, "ali", "2026-12-04", 40000, "ENTERTAINMENT", "GSC", "GRABPAY"),
            new Income(5, "ali", "2026-12-05", 300000, "TRANSFER_IN", "Salary", "MAE"),
            new Transfer(6, "ali", "2026-12-06", 10000, "INTERNAL", "Reload", "TNG"),
        };
    }

    private static void withIncomeShowsSavingsRate() {
        String tips = AdviceRules.basicAdvice(sampleMonth(), 300000);
        Check.isTrue("total spending shown", tips.contains("RM2,400.00"));
        Check.isTrue("top category shown", tips.contains("Food") && tips.contains("RM900.00"));
        Check.isTrue("savings rate 20%", tips.contains("20%"));
        Check.isTrue("50/30/20 comparison", tips.contains("50/30/20"));
        Check.isTrue("emergency fund tip", tips.contains("emergency fund of 3-6 months of expenses"));
        Check.isTrue("emergency fund comes before investing",
                tips.indexOf("emergency fund") >= 0 && tips.indexOf("emergency fund") < tips.indexOf("EPF"));
        Check.isTrue("ends with the disclaimer",
                tips.trim().endsWith("This is general information, not financial advice."));
        Check.isTrue("no invite to set income when it is known", !tips.contains("menu 13"));
        Check.isTrue("transfers and income are not spending", !tips.contains("RM2,500.00"));
        Check.isTrue("ASCII only", isAscii(tips));
    }

    private static void withoutIncomeInvitesUserToSetIt() {
        String tips = AdviceRules.basicAdvice(sampleMonth(), 0);
        Check.isTrue("no income: invites to set income", tips.contains("Set your monthly income"));
        Check.isTrue("no income: points to menu 13", tips.contains("menu 13"));
        Check.isTrue("no income: still shows spending", tips.contains("RM2,400.00"));
        Check.isTrue("no income: no savings rate", !tips.contains("Savings rate"));
    }

    private static void emptyOrMissingDataNeverThrows() {
        String empty = AdviceRules.basicAdvice(new Transaction[0], 0);
        Check.isTrue("empty month gives text", empty != null && empty.contains("No spending"));
        String emptyWithIncome = AdviceRules.basicAdvice(new Transaction[0], 300000);
        Check.isTrue("empty month with income: 100% saved", emptyWithIncome.contains("100%"));
        Check.isTrue("null array gives text", AdviceRules.basicAdvice(null, 300000) != null);
        Transaction[] withGaps = {null, new Expense(1, "ali", "2026-12-01", 1000, "FOOD", "x", "TNG"), null};
        Check.isTrue("null entries are skipped", AdviceRules.basicAdvice(withGaps, 0).contains("RM10.00"));
        String overspent = AdviceRules.basicAdvice(sampleMonth(), 200000);
        Check.isTrue("overspending is pointed out", overspent.contains("more than your income"));
    }

    /** True when every character is plain ASCII. */
    private static boolean isAscii(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) > 126) {
                return false;
            }
        }
        return true;
    }
}
