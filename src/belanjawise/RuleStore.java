package belanjawise;

/**
 * Keyword rules (shared, admin-editable) and merchant rules (per user, learned),
 * each in a plain array with a counter. (Task 2, Person A)
 */
public class RuleStore {

    /** Adds a keyword rule, stored upper-case. Returns false if the keyword exists. */
    public boolean addKeyword(String keyword, String category) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Deletes a keyword rule (case-insensitive). Returns false if not found. */
    public boolean deleteKeyword(String keyword) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Number of keyword rules. */
    public int keywordCount() {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The keyword rule at position index (0 to keywordCount()-1). */
    public KeywordRule keywordAt(int index) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Remembers the category a user chose for a merchant, replacing an existing rule. */
    public void learn(String username, String merchantNorm, String category) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The category this user chose for this merchant before, or null. */
    public String learnedCategory(String username, String merchantNorm) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Deletes every merchant rule of a user and returns how many were removed. */
    public int deleteAllForUser(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Number of merchant rules. */
    public int merchantRuleCount() {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The merchant rule at position index (0 to merchantRuleCount()-1). */
    public MerchantRule merchantRuleAt(int index) {
        throw new UnsupportedOperationException("TODO Task 2");
    }
}
