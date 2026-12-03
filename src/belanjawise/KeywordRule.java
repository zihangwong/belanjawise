package belanjawise;

/** An admin-editable rule: merchant names containing this keyword belong to this category. */
public class KeywordRule {

    private final String keyword;
    private final String category;

    /** @param keyword upper-case word or phrase, e.g. "MAMAK" or "99 SPEEDMART" */
    public KeywordRule(String keyword, String category) {
        this.keyword = keyword;
        this.category = category;
    }

    /** Upper-case keyword. */
    public String getKeyword() {
        return keyword;
    }

    /** Category code. */
    public String getCategory() {
        return category;
    }
}
