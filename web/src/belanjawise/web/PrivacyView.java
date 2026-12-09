package belanjawise.web;

/**
 * The privacy parts of the Settings page: where the user's records are kept and who can see them,
 * what the AI gets, and the buttons to download everything or delete it.
 */
final class PrivacyView {

    private PrivacyView() {
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    /**
     * The "Your data and privacy" card.
     *
     * @param cloud true when the records are also kept in the cloud database
     * @param admin true for an admin, whose login cannot be deleted here
     */
    static String card(String lang, boolean cloud, boolean admin) {
        StringBuilder b = new StringBuilder("<div class=\"card\" id=\"privacy\"><h2>")
                .append(esc(t(lang, "Your data and privacy"))).append("</h2><ul class=\"steps\"><li>")
                .append(esc(cloud ? t(lang, "Your records are kept on the BelanjaWise server, with a copy in its private database.")
                        : t(lang, "Your records are kept on the BelanjaWise server.")))
                .append("</li><li>").append(esc(t(lang, "Your password is stored only as a salted hash, so nobody can read it.")))
                .append("</li><li>").append(esc(t(lang, "Balances come only from what you enter and from your payment "
                        + "notifications. BelanjaWise never logs in to your bank.")))
                .append("</li><li>").append(esc(t(lang, "The admin of this server can see the list of usernames, totals for all "
                        + "users together, and the AI's replies.")))
                .append("</li></ul><div class=\"actions\"><a class=\"button secondary\" href=\"/settings/export.txt\" download>")
                .append(esc(t(lang, "Download all my data (.txt)"))).append("</a></div>")
                .append("<details class=\"pv-delete\"><summary>").append(esc(t(lang, "Delete my data"))).append("</summary>")
                .append("<form method=\"post\" action=\"/settings/delete\"><fieldset><legend>")
                .append(esc(t(lang, "What to delete"))).append("</legend>")
                .append(choice("records", true, t(lang, "All my records: payments, budgets, goals, money accounts and income. "
                        + "Keep my login.")));
        if (!admin) {
            b.append(choice("account", false, t(lang, "My account and all my records.")));
        }
        return b.append("</fieldset><label for=\"pv-pw\">").append(esc(t(lang, "Type your password to confirm")))
                .append("</label><input id=\"pv-pw\" type=\"password\" name=\"password\" autocomplete=\"current-password\" required>")
                .append("<p class=\"muted\">").append(esc(t(lang, "This cannot be undone. Download your data first if you want "
                        + "a copy."))).append("</p><button class=\"danger\">").append(esc(t(lang, "Delete for good")))
                .append("</button></form></details></div>").toString();
    }

    private static String choice(String value, boolean checked, String label) {
        return "<label class=\"pv-choice\"><input type=\"radio\" name=\"what\" value=\"" + value + "\"" + (checked ? " checked" : "")
                + "><span>" + esc(label) + "</span></label>";
    }

    /** What the AI is sent and how its answers are checked, for the AI card. */
    static String aiNote(String lang) {
        return "<p class=\"muted\">" + esc(t(lang, "What the AI gets: to suggest a category, the shop name and amount of one "
                + "payment; for advice, the month's totals by category, your budgets and your income. Never your username, "
                + "password, balances or notifications.")) + "</p><p class=\"muted\">" + esc(t(lang, "BelanjaWise works out "
                + "every number itself. AI tips that mention an amount not in your records are left out.")) + "</p>";
    }

    /** Styles for the delete form. */
    static final String CSS = """
            .pv-delete{margin-top:16px;border-top:1px solid var(--rule);padding-top:4px}
            .pv-delete summary{cursor:pointer;font-weight:700;color:var(--bad);min-height:44px;display:flex;align-items:center;
            gap:8px;list-style:none}
            .pv-delete summary::-webkit-details-marker{display:none}
            .pv-delete summary::after{content:"";width:8px;height:8px;border-right:2px solid currentColor;
            border-bottom:2px solid currentColor;transform:rotate(45deg) translateY(-2px);margin-left:auto;transition:transform .15s ease-out}
            .pv-delete[open] summary::after{transform:rotate(225deg)}
            .pv-delete fieldset{border:0;padding:0;margin:0 0 12px}
            .pv-delete legend{font-weight:700;margin-bottom:6px;padding:0}
            .pv-choice{display:flex;gap:10px;align-items:flex-start;font-weight:400;margin:8px 0;cursor:pointer}
            .pv-choice input{width:auto;min-height:0;margin:3px 0 0;flex:none}
            """;
}
