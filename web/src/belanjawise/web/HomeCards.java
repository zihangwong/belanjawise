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
            return b.append("</div><p class=\"muted\">").append(esc(t(lang, "Set your monthly income to see how much you can "
                    + "still spend this month. Without it, BelanjaWise uses the average money you received in the last three "
                    + "months, and none is recorded yet."))).append("</p><a class=\"button\" href=\"/settings\">")
                    .append(esc(t(lang, "Set income"))).append("</a></section>").toString();
        }
        String status = s.status();
        b.append("<span class=\"sts-chip\">").append(esc("over".equals(status) ? t(lang, "Over")
                : "tight".equals(status) ? t(lang, "Tight") : t(lang, "On track"))).append("</span></div>");
        b.append("<div class=\"sts-big\">").append(MoneyView.signed(s.safe)).append("</div><p class=\"sts-line\">");
        if (s.safe < 0) {
            b.append(esc(t(lang, "Savings, spending and bills are {0} past your income this month.",
                    Money.format(-s.safe))));
        } else if (s.daysLeft <= 1) {
            b.append(esc(t(lang, "All of it is for today, the last day of the month.")));
        } else {
            b.append(esc(t(lang, "About {0} a day for the next {1} days.", Money.format(s.perDay), s.daysLeft)));
            if (s.usualPerDay > s.perDay) {
                b.append(" <b>").append(esc(t(lang, "You usually spend about {0} a day.", Money.format(s.usualPerDay))))
                        .append("</b>");
            }
        }
        b.append("</p>");

        long left = Math.max(0, s.safe);
        String says = t(lang, "Savings") + " " + Money.format(s.saving) + ", " + t(lang, "Spent so far") + " "
                + Money.format(s.spent) + ", " + t(lang, "Bills still due") + " " + Money.format(s.billsDue) + ", "
                + t(lang, "Left") + " " + Money.format(left);
        b.append("<div class=\"sts-bar\" role=\"img\" aria-label=\"").append(esc(says)).append("\">")
                .append(segment("g", s.saving)).append(segment("s", s.spent)).append(segment("b", s.billsDue))
                .append(segment("l", left)).append("</div>");

        b.append("<dl class=\"sts-sum\">");
        String from = SafeToSpend.FROM_SETTINGS.equals(s.incomeBasis) ? t(lang, "Monthly income (from Settings)")
                : t(lang, "Average received a month (last 3 months)");
        row(b, "", from, "+" + Money.format(s.income), null);
        String savingLabel = SafeToSpend.SAVE_TARGET.equals(s.savingBasis) ? t(lang, "Your savings target")
                : SafeToSpend.SAVE_GOALS.equals(s.savingBasis) ? t(lang, "Savings for your goals")
                : t(lang, "Savings ({0}% of income)", SafeToSpend.DEFAULT_PERCENT);
        row(b, "g", savingLabel, "−" + Money.format(s.saving), SafeToSpend.SAVE_GOALS.equals(s.savingBasis)
                ? join(s.goalNames) : null);
        row(b, "s", t(lang, "Spent so far"), "−" + Money.format(s.spent), null);
        if (s.billsDue > 0) {
            row(b, "b", t(lang, "Bills still due"), "−" + Money.format(s.billsDue), join(s.billNames));
        }
        b.append("<div class=\"sts-total\"><dt>").append(esc(t(lang, "Safe to spend"))).append("</dt><dd>")
                .append(MoneyView.signed(s.safe)).append("</dd></div></dl>");
        b.append("<p class=\"muted small\"><a href=\"/planning#savings\">").append(esc(SafeToSpend.SAVE_DEFAULT.equals(
                s.savingBasis) ? t(lang, "Set your own savings target") : t(lang, "Change your savings target"))).append("</a></p>");
        if (SafeToSpend.FROM_RECEIVED.equals(s.incomeBasis)) {
            b.append("<p class=\"muted small\"><a href=\"/settings\">").append(esc(t(lang, "Set your real income in Settings")))
                    .append("</a> ").append(esc(t(lang, "for a more exact number."))).append("</p>");
        }
        return b.append("</section>").toString();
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
        b.append("</dl><p class=\"muted small\">");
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
        b.append("</p>");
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
                    .append(esc(t(lang, "Nothing needs your attention right now: no budget is running out, nothing looks "
                            + "duplicated and no category is above your usual."))).append("</p></section>").toString();
        }
        b.append("<span class=\"count\">").append(all.length).append("</span></div>");
        b.append(Cards.list(lang, all, 0, max, "/home"));
        if (all.length > max) {
            b.append("<details class=\"al-more\"><summary>").append(esc(all.length - max == 1 ? t(lang, "1 more alert")
                    : t(lang, "{0} more alerts", all.length - max))).append("</summary>")
                    .append(Cards.list(lang, all, max, all.length, "/home")).append("</details>");
        }
        return b.append("</section>").toString();
    }

    /** Styles for the home cards (the app's glass look restyles .card itself). */
    static final String CSS = """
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
