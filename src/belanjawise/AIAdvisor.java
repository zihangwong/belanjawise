package belanjawise;

/** Uses the AI to suggest categories and give monthly advice; logs every reply. (Task 5, Person D) */
public class AIAdvisor {

    private final AIHelper ai;
    private final FileManager files;

    /** @param files used to append every reply to ai_log.txt */
    public AIAdvisor(AIHelper ai, FileManager files) {
        this.ai = ai;
        this.files = files;
    }

    /**
     * Asks the AI which expense category fits this merchant.
     *
     * @return a code from Category.EXPENSE, or null if the reply contains none
     * @throws AIServiceException if the AI is unavailable
     */
    public String suggestCategory(String username, String merchant, long amountSen) throws AIServiceException {
        throw new UnsupportedOperationException("TODO Task 5");
    }

    /**
     * Asks the AI for 3-5 short, practical tips based on the month summary.
     *
     * @throws AIServiceException if the AI is unavailable
     */
    public String monthlyAdvice(String username, String monthSummary) throws AIServiceException {
        throw new UnsupportedOperationException("TODO Task 5");
    }

    /**
     * Like monthlyAdvice, but when monthlyIncomeSen is more than 0 the prompt also gives the income
     * and asks for a short savings and investment-education section (general information only,
     * ending with "This is general information, not financial advice.").
     *
     * @param monthlyIncomeSen the user's monthly income, or 0 if they did not enter one
     * @throws AIServiceException if the AI is unavailable
     */
    public String monthlyAdvice(String username, String monthSummary, long monthlyIncomeSen)
            throws AIServiceException {
        throw new UnsupportedOperationException("TODO Multi-app (Person D)");
    }
}
