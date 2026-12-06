package belanjawise;

/** Tests for Money, Category and the Transaction subclasses (Task 1). */
public class ModelTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        moneyParsing();
        moneyFormatting();
        transactionFileLine();
        transactionPolymorphism();
        categories();
        paymentApps();
    }

    private static void paymentApps() {
        Check.equal("app label SHOPEEPAY", "ShopeePay", PaymentApp.label("SHOPEEPAY"));
        Check.isTrue("TNG is a known source", PaymentApp.isKnown("TNG"));
        Check.isTrue("MANUAL is a known source", PaymentApp.isKnown("MANUAL"));
        Check.isTrue("PAYPAL is not a known source", !PaymentApp.isKnown("PAYPAL"));
        ParsedNotification n = new ParsedNotification("GRABPAY", "EXPENSE", 990, "KFC", null);
        Check.equal("parsed notification app", "GRABPAY", n.getApp());
        Check.equal("old constructor means TNG", "TNG",
                new ParsedNotification("EXPENSE", 990, "KFC", null).getApp());
    }

    private static void moneyParsing() throws Exception {
        Check.equal("parseSen 12", 1200L, Money.parseSen("12"));
        Check.equal("parseSen 12.5", 1250L, Money.parseSen("12.5"));
        Check.equal("parseSen RM12.50", 1250L, Money.parseSen("RM12.50"));
        Check.equal("parseSen RM 1,234.50", 123450L, Money.parseSen("RM 1,234.50"));
        Check.throwsType("parseSen rejects 0", InvalidInputException.class, () -> Money.parseSen("0"));
        Check.throwsType("parseSen rejects -5", InvalidInputException.class, () -> Money.parseSen("-5"));
        Check.throwsType("parseSen rejects 3 decimals", InvalidInputException.class, () -> Money.parseSen("12.345"));
        Check.throwsType("parseSen rejects abc", InvalidInputException.class, () -> Money.parseSen("abc"));
        Check.throwsType("parseSen rejects blank", InvalidInputException.class, () -> Money.parseSen(""));
    }

    private static void moneyFormatting() {
        Check.equal("format 123450", "RM1,234.50", Money.format(123450));
        Check.equal("format 5", "RM0.05", Money.format(5));
    }

    private static void transactionFileLine() {
        Expense e = new Expense(7, "ali", "2026-12-03", 1250, "FOOD", "Restoran A|B\nC", "MANUAL");
        Check.equal("toFileLine sanitises | and newline",
                "7|ali|EXPENSE|2026-12-03|1250|FOOD|Restoran A/B C|MANUAL", e.toFileLine());
    }

    private static void transactionPolymorphism() {
        Transaction e = new Expense(7, "ali", "2026-12-03", 1250, "FOOD", "Restoran A", "MANUAL");
        Transaction i = new Income(7, "ali", "2026-12-03", 1250, "FOOD", "Restoran A", "MANUAL");
        Transaction t = new Transfer(7, "ali", "2026-12-03", 1250, "FOOD", "Restoran A", "MANUAL");
        Check.equal("expense signedAmount", -1250L, e.signedAmount());
        Check.equal("income signedAmount", 1250L, i.signedAmount());
        Check.equal("transfer signedAmount", 0L, t.signedAmount());
        Check.equal("expense type", "EXPENSE", e.getType());
        Check.equal("income type", "INCOME", i.getType());
        Check.equal("transfer type", "TRANSFER", t.getType());
        Check.equal("expense describe", "#7  2026-12-03  -RM12.50  Food  Restoran A", e.describe());
        Check.equal("income describe", "#7  2026-12-03  +RM12.50  Food  Restoran A", i.describe());
        Check.equal("transfer describe", "#7  2026-12-03  ~RM12.50  Food  Restoran A", t.describe());
    }

    private static void categories() {
        Check.equal("label SHOPPING", "Shopping & Daily", Category.label("SHOPPING"));
        Check.isTrue("FOOD is expense", Category.isExpenseCategory("FOOD"));
        Check.isTrue("TRANSFER_IN is not expense", !Category.isExpenseCategory("TRANSFER_IN"));
        Check.isTrue("REFUND is income", Category.isIncomeCategory("REFUND"));
    }
}
