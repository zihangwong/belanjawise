package belanjawise;

/**
 * Keyword rules (shared, admin-editable) and merchant rules (per user, learned),
 * each in a plain array with a counter. (Task 2, Person A)
 */
public class RuleStore {

    private KeywordRule[] keywords = new KeywordRule[100];
    private int keywordCount = 0;
    private MerchantRule[] merchantRules = new MerchantRule[100];
    private int merchantRuleCount = 0;

    /** Adds a keyword rule, stored upper-case. Returns false if the keyword exists or is blank. */
    public boolean addKeyword(String keyword, String category) {
        String upper = keyword.trim().toUpperCase();
        if (upper.isEmpty() || keywordIndex(upper) >= 0) {
            return false;
        }
        if (keywordCount == keywords.length) {
            KeywordRule[] bigger = new KeywordRule[keywords.length * 2];
            for (int i = 0; i < keywordCount; i++) {
                bigger[i] = keywords[i];
            }
            keywords = bigger;
        }
        keywords[keywordCount] = new KeywordRule(upper, category);
        keywordCount++;
        return true;
    }

    /** Deletes a keyword rule (case-insensitive). Returns false if not found. */
    public boolean deleteKeyword(String keyword) {
        int index = keywordIndex(keyword.trim().toUpperCase());
        if (index < 0) {
            return false;
        }
        for (int i = index; i < keywordCount - 1; i++) {
            keywords[i] = keywords[i + 1];
        }
        keywordCount--;
        keywords[keywordCount] = null;
        return true;
    }

    /** Number of keyword rules. */
    public int keywordCount() {
        return keywordCount;
    }

    /** The keyword rule at position index (0 to keywordCount()-1). */
    public KeywordRule keywordAt(int index) {
        return keywords[index];
    }

    /** Remembers the category a user chose for a merchant, replacing an existing rule. */
    public void learn(String username, String merchantNorm, String category) {
        int index = merchantIndex(username, merchantNorm);
        if (index >= 0) {
            merchantRules[index].setCategory(category);
            return;
        }
        if (merchantRuleCount == merchantRules.length) {
            MerchantRule[] bigger = new MerchantRule[merchantRules.length * 2];
            for (int i = 0; i < merchantRuleCount; i++) {
                bigger[i] = merchantRules[i];
            }
            merchantRules = bigger;
        }
        merchantRules[merchantRuleCount] = new MerchantRule(username, merchantNorm, category);
        merchantRuleCount++;
    }

    /** The category this user chose for this merchant before, or null. */
    public String learnedCategory(String username, String merchantNorm) {
        int index = merchantIndex(username, merchantNorm);
        return index < 0 ? null : merchantRules[index].getCategory();
    }

    /** Deletes every merchant rule of a user and returns how many were removed. */
    public int deleteAllForUser(String username) {
        int removed = 0;
        int i = 0;
        while (i < merchantRuleCount) {
            if (merchantRules[i].getUsername().equalsIgnoreCase(username)) {
                for (int j = i; j < merchantRuleCount - 1; j++) {
                    merchantRules[j] = merchantRules[j + 1];
                }
                merchantRuleCount--;
                merchantRules[merchantRuleCount] = null;
                removed++;
            } else {
                i++;
            }
        }
        return removed;
    }

    /** Number of merchant rules. */
    public int merchantRuleCount() {
        return merchantRuleCount;
    }

    /** The merchant rule at position index (0 to merchantRuleCount()-1). */
    public MerchantRule merchantRuleAt(int index) {
        return merchantRules[index];
    }

    private int keywordIndex(String upperKeyword) {
        for (int i = 0; i < keywordCount; i++) {
            if (keywords[i].getKeyword().equals(upperKeyword)) {
                return i;
            }
        }
        return -1;
    }

    private int merchantIndex(String username, String merchantNorm) {
        for (int i = 0; i < merchantRuleCount; i++) {
            MerchantRule rule = merchantRules[i];
            if (rule.getUsername().equalsIgnoreCase(username) && rule.getMerchantNorm().equals(merchantNorm)) {
                return i;
            }
        }
        return -1;
    }
}
