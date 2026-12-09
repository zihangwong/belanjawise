package belanjawise.web;

/**
 * One thing worth the user's attention, worked out by a Detector from the user's own transactions.
 * Every finding answers four questions, in the user's language: what was found (title), what data
 * it rests on (evidence, with the real amounts and dates), what it means (impact), and what the user
 * can do (action, with a link). The numbers are computed in Java; nothing here is made up.
 */
public class Finding {

    /** Needs action now (over budget, over income). */
    public static final int ALERT = 3;
    /** Worth a look soon (a possible duplicate, a budget running out). */
    public static final int WARN = 2;
    /** Good to know (a habit, an upcoming charge). */
    public static final int INFO = 1;
    /** Something going well. */
    public static final int GOOD = 0;

    /** Stable name of this finding, used to dismiss it, e.g. "dup:12-15". */
    public final String key;
    /** What kind of finding this is, e.g. "duplicate", "leak", "spike", "budget". */
    public final String kind;
    /** ALERT, WARN, INFO or GOOD. */
    public final int level;
    /** What was found, one line. */
    public final String title;
    /** The data it rests on. */
    public final String evidence;
    /** What it means for the user's money. */
    public final String impact;
    /** What the user can do. */
    public final String action;
    /** The link's text for the action, or null. */
    public final String actionLabel;
    /** Where the action's link goes, or null. */
    public final String actionHref;
    /** The money at stake each month, in sen, for ordering (0 when there is none). */
    public final long impactSen;
    /** The ids of the transactions behind the finding (may be empty). */
    public final int[] txIds;

    /** A finding; the texts are already in the user's language. */
    public Finding(String key, String kind, int level, String title, String evidence, String impact, String action,
                   String actionLabel, String actionHref, long impactSen, int[] txIds) {
        this.key = key;
        this.kind = kind;
        this.level = level;
        this.title = title;
        this.evidence = evidence;
        this.impact = impact;
        this.action = action;
        this.actionLabel = actionLabel;
        this.actionHref = actionHref;
        this.impactSen = impactSen;
        this.txIds = txIds == null ? new int[0] : txIds;
    }

    /** "alert", "warn", "info" or "good", for the page's styles. */
    public String levelName() {
        return level >= ALERT ? "alert" : level == WARN ? "warn" : level == INFO ? "info" : "good";
    }
}
