package belanjawise;

/**
 * The fixed list of categories. Each category has a code (stored in files)
 * and a label (shown to the user).
 */
public final class Category {

    public static final String FOOD = "FOOD";
    public static final String SHOPPING = "SHOPPING";
    public static final String TRANSPORT = "TRANSPORT";
    public static final String BILLS = "BILLS";
    public static final String ENTERTAINMENT = "ENTERTAINMENT";
    public static final String TRANSFER_OUT = "TRANSFER_OUT";
    public static final String OTHER = "OTHER";
    public static final String TRANSFER_IN = "TRANSFER_IN";
    public static final String REFUND = "REFUND";
    public static final String OTHER_INCOME = "OTHER_INCOME";
    public static final String INTERNAL = "INTERNAL";

    /** Categories a member can pick for an expense, in menu order. */
    public static final String[] EXPENSE = {FOOD, SHOPPING, TRANSPORT, BILLS, ENTERTAINMENT, TRANSFER_OUT, OTHER};

    /** Categories a member can pick for income, in menu order. */
    public static final String[] INCOME = {TRANSFER_IN, REFUND, OTHER_INCOME};

    private static final String[] ALL_CODES = {
        FOOD, SHOPPING, TRANSPORT, BILLS, ENTERTAINMENT, TRANSFER_OUT, OTHER,
        TRANSFER_IN, REFUND, OTHER_INCOME, INTERNAL
    };
    private static final String[] ALL_LABELS = {
        "Food", "Shopping & Daily", "Transport", "Bills", "Entertainment", "Transfer to People", "Other",
        "Transfer In", "Refund/Cashback", "Other Income", "Internal Transfer"
    };

    private Category() {
    }

    /** Returns the display label for a code, or the code itself if it is unknown. */
    public static String label(String code) {
        for (int i = 0; i < ALL_CODES.length; i++) {
            if (ALL_CODES[i].equals(code)) {
                return ALL_LABELS[i];
            }
        }
        return code;
    }

    /** True if the code is one of the expense categories. */
    public static boolean isExpenseCategory(String code) {
        return contains(EXPENSE, code);
    }

    /** True if the code is one of the income categories. */
    public static boolean isIncomeCategory(String code) {
        return contains(INCOME, code);
    }

    /** True if the code is any known category, including INTERNAL. */
    public static boolean isKnown(String code) {
        return contains(ALL_CODES, code);
    }

    private static boolean contains(String[] codes, String code) {
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(code)) {
                return true;
            }
        }
        return false;
    }
}
