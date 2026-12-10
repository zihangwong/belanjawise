package belanjawise.web;

import belanjawise.Category;
import belanjawise.Money;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * The Activity page: the month's records as one compact list grouped by day, with live search,
 * category and app filters, a menu on every row (change the category, edit, count as an own
 * transfer or as spending, delete), the month's totals kept apart (spending, money received, own
 * transfers), the records that need a look, and importing. Also the one list row used on Home.
 */
final class ActivityView {

    private ActivityView() {
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    /** The weekday names, Monday first, as the calendar heads say them. */
    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    /**
     * One record as a list row: a bubble in its app's colour with the shop's first letter (two arrows
     * for an own transfer), the shop, the app and category, and the amount: spending plain, money in
     * green with a plus, own transfers grey (they are neither).
     *
     * @param withDate  adds "Today", "Yesterday" or the date to the second line
     * @param menuMonth the month the page shows, to add the row menu; null for no menu
     */
    static String row(String lang, Transaction tx, LocalDate today, boolean withDate, String menuMonth) {
        String type = tx.getType();
        boolean expense = "EXPENSE".equals(type);
        boolean income = "INCOME".equals(type);
        String categoryLabel = tx.getCategory() == null ? "" : I18n.category(lang, tx.getCategory());
        String app = PaymentApp.label(tx.getSource());
        String search = (tx.getDescription() + " " + app + " " + categoryLabel).toLowerCase();
        String name = tx.getDescription() == null || tx.getDescription().isEmpty() ? app : tx.getDescription();
        StringBuilder b = new StringBuilder("<li class=\"tx\" data-app=\"").append(esc(tx.getSource())).append("\" data-cat=\"")
                .append(esc(tx.getCategory() == null ? "" : tx.getCategory())).append("\" data-text=\"").append(esc(search))
                .append("\"><span class=\"av").append(expense || income ? "" : " own").append("\" style=\"--ink:")
                .append(Html.appInk(tx.getSource())).append("\" aria-hidden=\"true\">")
                .append(expense || income ? esc(initial(name)) : Ui.icon("swap")).append("</span><div class=\"li-t\"><b>")
                .append(esc(name)).append("</b><span>").append(esc(app))
                .append(categoryLabel.isEmpty() ? "" : " · " + esc(categoryLabel))
                .append(withDate ? " · " + esc(when(lang, tx.getDate(), today)) : "").append("</span></div>")
                .append("<span class=\"amt").append(expense ? "" : income ? " in" : " own").append("\">")
                .append(expense ? "−" : income ? "+" : "").append(Money.format(tx.getAmountSen())).append("</span>");
        if (menuMonth != null) {
            b.append(menu(lang, tx, name, menuMonth));
        }
        return b.append("</li>").toString();
    }

    /** "Today", "Yesterday" or "7 Dec" for a yyyy-MM-dd date. */
    static String when(String lang, String date, LocalDate today) {
        try {
            LocalDate d = LocalDate.parse(date);
            return d.equals(today) ? t(lang, "Today") : d.equals(today.minusDays(1)) ? t(lang, "Yesterday")
                    : I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
        } catch (DateTimeParseException e) {
            return date;
        }
    }

    private static String initial(String name) {
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                return String.valueOf(Character.toUpperCase(c));
            }
        }
        return "•";
    }

    /** The row's menu: category, edit, own transfer or spending, delete. Opens as a sheet on phones. */
    private static String menu(String lang, Transaction tx, String name, String month) {
        String type = tx.getType();
        String[] codes = "EXPENSE".equals(type) ? Category.EXPENSE : "INCOME".equals(type) ? Category.INCOME : null;
        int id = tx.getId();
        StringBuilder b = new StringBuilder("<details class=\"ctx\"><summary aria-label=\"")
                .append(esc(t(lang, "Actions for {0}", name))).append("\">").append(Ui.icon("more")).append("</summary>")
                .append("<div class=\"pop\" role=\"menu\"><p class=\"pop-h\"><b>").append(esc(name)).append("</b> · ")
                .append(Money.format(tx.getAmountSen())).append(" · ").append(esc(tx.getDate())).append("</p>");
        if (codes != null) {
            b.append("<form class=\"ctx-f\" method=\"post\" action=\"/transactions/category\">").append(Html.hidden("id", "" + id))
                    .append(Html.hidden("month", month))
                    .append(Html.categorySelect(lang, "category", codes, tx.getCategory()).replace("<select ",
                            "<select aria-label=\"" + esc(t(lang, "Category for {0}", name)) + "\" "))
                    .append("<button class=\"secondary\">").append(esc(t(lang, "Change"))).append("</button></form>");
        }
        b.append("<a class=\"mi\" role=\"menuitem\" href=\"/transactions/edit?id=").append(id).append("\">").append(Ui.icon("pencil"))
                .append(esc(t(lang, "Edit"))).append("</a>");
        if (codes != null) {
            b.append("<form method=\"post\" action=\"/transactions/transfer\">").append(Html.hidden("id", "" + id))
                    .append(Html.hidden("month", month)).append("<button class=\"mi\" role=\"menuitem\" title=\"")
                    .append(esc(t(lang, "For money moved between your own bank and e-wallet accounts: it then counts as "
                            + "neither spending nor income"))).append("\">").append(Ui.icon("swap")).append(esc(t(lang, "Own transfer")))
                    .append("</button></form>");
        } else {
            b.append("<form method=\"post\" action=\"/transactions/expense\">").append(Html.hidden("id", "" + id))
                    .append(Html.hidden("month", month)).append("<button class=\"mi\" role=\"menuitem\">").append(Ui.icon("wallet"))
                    .append(esc(t(lang, "Count as spending"))).append("</button></form>");
        }
        b.append("<form method=\"post\" action=\"/transactions/delete\" onsubmit=\"return confirm(this.dataset.q)\" data-q=\"")
                .append(esc(t(lang, "Delete this transaction? This cannot be undone."))).append("\">").append(Html.hidden("id", "" + id))
                .append(Html.hidden("month", month)).append("<button class=\"mi danger\" role=\"menuitem\">").append(Ui.icon("trash"))
                .append(esc(t(lang, "Delete"))).append("</button></form></div></details>");
        return b.toString();
    }

    /**
     * The page body.
     *
     * @param rows       the month's records, newest first
     * @param categories spending per expense category in the month (Category.EXPENSE order)
     * @param review     the "Needs a look" card, or ""
     * @param importCard the automatic import card (in the app) or the paste link (website)
     */
    static String page(String lang, String month, Transaction[] rows, long[] categories, String review, String importCard,
                       LocalDate today) {
        YearMonth ym = YearMonth.parse(month);
        StringBuilder b = new StringBuilder();
        String nav = Ui.monthNav(lang, "/transactions", month);
        b.append(Ui.pageHead(esc(t(lang, "Every payment, money in and own transfer")), esc(t(lang, "Activity")),
                nav + "<a class=\"button secondary\" href=\"/add#paste\">" + Ui.icon("import") + "<span>"
                        + esc(t(lang, "Paste")) + "</span></a>" + Ui.addButton(lang)));

        // the month's totals, kept apart: spending, money in, and moves between the user's own accounts
        long spent = 0;
        long received = 0;
        long moved = 0;
        int nSpent = 0;
        int nIn = 0;
        int nMoved = 0;
        for (int i = 0; i < rows.length; i++) {
            String type = rows[i].getType();
            if ("EXPENSE".equals(type)) {
                spent += rows[i].getAmountSen();
                nSpent++;
            } else if ("INCOME".equals(type)) {
                received += rows[i].getAmountSen();
                nIn++;
            } else {
                moved += rows[i].getAmountSen();
                nMoved++;
            }
        }
        b.append("<div class=\"bento\"><section class=\"card kpi s6\"><div class=\"kpi-h\"><h2 class=\"k\">")
                .append(esc(t(lang, "Spent"))).append("</h2>").append(Ui.icon("wallet")).append("</div><p class=\"v\">")
                .append(Money.format(spent)).append("</p><p class=\"d\">")
                .append(esc(nSpent == 1 ? t(lang, "1 payment") : t(lang, "{0} payments", nSpent))).append("</p>");
        long catTotal = 0;
        for (int i = 0; i < categories.length; i++) {
            catTotal += categories[i];
        }
        if (catTotal > 0) {
            b.append(Viz.split(lang, categories).replace("class=\"split\"", "class=\"split thin\""));
        }
        b.append("</section><section class=\"card kpi s3 mini\"><div class=\"kpi-h\"><h2 class=\"k\">")
                .append(esc(t(lang, "Received"))).append("</h2></div><p class=\"v pos\">+").append(Money.format(received))
                .append("</p><p class=\"d\">").append(esc(nIn == 1 ? t(lang, "1 payment in") : t(lang, "{0} payments in", nIn)))
                .append("</p></section><section class=\"card kpi s3 mini\"><div class=\"kpi-h\"><h2 class=\"k\">")
                .append(esc(t(lang, "Own transfers"))).append("</h2></div><p class=\"v own\">").append(Money.format(moved))
                .append("</p><p class=\"d\">").append(esc(t(lang, "Not counted as spending"))).append("</p></section>");
        if (!review.isEmpty()) {
            b.append(review.replace("class=\"card review\"", "class=\"card review s12\""));
        }

        // the list, grouped by day, with filters that work as you type (no reload)
        b.append("<section class=\"card list-card s8\" aria-labelledby=\"tx-h\"><h2 class=\"sr\" id=\"tx-h\">")
                .append(esc(t(lang, "Transactions"))).append("</h2>");
        if (rows.length == 0) {
            b.append(Ui.empty("list", t(lang, "No transactions in this month."), t(lang, "Payments you import or add show up "
                    + "here, newest first."), "<a class=\"button\" href=\"/add#paste\">" + esc(t(lang, "Paste notifications"))
                    + "</a>")).append("</section>");
        } else {
            b.append(filters(lang, rows)).append("<div class=\"tx-days\" data-filter-list>");
            String day = null;
            for (int i = 0; i < rows.length; i++) {
                Transaction tx = rows[i];
                if (!tx.getDate().equals(day)) {
                    if (day != null) {
                        b.append("</ul></div>");
                    }
                    day = tx.getDate();
                    long daySpent = 0;
                    for (int k = i; k < rows.length && rows[k].getDate().equals(day); k++) {
                        if ("EXPENSE".equals(rows[k].getType())) {
                            daySpent += rows[k].getAmountSen();
                        }
                    }
                    b.append("<div class=\"day\"><h3 class=\"day-h\"><span>").append(esc(dayLabel(lang, day, today)))
                            .append("</span>").append(daySpent > 0 ? "<span>−" + Money.format(daySpent) + "</span>" : "")
                            .append("</h3><ul class=\"lst menu-on\">");
                }
                b.append(row(lang, tx, today, false, month));
            }
            b.append("</ul></div><p class=\"empty-filter\">").append(esc(t(lang, "No transactions match. Clear the search or "
                    + "choose All apps."))).append("</p></div></section>");
        }

        // beside the list: importing, and where the money went by app
        b.append("<div class=\"s4 aside\"><div class=\"aside-in\">").append(importCard);
        String apps = byApp(lang, rows);
        if (!apps.isEmpty()) {
            b.append("<section class=\"card\"><div class=\"card-h\"><h2>").append(esc(t(lang, "Payment apps"))).append("</h2></div>")
                    .append(apps).append("</section>");
        }
        b.append("</div></div></div>");
        return b.append(Ui.addSheet(lang, today.toString())).toString();
    }

    /** "Today", "Yesterday" or "Mon 7 Dec". */
    private static String dayLabel(String lang, String date, LocalDate today) {
        try {
            LocalDate d = LocalDate.parse(date);
            if (d.equals(today) || d.equals(today.minusDays(1))) {
                return when(lang, date, today);
            }
            return t(lang, DAYS[d.getDayOfWeek().getValue() - 1]) + " · "
                    + I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
        } catch (DateTimeParseException e) {
            return date;
        }
    }

    /** Search, category and one chip per app used in the month. */
    private static String filters(String lang, Transaction[] rows) {
        StringBuilder b = new StringBuilder("<div class=\"filters\" role=\"search\"><label class=\"search\">")
                .append(Ui.icon("search")).append("<input id=\"tx-q\" type=\"search\" placeholder=\"")
                .append(esc(t(lang, "Search shop or description"))).append("\" aria-label=\"")
                .append(esc(t(lang, "Search transactions"))).append("\"></label><select id=\"tx-cat\" aria-label=\"")
                .append(esc(t(lang, "Category"))).append("\"><option value=\"\">").append(esc(t(lang, "All categories")))
                .append("</option>");
        String[][] groups = {Category.EXPENSE, Category.INCOME};
        for (int g = 0; g < groups.length; g++) {
            for (int c = 0; c < groups[g].length; c++) {
                b.append("<option value=\"").append(groups[g][c]).append("\">").append(esc(I18n.category(lang, groups[g][c])))
                        .append("</option>");
            }
        }
        b.append("<option value=\"").append(Category.INTERNAL).append("\">").append(esc(t(lang, "Own transfers")))
                .append("</option></select></div><div class=\"fchips\" role=\"group\" aria-label=\"")
                .append(esc(t(lang, "Paid with"))).append("\"><button type=\"button\" data-app-chip=\"\" aria-pressed=\"true\">")
                .append(esc(t(lang, "All apps"))).append("</button>");
        for (int a = 0; a < PaymentApp.ALL.length; a++) {
            boolean used = false;
            for (int i = 0; i < rows.length && !used; i++) {
                used = PaymentApp.ALL[a].equals(rows[i].getSource());
            }
            if (used) {
                b.append("<button type=\"button\" data-app-chip=\"").append(PaymentApp.ALL[a]).append("\" aria-pressed=\"false\">")
                        .append("<i style=\"background:").append(Html.appInk(PaymentApp.ALL[a])).append("\"></i>")
                        .append(esc(PaymentApp.label(PaymentApp.ALL[a]))).append("</button>");
            }
        }
        return b.append("</div><p class=\"tx-count\" id=\"tx-count\" aria-live=\"polite\" data-all=\"")
                .append(esc(t(lang, "{0} transactions").replace("{0}", "{1}"))).append("\" data-some=\"")
                .append(esc(t(lang, "{0} of {1} shown"))).append("\">").append(esc(t(lang, "{0} transactions", rows.length)))
                .append("</p>").toString();
    }

    /** Spending per app in the month as ranked bars, or "". */
    private static String byApp(String lang, Transaction[] rows) {
        String[] apps = PaymentApp.ALL;
        long[] spent = new long[apps.length];
        long total = 0;
        for (int i = 0; i < rows.length; i++) {
            if (!"EXPENSE".equals(rows[i].getType())) {
                continue;
            }
            for (int a = 0; a < apps.length; a++) {
                if (apps[a].equals(rows[i].getSource())) {
                    spent[a] += rows[i].getAmountSen();
                    total += rows[i].getAmountSen();
                }
            }
        }
        if (total <= 0) {
            return "";
        }
        String[] names = new String[apps.length];
        String[] inks = new String[apps.length];
        String[] figures = new String[apps.length];
        for (int a = 0; a < apps.length; a++) {
            names[a] = PaymentApp.label(apps[a]);
            inks[a] = Html.appInk(apps[a]);
            figures[a] = Money.format(spent[a]) + " · " + Charts.percent(spent[a], total) + "%";
        }
        return Viz.ranked(names, inks, spent, figures).replace("class=\"rk\"", "class=\"rk stack\"");
    }

    /**
     * The import card: in the Android app, whether it may read payment notifications (the app gives
     * the page window.BelanjaWise with hasNotificationAccess() and openNotificationAccess()); on the
     * website, pasting.
     */
    static String importCard(String lang, boolean inApp) {
        if (!inApp) {
            return "<section class=\"card imp\"><div class=\"card-h\"><h2>" + Ui.icon("import") + esc(t(lang, "Import payments"))
                    + "</h2></div><p class=\"muted small\">" + esc(t(lang, "Copy payment notifications from Touch 'n Go, ShopeePay, "
                    + "GrabPay, Boost or your bank and paste them. In the Android app they are saved automatically.")) + "</p>"
                    + "<a class=\"button\" href=\"/add#paste\">" + esc(t(lang, "Paste notifications")) + "</a></section>";
        }
        return "<section class=\"card imp\" id=\"auto\"><div class=\"card-h\"><h2>" + Ui.icon("bell") + esc(t(lang, "Automatic import"))
                + "</h2><span id=\"access-on\" hidden>" + Ui.chip("ok", t(lang, "On")) + "</span><span id=\"access-off\" hidden>"
                + Ui.chip("risk", t(lang, "Off")) + "</span></div><p class=\"muted small\">"
                + esc(t(lang, "The app reads the payment notifications of Touch 'n Go, ShopeePay, GrabPay, Boost, MAE, "
                + "CIMB and other banks, and saves each payment for you. Other notifications are ignored.")) + "</p>"
                + "<p class=\"small\" id=\"access-say\" hidden><b>" + esc(t(lang, "Off: allow BelanjaWise to read notifications."))
                + "</b></p><div class=\"actions\"><button type=\"button\" id=\"access\" class=\"secondary\" hidden>"
                + esc(t(lang, "Notification access settings")) + "</button><a class=\"button secondary\" href=\"/add#paste\">"
                + esc(t(lang, "Paste")) + "</a></div><script>(function(){var a=window.BelanjaWise;if(!a){return;}"
                + "var refresh=function(){var on=a.hasNotificationAccess();"
                + "document.getElementById('access-on').hidden=!on;document.getElementById('access-off').hidden=on;"
                + "document.getElementById('access-say').hidden=on;};"
                + "var button=document.getElementById('access');button.hidden=false;"
                + "button.onclick=function(){a.openNotificationAccess();};"
                + "window.addEventListener('focus',refresh);document.addEventListener('visibilitychange',refresh);"
                + "refresh();})();</script></section>";
    }

    /** Styles for the Activity page, the Add page and the paste preview. */
    static final String CSS = """
            .sr{position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0 0 0 0);white-space:nowrap}
            .kpi .v.pos{color:var(--good)}.kpi .v.own{color:var(--text-2)}
            .lst.menu-on>li{grid-template-columns:40px minmax(0,1fr) auto 36px;gap:10px 12px}
            .av.own{color:var(--muted);background:var(--surface-3)}.av .gi{width:18px;height:18px}
            .list-card{padding-top:16px}
            .filters{display:flex;gap:8px;flex-wrap:wrap}
            .search{position:relative;flex:1 1 260px;margin:0}
            .search .gi{position:absolute;left:14px;top:50%;margin-top:-9px;width:18px;height:18px;color:var(--muted);pointer-events:none}
            .search input{padding-left:42px;border-radius:99px;background:var(--surface-2)}
            .filters select{flex:0 1 220px;border-radius:99px;background-color:var(--surface-2)}
            .fchips{display:flex;gap:6px;overflow-x:auto;padding:10px 0 2px;margin:0 -2px;scrollbar-width:none}
            .fchips::-webkit-scrollbar{display:none}
            .fchips button{flex:none;min-height:34px;padding:0 12px;border-radius:99px;font-size:13px;font-weight:600;background:transparent;
            color:var(--text-2);border:1px solid var(--line-2)}
            .fchips button:hover{background:var(--surface-3)}
            .fchips button i{width:8px;height:8px;border-radius:50%;display:inline-block}
            .fchips button[aria-pressed=true]{background:var(--btn);color:var(--btn-ink);border-color:transparent}
            .tx-count{margin:10px 0 2px;font-size:12.5px;color:var(--muted)}
            .day-h{display:flex;justify-content:space-between;gap:12px;margin:18px 0 2px;padding:0 0 8px;border-bottom:1px solid var(--line);
            font-size:12.5px;font-weight:650;letter-spacing:.02em;color:var(--muted);text-transform:uppercase}
            .day-h span:last-child{font-variant-numeric:tabular-nums;text-transform:none}
            .day .lst>li:first-child{padding-top:11px}
            .empty-filter{display:none;margin:20px 0 6px;color:var(--muted)}
            .none-shown .empty-filter{display:block}
            .aside{align-self:stretch}
            .aside-in{display:grid;gap:16px;position:sticky;top:24px}
            .aside-in>.card{margin:0}
            .imp .card-h h2 .gi{width:18px;height:18px}
            .imp .button{width:100%;margin-top:4px}
            .imp .actions .button,.imp .actions button{width:auto;flex:1}
            .rk.stack .rk-row{grid-template-columns:minmax(0,1fr) auto;gap:4px 12px;padding:4px 0}
            .rk.stack .rk-bar{grid-column:1/-1;grid-row:2;height:8px}
            @media (max-width:1180px){.aside-in{position:static}}
            @media (max-width:719px){.list-card{padding:14px 14px 10px}.filters select{flex:1 1 100%}
            .lst.menu-on>li{grid-template-columns:40px minmax(0,1fr) auto 32px;gap:10px}}

            /* the Add page and the paste preview */
            .paste-tools{display:flex;flex-wrap:wrap;gap:8px;margin-top:12px}
            .preview:empty{display:none}
            .preview{margin-top:16px;border-top:1px solid var(--line);padding-top:12px;transition:opacity .2s}
            .preview[aria-busy=true]{opacity:.5}
            .pv-sum{display:flex;flex-wrap:wrap;gap:6px 14px;margin:0 0 6px;font-size:13px;font-weight:600;color:var(--text-2)}
            .pv{display:grid;grid-template-columns:10px minmax(0,1fr) auto;gap:12px;align-items:center;padding:10px 0;border-top:1px solid var(--line)}
            .pv:first-of-type{border-top:0}
            .pv>i{width:10px;height:10px;border-radius:50%;background:var(--muted)}
            .pv .m{font-weight:600;font-size:14.5px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .pv .s{font-size:12.5px;color:var(--muted)}
            .pv .a{font-weight:650;font-variant-numeric:tabular-nums;white-space:nowrap}.pv .a.in{color:var(--good)}.pv .a.own{color:var(--muted)}
            .pv.bad>i{background:var(--risk-fill)}.pv.bad .m{color:var(--risk)}
            details.manual>summary{display:flex;align-items:center;gap:10px;font-weight:650;font-size:16px;min-height:28px}
            details.manual>summary::after{content:"";width:7px;height:7px;border-right:1.7px solid currentColor;border-bottom:1.7px solid currentColor;
            transform:translateY(-2px) rotate(45deg);margin-left:auto;transition:transform .2s ease-out}
            details.manual[open]>summary::after{transform:translateY(2px) rotate(225deg)}
            details.manual>summary .gi{width:18px;height:18px;color:var(--text-2)}
            details.manual[open]>summary{margin-bottom:8px}
            """;
}
