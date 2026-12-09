package belanjawise;

/** Tests for Task 4 (Person C): ReportGenerator. */
public class ReportTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        monthlyReportChecks();
        spendingByAppChecks();
        budgetWarningChecks();
        systemAndSummaryChecks();
    }

    /** food 3000 + shopping 1000 + one Transfer of 5000 in 2026-12, food budget 5000. */
    private static void monthlyReportChecks() {
        TransactionStore t = new TransactionStore();
        BudgetStore b = new BudgetStore();
        UserStore u = new UserStore();
        t.add(new Expense(1, "ali", "2026-12-03", 3000, "FOOD", "Restoran Ah Seng", "MANUAL"));
        t.add(new Expense(2, "ali", "2026-12-05", 1000, "SHOPPING", "99 Speedmart", "MANUAL"));
        t.add(new Transfer(3, "ali", "2026-12-06", 5000, "INTERNAL", "Reload", "TNG"));
        t.add(new Expense(4, "ali", "2026-11-20", 9999, "FOOD", "November food", "MANUAL"));
        u.add(new MemberUser("ali", "hash-ali"));
        u.add(new MemberUser("bob", "hash-bob"));
        b.setLimit("ali", "FOOD", 5000);

        ReportGenerator r = new ReportGenerator(t, b, u);
        String report = r.monthlyReport("ali", "2026-12");

        Check.isTrue("report total spending", report.contains("Total spending: RM40.00"));
        Check.isTrue("report food bar of 20", containsBarLine(report, "Food", 20));
        Check.isTrue("report budget 60%", report.contains("(60%)"));
        Check.isTrue("report excludes internal transfer", !report.contains("Internal"));
        Check.isTrue("report warning line",
                report.contains("Food                 RM30.00 of RM50.00 (60%)"));

        String summary = r.monthSummaryForAi("ali", "2026-12");
        Check.isTrue("ai summary has Food", summary.contains("Food"));
        Check.isTrue("ai summary has amount", summary.contains("RM30.00"));
    }

    /** TNG RM40 + ShopeePay RM20 expenses, a TNG reload and another month: both apps, TNG gets 20 '#'. */
    private static void spendingByAppChecks() {
        TransactionStore t = new TransactionStore();
        t.add(new Expense(1, "ali", "2026-12-03", 3000, "FOOD", "Restoran Ah Seng", "TNG"));
        t.add(new Expense(2, "ali", "2026-12-04", 1000, "FOOD", "Tealive", "TNG"));
        t.add(new Expense(3, "ali", "2026-12-05", 2000, "SHOPPING", "99 Speedmart", "SHOPEEPAY"));
        t.add(new Transfer(4, "ali", "2026-12-06", 5000, "INTERNAL", "Reload", "MAE"));
        t.add(new Expense(5, "ali", "2026-11-20", 9999, "FOOD", "November food", "GRABPAY"));
        ReportGenerator r = new ReportGenerator(t, new BudgetStore(), new UserStore());

        String byApp = r.spendingByApp("ali", "2026-12");
        Check.isTrue("by app: header", byApp.startsWith("Spending by app:\n"));
        Check.isTrue("by app: TNG RM40 with 20 #", containsBarLine(byApp, "Touch 'n Go", 20) && byApp.contains("RM40.00"));
        Check.isTrue("by app: ShopeePay RM20 with 10 #", containsBarLine(byApp, "ShopeePay", 10) && byApp.contains("RM20.00"));
        Check.isTrue("by app: shares", byApp.contains("67%") && byApp.contains("33%"));
        Check.isTrue("by app: internal reload not counted", !byApp.contains("Maybank"));
        Check.isTrue("by app: other month not counted", !byApp.contains("GrabPay"));
        Check.isTrue("monthly report includes by app", r.monthlyReport("ali", "2026-12").contains("Spending by app:"));
        Check.equal("by app: empty month", "Spending by app:\n", r.spendingByApp("ali", "2026-01"));
    }

    /** Budget at 3000; food spending 2500 warns (83%), 1000 does not. */
    private static void budgetWarningChecks() {
        TransactionStore t = new TransactionStore();
        BudgetStore b = new BudgetStore();
        UserStore u = new UserStore();
        t.add(new Expense(1, "ali", "2026-12-03", 2500, "FOOD", "Restoran Ah Seng", "MANUAL"));
        u.add(new MemberUser("ali", "hash-ali"));

        ReportGenerator r = new ReportGenerator(t, b, u);
        Check.isTrue("warning null with no budget", r.budgetWarning("ali", "FOOD", "2026-12") == null);

        b.setLimit("ali", "FOOD", 3000);
        Check.equal("warning at 83%", "Warning: Food RM25.00 of RM30.00 used (83%)",
                r.budgetWarning("ali", "FOOD", "2026-12"));

        t.delete(1, "ali");
        t.add(new Expense(2, "ali", "2026-12-04", 1000, "FOOD", "Less food", "MANUAL"));
        Check.isTrue("warning null at 33%", r.budgetWarning("ali", "FOOD", "2026-12") == null);

        b.setLimit("ali", "ENTERTAINMENT", 1000);
        Check.isTrue("warning null with no spending in category",
                r.budgetWarning("ali", "ENTERTAINMENT", "2026-12") == null);
        Check.isTrue("warning null for other month",
                r.budgetWarning("ali", "FOOD", "2026-11") == null);
    }

    private static void systemAndSummaryChecks() {
        TransactionStore t = new TransactionStore();
        BudgetStore b = new BudgetStore();
        UserStore u = new UserStore();
        t.add(new Expense(1, "ali", "2026-12-03", 3000, "FOOD", "Restoran Ah Seng", "MANUAL"));
        t.add(new Expense(2, "bob", "2026-12-05", 1000, "SHOPPING", "99 Speedmart", "MANUAL"));
        u.add(new MemberUser("ali", "hash-ali"));
        u.add(new MemberUser("bob", "hash-bob"));

        ReportGenerator r = new ReportGenerator(t, b, u);
        Check.isTrue("system report users", r.systemReport("2026-12").contains("Users: 2"));
        Check.isTrue("system report total", r.systemReport("2026-12").contains("Total spending: RM40.00"));
    }

    /** True if the report has a line containing the label and exactly the given number of '#'. */
    private static boolean containsBarLine(String report, String label, int bars) {
        String[] lines = report.split("\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains(label) && lines[i].indexOf('#') >= 0) {
                String tail = lines[i].substring(lines[i].indexOf('#'));
                return tail.length() == bars || (tail.length() > bars && tail.charAt(bars) == ' ');
            }
        }
        return false;
    }
}
