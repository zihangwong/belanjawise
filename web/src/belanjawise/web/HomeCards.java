package belanjawise.web;

import belanjawise.Money;
import belanjawise.Transaction;
import java.time.LocalDate;

/**
 * The Home page's cards: Safe to Spend as the one big number (with every part of the sum shown),
 * today's allowance, the total in every account, the smart alerts, the latest activity and the
 * month-end forecast with its likely range. Every number comes from SafeToSpend, Forecast,
 * UnifiedMoney and the detectors, worked out in Java; none are guessed or made up for show.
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

    /**
     * Safe to spend, the page's focus: the number, a bar of where the month's money goes (spent, bills
     * still due, savings, left) and the sum behind it line by line, folded away.
     *
     * @param spentToday what went out today, for the meter against today's allowance
     * @param cls        extra classes for the card (its place on the grid)
     */
    static String safe(String lang, SafeToSpend s, long spentToday, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card hero ").append(cls)
                .append(s.known() ? " st-" + s.status() : "").append("\" id=\"safe\" aria-labelledby=\"sts-h\">")
                .append("<div class=\"hero-top\"><h2 id=\"sts-h\">").append(esc(t(lang, "Safe to spend"))).append("</h2>");
        if (!s.known()) {
            return b.append("</div><p class=\"hero-ask\">").append(esc(t(lang, "How much can you spend this month?")))
                    .append("</p><p class=\"hero-line\">").append(esc(t(lang, "Set a monthly limit and BelanjaWise counts down "
                            + "what is left, day by day."))).append("</p><div class=\"hero-foot\">")
                    .append(limitForm(lang, "/home#safe", 0)).append("<p class=\"hero-alt\"><a href=\"/settings#income\">")
                    .append(esc(t(lang, "Have a salary? Set your income instead"))).append("</a></p></div></section>").toString();
        }
        String status = s.status();
        b.append("<span class=\"hero-chip\">").append(esc("over".equals(status) ? t(lang, "Over")
                : "tight".equals(status) ? t(lang, "Tight") : t(lang, "On track"))).append("</span><span class=\"grow\"></span>");
        if (s.perDay > 0) {
            b.append("<div class=\"today\"><span>").append(esc(t(lang, "Spent today: {0}", Money.format(spentToday))))
                    .append(" / <b>").append(Money.format(s.perDay)).append("</b></span><i role=\"img\" aria-label=\"")
                    .append(esc(t(lang, "Spent today: {0}", Money.format(spentToday)) + " / " + Money.format(s.perDay)))
                    .append("\"><u style=\"width:").append(Charts.pct(Math.min(spentToday, s.perDay), s.perDay)).append("\"></u></i></div>");
        }
        b.append("</div><p class=\"hero-num\">").append(Skin.fig(s.safe, "xl")).append("</p><p class=\"hero-line\">");
        if (s.safe < 0) {
            b.append(esc(t(lang, "{0} over for this month.", Money.format(-s.safe))));
        } else if (s.daysLeft <= 1) {
            b.append(esc(t(lang, "All of it is for today, the last day of the month.")));
        } else {
            b.append(esc(t(lang, "About {0} a day for the next {1} days.", Money.format(s.perDay), s.daysLeft)));
        }
        b.append("</p><div class=\"hero-foot\">");

        // the bar says where the month's money goes; the key under it names every part
        long left = Math.max(0, s.safe);
        String[][] parts = {
            {"s", t(lang, "Spent"), "" + s.spent},
            {"b", t(lang, "Bills"), "" + s.billsDue},
            {"g", t(lang, "Savings"), "" + s.saving},
            {"l", t(lang, "Left"), "" + left}};
        StringBuilder says = new StringBuilder();
        StringBuilder bar = new StringBuilder();
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            long sen = Long.parseLong(parts[i][2]);
            if (sen <= 0 && !"l".equals(parts[i][0])) {
                continue;
            }
            String said = parts[i][1] + " " + Money.format(sen);
            says.append(says.length() == 0 ? "" : ", ").append(said);
            if (sen > 0) {
                bar.append("<i class=\"").append(parts[i][0]).append("\" style=\"flex-grow:").append(sen).append("\" data-tip=\"")
                        .append(esc(said)).append("\"></i>");
            }
            key.append("<li><i class=\"").append(parts[i][0]).append("\"></i>").append(esc(parts[i][1])).append(" <b>")
                    .append(Money.format(sen)).append("</b></li>");
        }
        b.append("<div class=\"sbar\" role=\"img\" aria-label=\"").append(esc(says.toString())).append("\">").append(bar)
                .append("</div><ul class=\"skey\">").append(key).append("</ul>");

        // how it is worked out, folded away
        b.append("<details class=\"disclose hero-how\"><summary>").append(esc(t(lang, "How it is worked out"))).append("</summary>")
                .append("<dl class=\"ssum\">");
        String from = SafeToSpend.FROM_LIMIT.equals(s.incomeBasis) ? t(lang, "Your monthly spending limit")
                : SafeToSpend.FROM_SETTINGS.equals(s.incomeBasis) ? t(lang, "Monthly income (from Settings)")
                : t(lang, "Average received a month (last 3 months)");
        row(b, "", from, "+" + Money.format(s.income), null);
        if (!SafeToSpend.SAVE_NONE.equals(s.savingBasis)) {
            String savingLabel = SafeToSpend.SAVE_TARGET.equals(s.savingBasis) ? t(lang, "Your savings target")
                    : SafeToSpend.SAVE_GOALS.equals(s.savingBasis) ? t(lang, "Savings for your goals")
                    : t(lang, "Savings ({0}% of income)", SafeToSpend.DEFAULT_PERCENT);
            row(b, "g", savingLabel, "−" + Money.format(s.saving), SafeToSpend.SAVE_GOALS.equals(s.savingBasis)
                    ? join(s.goalNames) : null);
        }
        row(b, "s", t(lang, "Spent so far"), "−" + Money.format(s.spent), null);
        if (s.billsDue > 0) {
            row(b, "b", t(lang, "Bills still due"), "−" + Money.format(s.billsDue), join(s.billNames));
        }
        b.append("<div class=\"tot\"><dt>").append(esc(t(lang, "Safe to spend"))).append("</dt><dd>")
                .append(MoneyView.signed(s.safe)).append("</dd></div></dl><a class=\"hero-link\" href=\"/planning#savings\">")
                .append(esc(t(lang, "Change"))).append(Ui.icon("right")).append("</a></details>");
        return b.append("</div></section>").toString();
    }

    /** The form for the monthly spending limit (blank clears it); back is where to return after saving. */
    static String limitForm(String lang, String back, long current) {
        String value = current > 0 ? Money.format(current).substring(2).replace(",", "") : "";
        return "<form class=\"inline-form\" method=\"post\" action=\"/spending/limit\">" + Html.hidden("back", back)
                + "<label for=\"lim\">" + esc(t(lang, "Monthly spending limit (RM)")) + "</label><div class=\"inline\">"
                + "<input id=\"lim\" name=\"limit\" inputmode=\"decimal\" placeholder=\"800\" value=\"" + esc(value) + "\">"
                + "<button>" + esc(t(lang, "Save")) + "</button></div></form>";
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

    /**
     * Today's allowance: what can still go out today, what went out, and small bars of every day so
     * far with the allowance as a dashed line. Without a limit or income it shows today's spending
     * against the usual day instead.
     */
    static String allowance(String lang, SafeToSpend s, Insights in, LocalDate today, String cls) {
        long[] daily = in.dailyThisMonth();
        boolean known = s.known();
        long perDay = known ? Math.max(0, s.perDay) : 0;
        long line = known ? perDay : in.averagePerDay();
        String aria = t(lang, "Spending per day") + ". " + (known ? t(lang, "The dashed line is today's allowance.")
                : t(lang, "The dashed line is your average day."));
        StringBuilder b = new StringBuilder("<section class=\"card kpi ").append(cls).append("\" id=\"allowance\"><div class=\"kpi-h\">")
                .append("<h2 class=\"k\">").append(esc(t(lang, known ? "Daily allowance" : "Spent today"))).append("</h2>")
                .append(Ui.icon("calendar")).append("</div><p class=\"v\">")
                .append(Money.format(known ? perDay : in.spentToday())).append("</p><p class=\"d\">");
        if (!known) {
            b.append(esc(t(lang, "{0} a day on average", Money.format(in.averagePerDay()))));
        } else if (s.safe < 0) {
            b.append(esc(t(lang, "Nothing left for today")));
        } else {
            b.append(esc(t(lang, "Spent today: {0}", Money.format(in.spentToday()))));
        }
        return b.append("</p>").append(Charts.miniBars(lang, daily, Math.min(today.getDayOfMonth(), daily.length), line, aria))
                .append("</section>").toString();
    }

    /**
     * Spent this month, the white tile beside the hero: the month so far against last month by the same
     * day, and a small bar for every day so far (the dashed line is the daily allowance, or the usual day).
     */
    static String spent(String lang, SafeToSpend s, Insights in, LocalDate today, String cls) {
        long[] daily = in.dailyThisMonth();
        long now = in.monthToDate();
        long before = in.lastMonthSameDay();
        long line = s.known() ? Math.max(0, s.perDay) : in.averagePerDay();
        String aria = t(lang, "Spending per day") + ". " + (s.known() ? t(lang, "The dashed line is today's allowance.")
                : t(lang, "The dashed line is your average day."));
        StringBuilder b = new StringBuilder("<section class=\"card kpi paper ").append(cls).append("\" id=\"allowance\">")
                .append("<div class=\"kpi-h\"><h2 class=\"k\">").append(esc(t(lang, "Spent this month"))).append("</h2>")
                .append(Ui.icon("calendar")).append("</div><p class=\"v\">").append(Skin.fig(now, "l")).append("</p><p class=\"d\">");
        if (before > 0) {
            long pct = Math.round((now - before) * 100.0 / before);
            String last = I18n.dayMonth(lang, today.minusMonths(1).getMonthValue(),
                    Math.min(today.getDayOfMonth(), today.minusMonths(1).lengthOfMonth()));
            b.append("<span class=\"").append(pct > 0 ? "up" : "down").append("\">").append(pct > 0 ? "▲ " : pct < 0 ? "▼ " : "")
                    .append(Math.abs(pct)).append("%</span> <span class=\"vs\">").append(esc(t(lang, "vs {0} by {1}", Money.format(before), last)))
                    .append("</span>");
        } else {
            b.append(esc(t(lang, "{0} a day on average", Money.format(in.averagePerDay()))));
        }
        return b.append("</p>").append(Charts.miniBars(lang, daily, Math.min(today.getDayOfMonth(), daily.length), line, aria))
                .append("</section>").toString();
    }

    /** The total in every account the user added, with its 30-day line, or how to start. */
    static String total(String lang, UnifiedMoney m, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card kpi sun ").append(cls).append("\" id=\"total\"><div class=\"kpi-h\">")
                .append("<h2 class=\"k\">").append(esc(t(lang, "Total money"))).append("</h2>");
        if (m.accounts.length == 0) {
            return b.append(Ui.icon("wallet")).append("</div><p class=\"v muted\">RM—</p><p class=\"d\">")
                    .append(esc(t(lang, "Add your e-wallets, bank and cash for one total."))).append("</p>")
                    .append("<a class=\"kpi-link\" href=\"/money\">").append(esc(t(lang, "Add accounts"))).append(Ui.icon("right"))
                    .append("</a></section>").toString();
        }
        b.append(m.anyEstimated ? Ui.chip("est", t(lang, "Estimated")) : Ui.chip("ok", t(lang, "Confirmed")))
                .append("</div><p class=\"v\">").append(Skin.fig(m.total, "l")).append("</p><p class=\"d\">")
                .append(esc(m.accounts.length == 1 ? t(lang, "In 1 account") : t(lang, "In {0} accounts", m.accounts.length)))
                .append(" · <a href=\"/money\">").append(esc(t(lang, "Money"))).append("</a></p>");
        if (m.trend.length >= 2) {
            b.append(Charts.spark(m.trend, t(lang, "Total over the last 30 days: from {0} to {1}", MoneyView.signed(m.trend[0]),
                    MoneyView.signed(m.trend[m.trend.length - 1]))));
        }
        return b.append("</section>").toString();
    }

    /**
     * The smart alerts: the most important findings first, each opening to the data behind it and
     * what to do, the rest folded away. Says so when nothing needs attention.
     */
    static String alerts(String lang, Finding[] all, int max, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card ").append(cls).append("\" id=\"c-alerts\" aria-labelledby=\"al-h\">")
                .append("<div class=\"card-h\"><h2 id=\"al-h\">").append(esc(t(lang, "Smart alerts")));
        if (all.length == 0) {
            return b.append("</h2></div>").append(Ui.empty("check", t(lang, "All clear"),
                    t(lang, "All clear. Nothing needs your attention."), "")).append("</section>").toString();
        }
        b.append("<span class=\"count").append(all[0].level >= Finding.WARN ? " hot" : "").append("\">").append(all.length)
                .append("</span></h2></div>").append(rows(lang, all, max, "/home"));
        return b.append("</section>").toString();
    }

    /**
     * Findings as one short line each (an icon for how serious, the title, the amount); opening a
     * line shows the full finding with its evidence and actions. Lines after the first max are folded.
     */
    static String rows(String lang, Finding[] all, int max, String back) {
        StringBuilder b = new StringBuilder("<div class=\"al-list\">");
        for (int i = 0; i < all.length; i++) {
            Finding f = all[i];
            if (i == max) {
                b.append("<details class=\"al-more\"><summary>").append(esc(all.length - max == 1 ? t(lang, "1 more alert")
                        : t(lang, "{0} more alerts", all.length - max))).append("</summary><div class=\"al-list\">");
            }
            String level = f.level >= Finding.ALERT ? "alert" : f.level >= Finding.WARN ? "warn" : "info";
            b.append("<details class=\"al-row lv-").append(level).append("\"><summary><span class=\"al-ic\">")
                    .append(Ui.icon("info".equals(level) ? "info" : "alert")).append("</span><span class=\"al-t\">")
                    .append(esc(f.title)).append("</span>")
                    .append(f.impactSen > 0 ? "<b>" + Money.format(f.impactSen) + "</b>" : "<b></b>").append("</summary>")
                    .append(Cards.list(lang, all, i, i + 1, back)).append("</details>");
        }
        return b.append(all.length > max ? "</div></details></div>" : "</div>").toString();
    }

    /** The latest records (spending, money in and own transfers), newest first. */
    static String recent(String lang, Transaction[] newestFirst, LocalDate today, int max, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card ").append(cls).append("\" id=\"recent\" aria-labelledby=\"rc-h\">")
                .append("<div class=\"card-h\"><h2 id=\"rc-h\">").append(esc(t(lang, "Recent activity")))
                .append("</h2><a href=\"/transactions\">").append(esc(t(lang, "See all"))).append(Ui.icon("right"))
                .append("</a></div>");
        if (newestFirst.length == 0) {
            return b.append(Ui.empty("import", t(lang, "No payments yet"), t(lang, "No payments captured yet. New payment "
                    + "notifications appear here."), "<a class=\"button\" href=\"/add#paste\">" + esc(t(lang, "Paste notifications"))
                    + "</a>")).append("</section>").toString();
        }
        b.append("<ul class=\"lst\">");
        for (int i = 0; i < newestFirst.length && i < max; i++) {
            b.append(ActivityView.row(lang, newestFirst[i], today, true, null));
        }
        return b.append("</ul></section>").toString();
    }

    /** The spending forecast: the likely month total with its range, and what it is made of. */
    static String forecast(String lang, Forecast f, long income, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card fc ").append(cls)
                .append("\" id=\"forecast\" aria-labelledby=\"fc-h\"><div class=\"card-h\"><h2 id=\"fc-h\">")
                .append(esc(t(lang, "Spending forecast"))).append("</h2>").append(Ui.icon("trend")).append("</div>");
        if (f.spentSoFar == 0 && f.historyMonths == 0) {
            return b.append(Ui.empty("trend", t(lang, "No forecast yet"), t(lang, "The forecast starts after your first payments "
                    + "this month."), "")).append("</section>").toString();
        }
        b.append("<p class=\"k\">").append(esc(t(lang, "This month will likely end near"))).append("</p><p class=\"fc-big\">")
                .append(Skin.fig(f.expected, "m")).append("</p><p class=\"fc-range\">")
                .append(esc(t(lang, "Likely between {0} and {1}", Money.format(f.low), Money.format(f.high)))).append("</p>");

        // one scale for spent, the likely range and the income
        long max = Math.max(f.high, income) * 105 / 100;
        if (max > 0) {
            String says = t(lang, "Spent so far") + " " + Money.format(f.spentSoFar) + "; "
                    + t(lang, "Likely between {0} and {1}", Money.format(f.low), Money.format(f.high))
                    + (income > 0 ? "; " + t(lang, "Income") + " " + Money.format(income) : "");
            b.append("<div class=\"fc-track\" role=\"img\" aria-label=\"").append(esc(says)).append("\"><i class=\"sp\" style=\"width:")
                    .append(Charts.pct(f.spentSoFar, max)).append("\" data-tip=\"").append(esc(t(lang, "Spent so far") + ": "
                            + Money.format(f.spentSoFar))).append("\"></i><i class=\"rg\" style=\"left:").append(Charts.pct(f.low, max))
                    .append(";width:").append(Charts.pct(f.high - f.low, max)).append("\" data-tip=\"")
                    .append(esc(t(lang, "Likely between {0} and {1}", Money.format(f.low), Money.format(f.high))))
                    .append("\"></i><i class=\"ex\" style=\"left:").append(Charts.pct(f.expected, max)).append("\"></i>");
            if (income > 0) {
                b.append("<i class=\"in\" style=\"left:").append(Charts.pct(income, max)).append("\" data-tip=\"")
                        .append(esc(t(lang, "Income") + ": " + Money.format(income))).append("\"></i>");
            }
            b.append("</div><ul class=\"fc-key\"><li><i class=\"sp\"></i>").append(esc(t(lang, "Spent so far")))
                    .append("</li><li><i class=\"rg\"></i>").append(esc(t(lang, "Likely range"))).append("</li>")
                    .append(income > 0 ? "<li><i class=\"in\"></i>" + esc(t(lang, "Income")) + "</li>" : "").append("</ul>");
        }
        if (income > 0) {
            b.append("<p class=\"fc-income ").append(f.expected > income ? "bad" : "good").append("\">")
                    .append(esc(f.expected > income ? t(lang, "That is {0} more than your income.", Money.format(f.expected - income))
                            : t(lang, "That leaves about {0} of your income.", Money.format(income - f.expected)))).append("</p>");
        }

        b.append("<details class=\"disclose\"><summary>").append(esc(t(lang, "How it is worked out"))).append("</summary>")
                .append("<dl class=\"parts\"><div><dt>").append(esc(t(lang, "Spent so far"))).append("</dt><dd>")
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
        return b.append("</p></details></section>").toString();
    }

    private static String oneOffs(Forecast f) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < f.oneOffNames.length; i++) {
            b.append(i == 0 ? "" : ", ").append(f.oneOffNames[i]).append(' ').append(Money.format(f.oneOffAmounts[i]));
        }
        return b.toString();
    }

    /** The first steps for a new user: import payments, add accounts, plan. */
    static String start(String lang, String cls) {
        return "<section class=\"card start " + cls + "\"><div class=\"card-h\"><h2>" + esc(t(lang, "Get started")) + "</h2></div>"
                + "<ol class=\"steps\"><li><div><b>" + esc(t(lang, "Paste your own notifications")) + "</b><span class=\"muted small\"> "
                + esc(t(lang, "Or let the Android app save them for you.")) + "</span></div><a class=\"button\" href=\"/add#paste\">"
                + esc(t(lang, "Paste")) + "</a></li><li><div><b>" + esc(t(lang, "Add your e-wallets, bank and cash for one total."))
                + "</b></div><a class=\"button secondary\" href=\"/money\">" + esc(t(lang, "Money")) + "</a></li>"
                + "<li><div><b>" + esc(t(lang, "Set a budget or a goal")) + "</b></div><a class=\"button secondary\" href=\"/planning\">"
                + esc(t(lang, "Plan")) + "</a></li></ol></section>";
    }

    /** Styles for the Home cards. */
    static final String CSS = """
            /* the hero: one number, inverse colours (orange-red, with a soft sheen) */
            .hero{display:flex;flex-direction:column;background:var(--hero-bg);color:var(--hero-ink);border:0;padding:24px 26px 22px;min-height:100%}
            .hero.st-tight{background:var(--hero-tight-bg)}.hero.st-over{background:var(--hero-over-bg)}
            .hero a{color:inherit}
            .hero-top{display:flex;align-items:center;justify-content:space-between;gap:12px}
            .hero-top h2{color:var(--hero-2);font-size:12.5px;font-weight:650;letter-spacing:.07em;text-transform:uppercase}
            .hero-chip{display:inline-flex;align-items:center;gap:6px;height:26px;padding:0 11px;border-radius:99px;font-size:12px;font-weight:700;
            background:var(--hero-chip);color:var(--hero-chip-ink);white-space:nowrap}
            .hero-chip::before{content:"";width:6px;height:6px;border-radius:50%;background:currentColor}
            .st-tight .hero-chip{background:var(--hero-tight-chip);color:var(--hero-tight-chip-ink)}
            .st-over .hero-chip{background:var(--hero-over-chip);color:var(--hero-over-chip-ink)}
            .hero-num{margin:22px 0 8px;font-size:clamp(48px,6.6vw,92px);font-weight:750;line-height:.9;letter-spacing:-.05em;
            color:var(--hero-num);font-variant-numeric:tabular-nums;white-space:nowrap}
            .hero-num small{display:inline-block;font-size:.32em;font-weight:650;letter-spacing:0;vertical-align:top;margin:.32em .16em 0 0}
            .st-tight .hero-num{color:var(--hero-tight-num)}.st-over .hero-num{color:var(--hero-over-num)}
            .hero-line{margin:0;font-size:15.5px;font-weight:500;color:var(--hero-ink);opacity:.9;max-width:44ch}
            .hero-ask{margin:18px 0 6px;font-size:clamp(26px,3vw,36px);font-weight:700;letter-spacing:-.03em;line-height:1.1}
            .hero-foot{margin-top:auto;padding-top:24px}
            .sbar{display:flex;gap:3px;height:12px}
            .sbar i{display:block;min-width:4px;border-radius:3px;cursor:crosshair}
            .sbar .s,.skey i.s,.ssum i.s{background:var(--hero-ink)}
            .sbar .b,.skey i.b,.ssum i.b{background:color-mix(in srgb,var(--hero-ink) 45%,transparent)}
            .sbar .g,.skey i.g,.ssum i.g{background:repeating-linear-gradient(135deg,var(--hero-ink) 0 1.6px,transparent 1.6px 4.6px);
            box-shadow:inset 0 0 0 1px color-mix(in srgb,var(--hero-ink) 55%,transparent)}
            .sbar .l,.skey i.l{background:var(--hero-line)}
            .skey{list-style:none;margin:12px 0 0;padding:0;display:flex;flex-wrap:wrap;gap:6px 18px;font-size:13px;color:var(--hero-2)}
            .skey li{display:flex;align-items:center;gap:7px}
            .skey b{color:var(--hero-ink);font-weight:650;font-variant-numeric:tabular-nums}
            .skey i,.ssum i{display:block;width:10px;height:10px;border-radius:3px;flex:none}
            .hero-how{margin-top:14px;border-top:1px solid var(--hero-line)}
            .hero .disclose>summary{color:var(--hero-2);min-height:42px}
            .hero .disclose[open]>summary{color:var(--hero-ink)}
            .ssum{display:grid;gap:8px;margin:2px 0 12px}
            .ssum div{display:flex;justify-content:space-between;gap:12px;align-items:baseline;font-size:14px}
            .ssum dt{display:flex;flex-wrap:wrap;align-items:center;gap:0 8px;color:var(--hero-2)}
            .ssum dt small{flex-basis:100%;font-size:12px}
            .ssum dd{margin:0;font-weight:650;font-variant-numeric:tabular-nums;white-space:nowrap}
            .ssum .tot{border-top:1px solid var(--hero-line);padding-top:8px}
            .ssum .tot dt{color:var(--hero-ink);font-weight:700}.ssum .tot dd{font-weight:750}
            .hero-link{display:inline-flex;align-items:center;gap:2px;font-weight:650;font-size:14px;text-decoration:none}
            .hero-link .gi{width:16px;height:16px}
            .hero label{color:var(--hero-2)}
            .hero input{background:transparent;color:var(--hero-ink);border-color:var(--hero-line)}
            .hero input:hover{border-color:var(--hero-2)}
            .hero input::placeholder{color:var(--hero-2)}
            .hero input:focus-visible{outline-color:var(--hero-ink)}
            .hero button{background:var(--hero-ink);color:var(--hero-bg)}
            .hero button:hover{background:var(--hero-ink);opacity:.9}
            .hero-alt{margin:12px 0 0;font-size:13.5px;color:var(--hero-2)}
            .inline{display:flex;gap:8px;align-items:center}.inline input{flex:1;min-width:0}.inline button{flex:none}
            .inline-form label{margin-top:0}

            /* number tiles */
            .kpi{display:flex;flex-direction:column}
            .kpi-h{display:flex;align-items:center;justify-content:space-between;gap:8px;min-height:24px}
            .kpi-h>.gi{width:18px;height:18px;color:var(--muted)}
            .kpi-link{display:inline-flex;align-items:center;gap:2px;margin-top:auto;padding-top:10px;font-weight:650;font-size:14px;text-decoration:none}
            .kpi-link .gi{width:16px;height:16px}
            .kpi .d a{color:var(--text-2)}
            .kpi .mini-bars{margin-top:auto;padding-top:12px}
            .kpi .spark{height:56px;margin-top:auto}
            .kpi .v.muted{color:var(--faint)}

            /* alerts */
            .count.hot{background:var(--warn-bg);color:var(--warn)}
            .al-list{display:grid}
            .al-row{border-top:1px solid var(--line)}
            .al-list>.al-row:first-child{border-top:0}
            .al-row>summary{display:grid;grid-template-columns:34px minmax(0,1fr) auto 14px;gap:12px;align-items:center;min-height:56px;padding:6px 0}
            .al-row>summary::after{content:"";width:7px;height:7px;border-right:1.7px solid var(--muted);border-bottom:1.7px solid var(--muted);
            transform:rotate(-45deg);justify-self:center;transition:transform .2s ease-out}
            .al-row[open]>summary::after{transform:rotate(45deg)}
            .al-ic{width:34px;height:34px;border-radius:11px;display:grid;place-items:center;background:var(--surface-3);color:var(--text-2)}
            .al-ic .gi{width:17px;height:17px}
            .lv-alert .al-ic{background:var(--risk-bg);color:var(--risk)}.lv-warn .al-ic{background:var(--warn-bg);color:var(--warn)}
            .al-t{font-weight:600;font-size:14.5px;line-height:1.35}
            .al-row>summary b{font-weight:650;font-size:14px;font-variant-numeric:tabular-nums;color:var(--text-2)}
            .al-row .finding{margin:0 0 12px}
            .al-more{border-top:1px solid var(--line)}
            .al-more>summary{display:flex;align-items:center;min-height:46px;font-weight:600;font-size:14px;color:var(--text-2)}
            .al-more[open]>summary{color:var(--text)}

            /* the forecast */
            .fc-big{margin:6px 0 2px;font-size:30px;font-weight:700;letter-spacing:-.03em;line-height:1.1;font-variant-numeric:tabular-nums}
            .fc-range{margin:0 0 14px;color:var(--text-2);font-size:14px}
            .fc-track{position:relative;height:14px;border-radius:7px;background:var(--surface-3);margin:8px 0 12px}
            .fc-track i{position:absolute;top:0;bottom:0;display:block;cursor:crosshair}
            .fc-track .sp,.fc-key i.sp{background:var(--bar-hi)}
            .fc-track .sp{left:0;border-radius:7px 0 0 7px}
            .fc-track .rg,.fc-key i.rg{background:repeating-linear-gradient(135deg,color-mix(in srgb,var(--text) 55%,transparent) 0 1.6px,transparent 1.6px 4.6px)}
            .fc-track .rg{border-radius:3px;box-shadow:inset 0 0 0 1px color-mix(in srgb,var(--text) 35%,transparent)}
            .fc-track .ex{width:3px;margin-left:-1.5px;top:-5px;bottom:-5px;background:var(--text);border-radius:2px;cursor:default}
            .fc-track .in,.fc-key i.in{background:var(--risk-fill)}
            .fc-track .in{width:3px;margin-left:-1.5px;top:-5px;bottom:-5px;border-radius:2px}
            .fc-key{display:flex;flex-wrap:wrap;gap:6px 16px;list-style:none;margin:0 0 4px;padding:0;font-size:12.5px;color:var(--text-2)}
            .fc-key li{display:flex;align-items:center;gap:6px}.fc-key i{display:block;width:12px;height:10px;border-radius:3px}
            .fc-key i.in{width:3px;height:12px;border-radius:2px}
            .fc-income{font-weight:650;margin:10px 0 0;font-size:14px}.fc-income.bad{color:var(--risk)}.fc-income.good{color:var(--good)}
            .parts{display:grid;gap:8px;margin:2px 0 10px}
            .parts div{display:flex;justify-content:space-between;gap:12px;align-items:baseline;font-size:14px}
            .parts dt{display:flex;flex-wrap:wrap;gap:0 8px;color:var(--text-2)}
            .parts dt small{flex-basis:100%;color:var(--muted);font-size:12px}
            .parts dd{margin:0;font-weight:650;font-variant-numeric:tabular-nums;white-space:nowrap}
            .fc .disclose{margin-top:10px;border-top:1px solid var(--line)}
            .start .steps b{font-weight:650}
            """;
}
