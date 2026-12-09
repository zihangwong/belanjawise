package belanjawise;

/**
 * Picks a category for a merchant name: first the user's learned rule,
 * then the Malaysian keyword table. (Task 4, Person C)
 */
public class MerchantClassifier {

    private final RuleStore rules;

    /** @param rules keyword and merchant rules */
    public MerchantClassifier(RuleStore rules) {
        this.rules = rules;
    }

    /**
     * Upper-cases, removes text in parentheses, '.' and ',', collapses spaces and
     * drops a trailing SDN BHD / BHD / PLT. "Restoran Ah Seng Sdn. Bhd." becomes "RESTORAN AH SENG".
     */
    public static String normalize(String merchant) {
        String text = merchant == null ? "" : merchant.toUpperCase();
        StringBuilder withoutParens = new StringBuilder();
        int depth = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                if (depth > 0) {
                    depth--;
                }
            } else if (depth == 0) {
                withoutParens.append(c);
            }
        }
        StringBuilder cleaned = new StringBuilder();
        boolean lastWasSpace = true;
        for (int i = 0; i < withoutParens.length(); i++) {
            char c = withoutParens.charAt(i);
            if (c == '.' || c == ',') {
                continue;
            }
            if (c == ' ' || c == '\t') {
                if (!lastWasSpace) {
                    cleaned.append(' ');
                }
                lastWasSpace = true;
            } else {
                cleaned.append(c);
                lastWasSpace = false;
            }
        }
        String result = cleaned.toString().trim();
        boolean changed = true;
        while (changed) {
            changed = false;
            if (result.endsWith(" SDN BHD")) {
                result = result.substring(0, result.length() - " SDN BHD".length()).trim();
                changed = true;
            } else if (result.endsWith(" BHD")) {
                result = result.substring(0, result.length() - " BHD".length()).trim();
                changed = true;
            } else if (result.endsWith(" PLT")) {
                result = result.substring(0, result.length() - " PLT".length()).trim();
                changed = true;
            }
        }
        return result;
    }

    /** The category for this merchant (learned rule, then keyword as a whole word), or null if unknown. */
    public String classify(String username, String merchant) {
        String norm = normalize(merchant);
        String learned = rules.learnedCategory(username, norm);
        if (learned != null) {
            return learned;
        }
        for (int i = 0; i < rules.keywordCount(); i++) {
            KeywordRule rule = rules.keywordAt(i);
            if (containsWholeWord(norm, rule.getKeyword())) {
                return rule.getCategory();
            }
        }
        return null;
    }

    /** Remembers the user's choice for this merchant (normalised first). */
    public void learn(String username, String merchant, String category) {
        rules.learn(username, normalize(merchant), category);
    }

    /** Adds the default Malaysian keyword table to the rules. */
    public static void seedDefaultKeywords(RuleStore rules) {
        String[] food = {
            "RESTORAN", "RESTAURANT", "KEDAI MAKAN", "MAMAK", "KOPITIAM", "NASI", "CAFE", "KAFE",
            "BAKERY", "MCDONALDS", "KFC", "STARBUCKS", "TEALIVE", "ZUS", "MARRYBROWN", "PIZZA",
            "SUSHI", "OLDTOWN", "GRAB FOOD", "GRABFOOD", "SHOPEE FOOD", "SHOPEEFOOD", "FOODPANDA"
        };
        String[] shopping = {
            "99 SPEEDMART", "MYDIN", "LOTUS", "AEON", "MR DIY", "WATSONS", "GUARDIAN",
            "7-ELEVEN", "FAMILYMART", "KK MART", "GIANT", "JAYA GROCER", "SHOPEE", "LAZADA"
        };
        String[] transport = {"PETRONAS", "SHELL", "PETRON", "CALTEX", "BHPETROL", "PARKING", "PLUS", "GRAB"};
        String[] bills = {
            "TNB", "TENAGA", "UNIFI", "CELCOM", "MAXIS", "DIGI", "U MOBILE",
            "AIR SELANGOR", "INDAH WATER"
        };
        String[] entertainment = {"GSC", "TGV", "MBO", "NETFLIX", "SPOTIFY"};
        addAll(rules, food, Category.FOOD);
        addAll(rules, shopping, Category.SHOPPING);
        addAll(rules, transport, Category.TRANSPORT);
        addAll(rules, bills, Category.BILLS);
        addAll(rules, entertainment, Category.ENTERTAINMENT);
    }

    private static void addAll(RuleStore rules, String[] keywords, String category) {
        for (int i = 0; i < keywords.length; i++) {
            rules.addKeyword(keywords[i], category);
        }
    }

    /**
     * True when keyword appears in text as a whole word: the characters just
     * before and after it are not letters or digits. Both are upper-case.
     */
    private static boolean containsWholeWord(String text, String keyword) {
        if (keyword.isEmpty()) {
            return false;
        }
        int from = 0;
        while (true) {
            int at = text.indexOf(keyword, from);
            if (at < 0) {
                return false;
            }
            boolean startOk = at == 0 || !isLetterOrDigit(text.charAt(at - 1));
            int after = at + keyword.length();
            boolean endOk = after == text.length() || !isLetterOrDigit(text.charAt(after));
            if (startOk && endOk) {
                return true;
            }
            from = at + 1;
        }
    }

    private static boolean isLetterOrDigit(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
    }
}
