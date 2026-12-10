package belanjawise.web;

/**
 * HTML for the assistant's cards (BelanjaWise 2.0): a finding with its four parts (what was found,
 * the data behind it, what it means, what to do), the "Needs a look" review list on the Transactions
 * page with its one-tap answers, and the styles they share. Texts arrive already translated.
 */
final class Cards {

    private Cards() {
    }

    /** One finding as an article: title, then "Based on", "Impact" and "What you can do", then the actions. */
    static String finding(String lang, Finding f, String actionsHtml) {
        StringBuilder b = new StringBuilder("<article class=\"finding lv-").append(f.levelName()).append("\">")
                .append("<h3>").append(Html.esc(f.title)).append("</h3><dl>");
        part(b, I18n.t(lang, "Based on"), f.evidence);
        part(b, I18n.t(lang, "Impact"), f.impact);
        part(b, I18n.t(lang, "What you can do"), f.action);
        b.append("</dl>");
        if (actionsHtml != null && !actionsHtml.isEmpty()) {
            b.append("<div class=\"actions\">").append(actionsHtml).append("</div>");
        } else if (f.actionHref != null) {
            b.append("<div class=\"actions\"><a class=\"button secondary\" href=\"").append(Html.esc(f.actionHref)).append("\">")
                    .append(Html.esc(f.actionLabel)).append("</a></div>");
        }
        return b.append("</article>").toString();
    }

    private static void part(StringBuilder b, String label, String text) {
        if (text != null && !text.isEmpty()) {
            b.append("<div><dt>").append(Html.esc(label)).append("</dt><dd>").append(Html.esc(text)).append("</dd></div>");
        }
    }

    /**
     * The "Needs a look" section: records that may be wrong (possible duplicates, transfers that look
     * like spending, card payments saved as income), each with buttons that fix or keep it. Empty
     * when there is nothing to check.
     *
     * @param month the month the Transactions page shows, so the page comes back to it
     * @param back  "" to come back to the Transactions page, or "/home"
     */
    static String review(String lang, Finding[] list, String month, String back) {
        if (list == null || list.length == 0) {
            return "";
        }
        StringBuilder b = new StringBuilder("<section class=\"card review\" id=\"review\" aria-labelledby=\"review-h\">")
                .append("<div class=\"card-h\"><h2 id=\"review-h\">").append(Html.esc(I18n.t(lang, "Needs a look")))
                .append(" <span class=\"count hot\">").append(list.length).append("</span></h2></div><p class=\"review-lead\">")
                .append(Html.esc(I18n.t(lang, "These records may be wrong. Nothing changes until you choose.")))
                .append("</p><div class=\"review-grid\">");
        for (int i = 0; i < list.length; i++) {
            b.append(finding(lang, list[i], reviewActions(lang, list[i], month, back)));
        }
        return b.append("</div></section>").toString();
    }

    /** The two buttons for one review finding: fix it, or keep it as it is. */
    private static String reviewActions(String lang, Finding f, String month, String back) {
        String keep;
        String fix;
        if ("duplicate".equals(f.kind) && f.txIds.length == 2) {
            fix = form("/transactions/delete", f.txIds[1], null, month, back, I18n.t(lang, "Delete #{0}", f.txIds[1]),
                    "danger", I18n.t(lang, "Delete this transaction? This cannot be undone."));
            keep = I18n.t(lang, "Keep both");
        } else if ("transfer-check".equals(f.kind) && f.txIds.length == 1) {
            fix = form("/transactions/expense", f.txIds[0], null, month, back, I18n.t(lang, "Count as spending"), "", null);
            keep = I18n.t(lang, "Keep as transfer");
        } else if ("own-pair".equals(f.kind) && f.txIds.length == 2) {
            fix = "<form method=\"post\" action=\"/transactions/transfer\">" + Html.hidden("id", "" + f.txIds[0])
                    + Html.hidden("id2", "" + f.txIds[1]) + Html.hidden("month", month) + Html.hidden("back", back == null ? "" : back)
                    + "<button>" + Html.esc(I18n.t(lang, "Make both a transfer")) + "</button></form>";
            keep = I18n.t(lang, "Keep both");
        } else if ("income-check".equals(f.kind) && f.txIds.length == 1) {
            fix = form("/transactions/transfer", f.txIds[0], null, month, back, I18n.t(lang, "Make it a transfer"), "", null);
            keep = I18n.t(lang, "Keep as income");
        } else {
            return "";
        }
        return fix + form("/review/keep", -1, f.key, month, back, keep, "secondary", null);
    }

    /**
     * The buttons for a finding outside the review list: the fixes for a record to check, otherwise
     * its link (open the budget, the payment...; left out on the page it leads to) and "Got it", which hides it.
     */
    static String actions(String lang, Finding f, String back) {
        String review = reviewActions(lang, f, "", back);
        if (!review.isEmpty()) {
            return review;
        }
        StringBuilder b = new StringBuilder();
        if (f.actionHref != null && f.actionLabel != null && !f.actionHref.equals(back)) {
            b.append("<a class=\"button secondary\" href=\"").append(Html.esc(f.actionHref)).append("\">")
                    .append(Html.esc(f.actionLabel)).append("</a>");
        }
        return b.append(form("/review/keep", -1, f.key, "", back, I18n.t(lang, "Got it"), "link", null)).toString();
    }

    /** Findings from position from to position to (not included) as cards with their actions. */
    static String list(String lang, Finding[] list, int from, int to, String back) {
        StringBuilder b = new StringBuilder();
        for (int i = from; i < to && i < list.length; i++) {
            b.append(finding(lang, list[i], actions(lang, list[i], back)));
        }
        return b.toString();
    }

    /** A small POST form with one button. */
    private static String form(String action, int id, String key, String month, String back, String label, String style,
                               String confirm) {
        StringBuilder b = new StringBuilder("<form method=\"post\" action=\"").append(action).append('"');
        if (confirm != null) {
            b.append(" onsubmit=\"return confirm(this.dataset.q)\" data-q=\"").append(Html.esc(confirm)).append('"');
        }
        b.append('>');
        if (id >= 0) {
            b.append(Html.hidden("id", "" + id));
        }
        if (key != null) {
            b.append(Html.hidden("key", key));
        }
        b.append(Html.hidden("month", month)).append(Html.hidden("back", back == null ? "" : back))
                .append("<button").append(style.isEmpty() ? "" : " class=\"" + style + "\"").append('>')
                .append(Html.esc(label)).append("</button></form>");
        return b.toString();
    }

    /** Styles for the cards. */
    static final String CSS = """
            .review .card-h h2{gap:10px}
            .review-lead{margin:-6px 0 6px;color:var(--muted);font-size:13.5px}
            .review-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(320px,1fr));gap:12px}
            .review-grid>.finding{margin:0}
            .finding{display:flex;flex-direction:column;border:1px solid var(--line);border-radius:var(--r-md);padding:14px 16px;margin:10px 0;
            background:var(--surface-2)}
            .finding h3{display:flex;gap:10px;align-items:flex-start;margin:0 0 10px;font-size:15px;line-height:1.35}
            .finding h3::before{content:"";width:8px;height:8px;border-radius:50%;margin-top:6px;background:var(--muted);flex:none}
            .finding.lv-alert h3::before{background:var(--risk-fill)}.finding.lv-warn h3::before{background:var(--warn-fill)}
            .finding.lv-good h3::before{background:var(--good)}
            .finding dl{margin:0;display:grid;gap:8px}
            .finding dl div{display:grid;grid-template-columns:8.5em minmax(0,1fr);gap:12px}
            .finding dt{color:var(--muted);font-size:12.5px;font-weight:600;padding-top:1px}
            .finding dd{margin:0;font-size:14px;line-height:1.45;color:var(--text-2)}
            @media (max-width:560px){.finding dl div{grid-template-columns:1fr;gap:0}}
            .finding .actions{margin-top:auto;padding-top:12px;display:flex;flex-wrap:wrap;gap:8px}
            .finding .actions button,.finding .actions .button{min-height:38px;padding:0 14px;font-size:13.5px}
            .finding .actions button.link{min-height:0;padding:4px 2px}
            """;
}
