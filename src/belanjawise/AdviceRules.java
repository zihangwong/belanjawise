package belanjawise;

/**
 * Simple money tips worked out without AI, from fixed rules (e.g. 50/30/20, an emergency fund).
 * Shown when the AI is unavailable, so the advice feature still helps. (Person D)
 */
public final class AdviceRules {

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
        throw new UnsupportedOperationException("TODO Multi-app (Person D)");
    }
}
