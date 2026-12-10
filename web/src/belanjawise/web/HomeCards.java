package belanjawise.web;

import belanjawise.Money;

/**
 * The home page's cards (BelanjaWise 2.0): Safe to Spend with every part of the sum shown, the
 * month's spending forecast with its likely range and what it is made of, and the smart alerts. All
 * numbers come from SafeToSpend, Forecast and the detectors, worked out in Java; none are guessed.
 */
final class HomeCards {

    private HomeCards() {
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    /** Safe to spend: the number, a bar of where the income goes, and the sum behind it line by line. */
    static String safe(String lang, SafeToSpend s, boolean inApp) {
        StringBuilder b = new StringBuilder("<section class=\"card sts").append(inApp ? " glass" : "")
                .append(s.known() ? " st-" + s.status() : "").append("\" id=\"safe\" aria-labelledby=\"sts-h\">")
                .append("<div class=\"sts-top\"><h2 id=\"sts-h\">").append(esc(t(lang, "Safe to spend"))).append("</h2>");
        if (!s.known()) {
            return b.append("</div><p class=\"muted\">").append(esc(t(lang, "How much can you spend this month?")))
                    .append("</p>").append(limitForm(lang, "/home#safe", 0)).append("<p class=\"muted small\"><a href=\"/settings\">")
                    .append(esc(t(lang, "Have a salary? Set your income instead"))).append("</a></p></section>").toString();
        }
        String status = s.status();
        b.append("<span class=\"sts-chip\">").append(esc("over".equals(status) ? t(lang, "Over")
                : "tight".equals(status) ? t(lang, "Tight") : t(lang, "On track"))).append("</span></div>");
        b.append("<div class=\"sts-big\">").append(MoneyView.signed(s.safe)).append("</div><p class=\"sts-line\">");
        if (s.safe < 0) {
            b.append(esc(t(lang, "{0} over for this month.", Money.format(-s.safe))));
        } else if (s.daysLeft <= 1) {
            b.append(esc(t(lang, "All of it is for today, the last day of the month.")));
        } else {
            b.append(esc(t(lang, "About {0} a day for the next {1} days.", Money.format(s.perDay), s.daysLeft)));
        }
        b.append("</p>");

        // the bar says where the month's money goes; the key under it names every part
        long left = Math.max(0, s.safe);
        String[][] parts = {
            {"g", t(lang, "Savings"), "" + s.saving},
            {"s", t(lang, "Spent"), "" + s.spent},
            {"b", t(lang, "Bills"), "" + s.billsDue},
            {"l", t(lang, "Left"), "" + left}};
        StringBuilder says = new StringBuilder();
        StringBuilder bar = new StringBuilder();
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            long sen = Long.parseLong(parts[i][2]);
            if (sen <= 0 && !"l".equals(parts[i][0])) {
                continue;
            }
            says.append(says.length() == 0 ? "" : ", ").append(parts[i][1]).append(' ').append(Money.format(sen));
            bar.append(segment(parts[i][0], sen));
            key.append("<li><i class=\"").append(parts[i][0]).append("\"></i>").append(esc(parts[i][1])).append(" <b>")
                    .append(Money.format(sen)).append("</b></li>");
        }
        b.append("<div class=\"sts-bar\" role=\"img\" aria-label=\"").append(esc(says.toString())).append("\">").append(bar)
                .append("</div><ul class=\"sts-key\">").append(key).append("</ul>");

        // how it is worked out, folded away
        b.append("<details class=\"sts-how\"><summary>").append(esc(t(lang, "How it is worked out"))).append("</summary>")
                .append("<dl class=\"sts-sum\">");
        String from = SafeToSpend.FROM_LIMIT.equals(s.incomeBasis) ? t(lang, "Your monthly spending limit")
                : SafeToSpend.FROM_SETTINGS.equals(s.incomeBasis) ? t(lang, "Monthly income (from Settings)")
                : t(lang, "Average received a month (last 3 months)");
        row(b, "", from, "+" + Money.format(s.income), null);
        if (!SafeToSpend.SAVE_NONE.equals(s.savingBasis)) {
            String savingLabel = SafeToSpend.SAVE_TARGET.equals(s.savingBasis) ? t(lang, "Your savings target")
                    : SafeToSpend.SAVE_GOALS.equals(s.savingBasis) ? t(lang, "Savings for your goals")
                    : t(lang, "Savings ({0}% of income)", SafeToSpend.DEFAULT_PERCENT);
            row(b, "g", savingLabel, "\u2212" + Money.format(s.saving), SafeToSpend.SAVE_GOALS.equals(s.savingBasis)
                    ? join(s.goalNames) : null);
        }
        row(b, "s", t(lang, "Spent so far"), "\u2212" + Money.format(s.spent), null);
        if (s.billsDue > 0) {
            row(b, "b", t(lang, "Bills still due"), "\u2212" + Money.format(s.billsDue), join(s.billNames));
        }
        b.append("<div class=\"sts-total\"><dt>").append(esc(t(lang, "Safe to spend"))).append("</dt><dd>")
                .append(MoneyView.signed(s.safe)).append("</dd></div></dl><p class=\"muted small\"><a href=\"/planning#savings\">")
                .append(esc(t(lang, "Change"))).append("</a></p></details>");
        return b.append("</section>").toString();
    }

    /** The form for the monthly spending limit (blank clears it); back is where to return after saving. */
    static String limitForm(String lang, String back, long current) {
        String value = current > 0 ? Money.format(current).substring(2).replace(",", "") : "";
        return "<form class=\"sts-limit\" method=\"post\" action=\"/spending/limit\">" + Html.hidden("back", back)
                + "<label for=\"lim\">" + esc(t(lang, "Monthly spending limit (RM)")) + "</label><div class=\"row\">"
                + "<input id=\"lim\" name=\"limit\" inputmode=\"decimal\" placeholder=\"800\" value=\"" + esc(value) + "\">"
                + "<button>" + esc(t(lang, "Save")) + "</button></div></form>";
    }

    private static String segment(String kind, long sen) {
        return sen <= 0 ? "" : "<i class=\"" + kind + "\" style=\"flex-grow:" + sen + "\"></i>";
    }

    private static void row(StringBuilder b, String kind, String label, String amount, String names) {
        b.append("<div><dt>").append(kind.isEmpty() ? "" : "<i class=\"" + kind + "\"></i>").append(esc(label));
        if (names != null && !names.isEmpty()) {
            b.append("<small>").append(esc(names)).append("</small>");
        }
        b.append("</dt><dd>").append(amount).append("</dd></div>");
    }

    private static String join(String[] names) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if (names[i] != null && !names[i].isEmpty()) {
                b.append(b.length() == 0 ? "" : ", ").append(names[i]);
            }
        }
        return b.toString();
    }

    /** The spending forecast: the likely month total with its range, and what it is made of. */
    static String forecast(String lang, Forecast f, long income, boolean inApp) {
        StringBuilder b = new StringBuilder("<section class=\"card fc").append(inApp ? " glass" : "")
                .append("\" id=\"forecast\" aria-labelledby=\"fc-h\"><h2 id=\"fc-h\">").append(esc(t(lang, "Spending forecast")))
                .append("</h2>");
        if (f.spentSoFar == 0 && f.historyMonths == 0) {
            return b.append("<p class=\"muted\">").append(esc(t(lang, "The forecast starts after your first payments this "
                    + "month."))).append("</p></section>").toString();
        }
        b.append("<p class=\"fc-k\">").append(esc(t(lang, "This month will likely end near"))).append("</p><div class=\"fc-big\">")
                .append(Money.format(f.expected)).append("</div><p class=\"fc-range\">")
                .append(esc(t(lang, "Likely between {0} and {1}", Money.format(f.low), Money.format(f.high)))).append("</p>");

        // one scale for spent, the likely range and the income
        long max = Math.max(f.high, income) * 105 / 100;
        if (max > 0) {
            String says = t(lang, "Spent so far") + " " + Money.format(f.spentSoFar) + "; "
                    + t(lang, "Likely between {0} and {1}", Money.format(f.low), Money.format(f.high))
                    + (income > 0 ? "; " + t(lang, "Income") + " " + Money.format(income) : "");
            b.append("<div class=\"fc-track\" role=\"img\" aria-label=\"").append(esc(says)).append("\"><i class=\"sp\" style=\"width:")
                    .append(pct(f.spentSoFar, max)).append("\"></i><i class=\"rg\" style=\"left:").append(pct(f.low, max))
                    .append(";width:").append(pct(f.high - f.low, max)).append("\"></i><i class=\"ex\" style=\"left:")
                    .append(pct(f.expected, max)).append("\"></i>");
            if (income > 0) {
                b.append("<i class=\"in\" style=\"left:").append(pct(income, max)).append("\"><span>").append(esc(t(lang, "Income")))
                        .append("</span></i>");
            }
            b.append("</div>");
        }

        b.append("<dl class=\"fc-parts\"><div><dt>").append(esc(t(lang, "Spent so far"))).append("</dt><dd>")
                .append(Money.format(f.spentSoFar)).append("</dd></div>");
        if (f.daysLeft > 0) {
            b.append("<div><dt>").append(esc(t(lang, "Everyday spending: {0} a day for {1} days", Money.format(f.dailyRate),
                    f.daysLeft))).append("</dt><dd>+").append(Money.format(f.dailyRate * f.daysLeft)).append("</dd></div>");
        }
        if (f.fixedDue > 0) {
            b.append("<div><dt>").append(esc(t(lang, "Bills still due"))).append("<small>").append(esc(join(f.dueNames)))
                    .append("</small></dt><dd>+").append(Money.format(f.fixedDue)).append("</dd></div>");
        }
        b.append("</dl><details class=\"sts-how\"><summary>").append(esc(t(lang, "How it is worked out")))
                .append("</summary><p class=\"muted small\">");
        if (f.historyMonths > 0) {
            b.append(esc(f.historyMonths == 1
                    ? t(lang, "The daily pace mixes this month ({0} a day) with last month ({1} a day).",
                    Money.format(f.thisMonthRate), Money.format(f.historyRate))
                    : t(lang, "The daily pace mixes this month ({0} a day) with your last {2} months ({1} a day).",
                    Money.format(f.thisMonthRate), Money.format(f.historyRate), f.historyMonths)));
        } else {
            b.append(esc(t(lang, "The daily pace comes from this month only: there is no earlier month yet.")));
        }
        if (f.oneOffNames.length > 0) {
            b.append(' ').append(esc(t(lang, "Big one-off payments are not repeated: {0}.", oneOffs(f))));
        }
        b.append("</p></details>");
        if (income > 0) {
            b.append("<p class=\"fc-income ").append(f.expected > income ? "bad" : "good").append("\">")
                    .append(esc(f.expected > income ? t(lang, "That is {0} more than your income.", Money.format(f.expected - income))
                            : t(lang, "That leaves about {0} of your income.", Money.format(income - f.expected)))).append("</p>");
        }
        return b.append("</section>").toString();
    }

    private static String oneOffs(Forecast f) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < f.oneOffNames.length; i++) {
            b.append(i == 0 ? "" : ", ").append(f.oneOffNames[i]).append(' ').append(Money.format(f.oneOffAmounts[i]));
        }
        return b.toString();
    }

    private static String pct(long part, long whole) {
        long p = whole <= 0 ? 0 : Math.max(0, Math.min(1000, part * 1000 / whole));
        return (p / 10) + "." + (p % 10) + "%";
    }

    /**
     * The smart alerts: the most important findings first, each with the data behind it and what to
     * do, and the rest folded away. Says so when nothing needs attention.
     */
    static String alerts(String lang, Finding[] all, int max, boolean inApp) {
        StringBuilder b = new StringBuilder("<section class=\"alerts\" id=\"alerts\" aria-labelledby=\"al-h\"><div class=\"al-head\">")
                .append("<h2 id=\"al-h\">").append(esc(t(lang, "Smart alerts"))).append("</h2>");
        if (all.length == 0) {
            return b.append("</div><p class=\"card al-none").append(inApp ? " glass" : "").append("\">")
                    .append(esc(t(lang, "All clear. Nothing needs your attention."))).append("</p></section>").toString();
        }
        b.append("<span class=\"count\">").append(all.length).append("</span></div>").append(rows(lang, all, max, "/home"));
        return b.append("</section>").toString();
    }

    /**
     * Findings as one short line each (a colored dot, the title, the amount); tapping a line opens
     * the full card with its evidence and actions. Lines after the first max are folded away.
     */
    static String rows(String lang, Finding[] all, int max, String back) {
        StringBuilder b = new StringBuilder("<div class=\"al-list\">");
        for (int i = 0; i < all.length; i++) {
            Finding f = all[i];
            if (i == max) {
                b.append("<details class=\"al-more\"><summary>").append(esc(all.length - max == 1 ? t(lang, "1 more alert")
                        : t(lang, "{0} more alerts", all.length - max))).append("</summary><div class=\"al-list\">");
            }
            b.append("<details class=\"al-row lv-").append(f.level >= Finding.ALERT ? "alert" : f.level >= Finding.WARN ? "warn"
                    : "info").append("\"><summary><i aria-hidden=\"true\"></i><span>").append(esc(f.title)).append("</span>")
                    .append(f.impactSen > 0 ? "<b>" + Money.format(f.impactSen) + "</b>" : "").append("</summary>")
                    .append(Cards.list(lang, all, i, i + 1, back)).append("</details>");
        }
        return b.append(all.length > max ? "</div></details></div>" : "</div>").toString();
    }

    /** Styles for the home cards (the app's glass look restyles .card itself). */
    static final String CSS = """
            .sts-key{list-style:none;margin:10px 0 0;padding:0;display:flex;flex-wrap:wrap;gap:6px 16px;font-size:14px}
            .sts-key li{display:flex;align-items:center;gap:6px}.sts-key b{font-variant-numeric:tabular-nums}
            .sts-key i{width:10px;height:10px;border-radius:3px;display:block}
            .sts-key i.s{background:var(--ink-2,#555)}.sts-key i.b{background:var(--near)}.sts-key i.g{background:var(--link)}
            .sts-key i.l{background:var(--good)}
            .sts-how{margin-top:12px}.sts-how summary{cursor:pointer;color:var(--muted);font-size:14px}
            .sts-limit .row{display:flex;gap:8px;align-items:center}.sts-limit input{flex:1;margin:0}
            .sts-limit button{margin:0}
            .al-list{display:grid;gap:8px}
            .al-row{border:1px solid var(--rule);border-radius:var(--r);background:var(--sheet)}
            .al-row summary{display:flex;align-items:center;gap:10px;padding:12px 14px;cursor:pointer;list-style:none;font-weight:600}
            .al-row summary::-webkit-details-marker{display:none}
            .al-row summary span{flex:1}.al-row summary b{font-variant-numeric:tabular-nums;color:var(--muted);font-weight:600}
            .al-row summary i{width:10px;height:10px;border-radius:50%;background:var(--link);flex:none}
            .al-row.lv-alert summary i{background:var(--bad)}.al-row.lv-warn summary i{background:var(--near)}
            .al-row .finding{margin:0 10px 10px;border-left-width:1px}
            .glass.al-list{background:none;border:0;box-shadow:none;padding:0}
            .sts,.fc{position:relative}
            .sts-top{display:flex;align-items:center;justify-content:space-between;gap:10px}
            .sts-top h2,.fc h2{margin:0}
            .sts-chip{font-size:12px;font-weight:700;letter-spacing:.04em;padding:3px 9px;border-radius:99px;background:var(--ok-bg);
            color:var(--good)}
            .st-tight .sts-chip{background:var(--near-bg);color:var(--near)}
            .st-over .sts-chip{background:var(--over-bg,var(--near-bg));color:var(--bad)}
            .sts-big,.fc-big{font-size:38px;font-weight:800;margin:8px 0 2px;font-variant-numeric:tabular-nums}
            .st-over .sts-big{color:var(--bad)}
            .sts-line{margin:0 0 12px}
            .sts-bar{display:flex;gap:2px;height:14px;border-radius:7px;overflow:hidden;background:var(--rule)}
            .sts-bar i,.sts-sum dt i{display:block}
            .sts-bar .s,.sts-sum i.s{background:var(--ink-2,#555)}
            .sts-bar .b,.sts-sum i.b{background:var(--near)}
            .sts-bar .g,.sts-sum i.g{background:var(--link)}
            .sts-bar .l{background:var(--good)}
            .sts-sum,.fc-parts{margin:12px 0 4px;display:grid;gap:6px}
            .sts-sum div,.fc-parts div{display:flex;justify-content:space-between;gap:12px;align-items:baseline}
            .sts-sum dt,.fc-parts dt{display:flex;flex-wrap:wrap;align-items:center;gap:0 8px}
            .sts-sum dt i{width:10px;height:10px;border-radius:3px}
            .sts-sum dt small,.fc-parts dt small{flex-basis:100%;color:var(--muted);font-size:12px}
            .sts-sum dd,.fc-parts dd{margin:0;font-variant-numeric:tabular-nums;font-weight:600;white-space:nowrap}
            .sts-total{border-top:1.5px solid var(--ink);padding-top:6px;font-weight:800}
            .sts-total dd{font-weight:800}
            .fc-k{margin:6px 0 0;color:var(--muted)}
            .fc-range{margin:0 0 12px;font-weight:600}
            .fc-track{position:relative;height:16px;border-radius:8px;background:var(--rule);margin:8px 0 22px}
            .fc-track i{position:absolute;top:0;bottom:0;display:block}
            .fc-track .sp{left:0;border-radius:8px 0 0 8px;background:var(--ink-2,#555)}
            .fc-track .rg{background:color-mix(in srgb,var(--link) 30%,transparent);border-radius:4px}
            .fc-track .ex{width:3px;margin-left:-1px;background:var(--link)}
            .fc-track .in{width:2px;top:-4px;bottom:-4px;background:var(--bad)}
            .fc-track .in span{position:absolute;top:22px;left:50%;transform:translateX(-50%);font-size:11px;color:var(--bad);
            white-space:nowrap}
            .fc-income{font-weight:700;margin:6px 0 0}.fc-income.bad{color:var(--bad)}.fc-income.good{color:var(--good)}
            .home-grid{display:grid;gap:16px;grid-template-columns:repeat(auto-fit,minmax(300px,1fr));margin:0 0 20px}
            .home-grid>.card{margin:0}
            .alerts{margin:0 0 20px}
            .al-head{display:flex;align-items:center;gap:8px}.al-head h2{margin:0 0 8px}
            .alerts .count{display:inline-block;min-width:1.6em;padding:0 .45em;border-radius:99px;background:var(--near-bg);
            color:var(--near);font-weight:700;text-align:center;margin-bottom:8px}
            .al-more summary{cursor:pointer;color:var(--link);margin:6px 0 10px}
            .finding .actions .link{color:var(--link);text-decoration:underline}
            """;
}
