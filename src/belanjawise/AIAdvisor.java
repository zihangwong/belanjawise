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
        StringBuilder codes = new StringBuilder();
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            codes.append("- ").append(Category.EXPENSE[i])
                    .append(" (").append(Category.label(Category.EXPENSE[i])).append("): ")
                    .append(categoryHint(Category.EXPENSE[i])).append("\n");
        }
        String prompt = "You sort payments into categories for a Malaysian expense tracker.\n"
                + "Merchant name (it may be in Malay, English or Chinese): " + (merchant == null ? "" : merchant) + "\n"
                + "Amount: " + Money.format(amountSen) + "\n"
                + "Choose exactly one of these category codes:\n" + codes
                + "Common Malay words: kedai = shop, runcit = sundries, makan = eat, minum = drink, "
                + "gunting rambut = haircut, dobi = laundry, klinik = clinic, farmasi = pharmacy, "
                + "bengkel = car workshop, tol = toll, sewa = rent, yuran = fees.\n"
                + "If the merchant is a person's name (for example a DuitNow transfer to TAN AH KOW), reply TRANSFER_OUT.\n"
                + "If unsure, reply OTHER.\n"
                + "Reply with the code only, nothing else.";
        String reply = ai.ask(prompt);
        files.appendAiLog(username, "category", reply);
        return findExpenseCode(reply);
    }

    /**
     * Asks the AI for 3-5 short, practical tips based on the month summary.
     *
     * @throws AIServiceException if the AI is unavailable
     */
    public String monthlyAdvice(String username, String monthSummary) throws AIServiceException {
        return monthlyAdvice(username, monthSummary, 0);
    }

    /** The first code from Category.EXPENSE found in the reply as a whole word (any case), or null. */
    /**
     * What belongs in each expense category, so the AI sorts the same way as the keyword rules
     * (for example groceries and pharmacies are Shopping & Daily, clinics are Other).
     */
    static String categoryHint(String code) {
        switch (code) {
            case Category.FOOD:
                return "restaurants, kedai makan, mamak, kopitiam, cafes, bakeries, fast food, bubble tea, "
                        + "hawker and pasar malam stalls, food delivery";
            case Category.SHOPPING:
                return "supermarkets, kedai runcit (sundry shops), convenience stores, pharmacies, clothing, "
                        + "electronics, household items, online shopping";
            case Category.TRANSPORT:
                return "petrol, parking, tolls, e-hailing rides, taxis, buses, LRT and MRT, car workshops";
            case Category.BILLS:
                return "electricity, water, internet, mobile plans, insurance, rent, loan repayments, school fees";
            case Category.ENTERTAINMENT:
                return "cinemas, streaming and music subscriptions, games, karaoke, sports, hobbies, travel and hotels";
            case Category.TRANSFER_OUT:
                return "money sent to another person";
            default:
                return "everything else, including clinics, hospitals, dentists, barbers, hair salons, "
                        + "laundry, donations and government fees";
        }
    }

    static String findExpenseCode(String reply) {
        if (reply == null) {
            return null;
        }
        String upper = reply.toUpperCase();
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            if (containsWord(upper, Category.EXPENSE[i])) {
                return Category.EXPENSE[i];
            }
        }
        return null;
    }

    /** True when word appears in text with no letter, digit or underscore right before or after it. */
    private static boolean containsWord(String text, String word) {
        int at = text.indexOf(word);
        while (at >= 0) {
            int after = at + word.length();
            boolean startOk = at == 0 || !isWordChar(text.charAt(at - 1));
            boolean endOk = after >= text.length() || !isWordChar(text.charAt(after));
            if (startOk && endOk) {
                return true;
            }
            at = text.indexOf(word, at + 1);
        }
        return false;
    }

    /** Letters, digits and underscore count as part of a word. */
    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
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
        String prompt = "Here is one month of spending from a Malaysian user's expense tracker, which combines "
                + "all their payment apps (amounts in Malaysian ringgit):\n"
                + (monthSummary == null ? "" : monthSummary) + "\n\n";
        if (monthlyIncomeSen > 0) {
            prompt += "Their monthly income is " + Money.format(monthlyIncomeSen) + ".\n\n";
        }
        prompt += "Give 3-5 short, practical tips in plain English, no markdown, to help them spend wisely next month. "
                + "Number the tips 1. 2. 3. and keep each one to a single sentence. "
                + "Only use ringgit amounts that appear above; never make up or calculate new amounts.";
        if (monthlyIncomeSen > 0) {
            prompt += "\n\nThen add a short section titled \"Savings and investing\" with general education only: "
                    + "their savings rate this month, building an emergency fund of 3-6 months of expenses first, "
                    + "and then general options such as EPF, ASB and fixed deposits. "
                    + "Do not recommend any specific product, fund, bank or company. "
                    + "End with exactly this sentence: " + AdviceRules.DISCLAIMER;
        }
        String advice = ai.ask(prompt).trim();
        if (monthlyIncomeSen > 0 && !advice.endsWith(AdviceRules.DISCLAIMER)) {
            advice = advice + "\n\n" + AdviceRules.DISCLAIMER;
        }
        files.appendAiLog(username, "advice", advice);
        return advice;
    }
}
