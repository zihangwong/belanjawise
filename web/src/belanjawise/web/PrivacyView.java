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
        StringBuilder b = new StringBuilder("<section class=\"card s12\" id=\"privacy\" aria-labelledby=\"pv-h\"><div class=\"card-h\">")
                .append("<h2 id=\"pv-h\">").append(Ui.icon("shield")).append(esc(t(lang, "Your data and privacy")))
                .append("</h2></div><ul class=\"pv-points\"><li>")
                .append(esc(cloud ? t(lang, "Your records are kept on the BelanjaWise server, with a copy in its private database.")
                        : t(lang, "Your records are kept on the BelanjaWise server.")))
                .append("</li><li>").append(esc(t(lang, "Your password is stored only as a salted hash, so nobody can read it.")))
                .append("</li><li>").append(esc(t(lang, "Balances come only from what you enter and from your payment "
                        + "notifications. BelanjaWise never logs in to your bank.")))
                .append("</li><li>").append(esc(t(lang, "The admin of this server can see the list of usernames, totals for all "
                        + "users together, and the AI's replies.")))
                .append("</li></ul><div class=\"actions\"><a class=\"button secondary\" href=\"/settings/export.txt\" download>")
                .append(Ui.icon("download")).append(esc(t(lang, "Download all my data (.txt)"))).append("</a></div>")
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
                .append("<p class=\"hint\">").append(esc(t(lang, "This cannot be undone. Download your data first if you want "
                        + "a copy."))).append("</p><button class=\"danger\">").append(Ui.icon("trash")).append(esc(t(lang, "Delete for good")))
                .append("</button></form></details></section>").toString();
    }

    private static String choice(String value, boolean checked, String label) {
        return "<label class=\"pv-choice\"><input type=\"radio\" name=\"what\" value=\"" + value + "\"" + (checked ? " checked" : "")
                + "><span>" + esc(label) + "</span></label>";
    }

    /** What the AI is sent and how its answers are checked, for the AI card. */
    static String aiNote(String lang) {
        return "<p class=\"muted small\">" + esc(t(lang, "What the AI gets: to suggest a category, the shop name and amount of one "
                + "payment; for advice, the month's totals by category, your budgets and your income. Never your username, "
                + "password, balances or notifications.")) + "</p><p class=\"muted small\">" + esc(t(lang, "BelanjaWise works out "
                + "every number itself. AI tips that mention an amount not in your records are left out.")) + "</p>";
    }

    /** Styles for the privacy card and the delete form. */
    static final String CSS = """
            .card-h h2>.gi{width:18px;height:18px;color:var(--text-2)}
            .pv-points{list-style:none;margin:0 0 14px;padding:0;display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:10px}
            .pv-points li{padding:12px 14px;border-radius:var(--r-md);background:var(--surface-2);border:1px solid var(--line);font-size:14px;
            color:var(--text-2)}
            .pv-delete{margin-top:16px;border-top:1px solid var(--line)}
            .pv-delete>summary{font-weight:650;color:var(--risk);min-height:48px;display:flex;align-items:center;gap:8px}
            .pv-delete>summary::after{content:"";width:7px;height:7px;border-right:1.7px solid currentColor;border-bottom:1.7px solid currentColor;
            transform:translateY(-2px) rotate(45deg);margin-left:auto;transition:transform .2s ease-out}
            .pv-delete[open]>summary::after{transform:translateY(2px) rotate(225deg)}
            .pv-delete form{max-width:560px}
            .pv-delete fieldset{border:0;padding:0;margin:0 0 12px}
            .pv-delete legend{font-weight:650;margin-bottom:6px;padding:0}
            .pv-choice{display:flex;gap:10px;align-items:flex-start;font-weight:400;margin:8px 0;cursor:pointer;color:var(--text)}
            .pv-choice input{width:auto;min-height:0;margin:3px 0 0;flex:none}
            """;
}
