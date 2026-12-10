package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

import belanjawise.Category;
import belanjawise.Goal;
import belanjawise.Money;

/**
 * The Plan page: smart budgets (how much is left per day and when a budget runs out at this pace,
 * with limits suggested from the user's own last three months), the month's spending limit or
 * savings target, savings goals (what to put aside each month to reach each one in time), the
 * subscriptions still charging, and a what-if calculator that answers as the choice changes.
 * Every number is worked out in Java from the user's records.
 */
final class PlanningView {

    /** The cuts offered in the what-if calculator, in percent. */
    static final int[] CUTS = {10, 20, 30, 50};

    private PlanningView() {
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    /**
     * The whole page body: budgets and what-if in the wide column, the month's plan, goals and
     * subscriptions beside them.
     *
     * @param whatIfCategory the category the what-if form was sent with, or null for the default
     */
    static String page(String lang, UserData d, String whatIfCategory, int whatIfCut) {
        StringBuilder b = new StringBuilder(Ui.pageHead(esc(t(lang, "Budgets, goals and what if")), esc(t(lang, "Plan")), ""));
        b.append("<div class=\"cols\"><div class=\"col\">").append(budgets(lang, d)).append(whatIf(lang, d, whatIfCategory, whatIfCut))
                .append("</div><div class=\"col\">").append(savings(lang, d)).append(goals(lang, d)).append(subscriptions(lang, d))
                .append("</div></div>");
        return b.toString();
    }

    // ----- savings -----

    /** The month's plan: a spending limit (students, allowances) or a savings target kept aside from the income. */
    private static String savings(String lang, UserData d) {
        SafeToSpend s = d.safeToSpend();
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"savings\" aria-labelledby=\"ps-h\"><div class=\"card-h\">")
                .append("<h2 id=\"ps-h\">").append(esc(t(lang, "Your month"))).append("</h2>").append(Ui.icon("gauge")).append("</div>");
        b.append("<p class=\"muted small\">").append(esc(t(lang, "No fixed income, like a student? Set how much you can spend a month.")))
                .append("</p>").append(HomeCards.limitForm(lang, "/planning#savings", d.spendingLimit));
        if (d.spendingLimit > 0) {
            b.append("<p class=\"hint\">").append(esc(t(lang, "Safe to Spend starts from this limit. Leave it blank to use "
                    + "your income."))).append("</p></section>");
            return b.toString();
        }
        b.append("<hr><h3>").append(esc(t(lang, "Savings target"))).append("</h3>");
        if (s.known()) {
            String share = s.income > 0 ? t(lang, "{0}% of your income", s.saving * 100 / s.income) : "";
            b.append("<p class=\"pl-save\"><b>").append(Money.format(s.saving)).append("</b> ").append(esc(t(lang, "a month")))
                    .append(share.isEmpty() ? "" : " <span class=\"muted\">(" + esc(share) + ")</span>").append("</p>");
        }
        String current = d.savingsTarget >= 0 ? Money.format(d.savingsTarget).substring(2).replace(",", "") : "";
        b.append("<form class=\"inline-form\" method=\"post\" action=\"/savings/target\"><label for=\"sv\">").append(esc(t(lang,
                "Savings target a month (RM)"))).append("</label><div class=\"inline\"><input id=\"sv\" name=\"target\" "
                + "inputmode=\"decimal\" value=\"").append(esc(current)).append("\"><button>").append(esc(t(lang, "Save")))
                .append("</button></div></form><p class=\"hint\">").append(esc(t(lang, "Kept aside before Safe to Spend. Leave it "
                        + "blank for {0}% of your income.", SafeToSpend.DEFAULT_PERCENT))).append("</p></section>");
        return b.toString();
    }

    // ----- budgets -----

    private static String budgets(String lang, UserData d) {
        SmartBudgets.Line[] lines = SmartBudgets.forBudgets(d);
        YearMonth month = YearMonth.from(d.today);
        long monthPercent = d.today.getDayOfMonth() * 100L / month.lengthOfMonth();
        int daysLeft = month.lengthOfMonth() - d.today.getDayOfMonth() + 1;
        int shown = 0;
        int over = 0;
        int warn = 0;
        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            SmartBudgets.Line l = lines[i];
            if (l.limit <= 0) {
                continue;
            }
            shown++;
            if (l.left < 0) {
                over++;
            } else if (l.level != null) {
                warn++;
            }
            rows.append("<div class=\"pl-budget\">").append(Viz.meter(lang, I18n.category(lang, l.category), l.used, l.limit,
                    t(lang, "of the budget"), monthPercent, l.forecast, BudgetAlerts.PACE.equals(l.level)))
                    .append("<p class=\"hint\">");
            if (l.left < 0) {
                rows.append(esc(t(lang, "Over by {0}. Anything more in {1} this month adds to it.", Money.format(-l.left),
                        I18n.category(lang, l.category))));
            } else if (l.runOut != null) {
                rows.append(esc(t(lang, "At {0} a day it runs out on {1}. To make it last, keep to about {2} a day.",
                        Money.format(l.pace), dayMonth(lang, l.runOut), Money.format(l.perDay))));
            } else {
                rows.append(esc(t(lang, "{0} left: about {1} a day for {2} days.", Money.format(l.left), Money.format(l.perDay),
                        daysLeft)));
            }
            rows.append("</p></div>");
        }
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"budgets\" aria-labelledby=\"pb-h\"><div class=\"card-h\">")
                .append("<h2 id=\"pb-h\">").append(esc(t(lang, "Smart budgets"))).append("</h2>");
        if (shown > 0) {
            b.append(over > 0 ? Ui.chip("risk", over == 1 ? t(lang, "1 over") : t(lang, "{0} over", over))
                    : warn > 0 ? Ui.chip("warn", warn == 1 ? t(lang, "1 to watch") : t(lang, "{0} to watch", warn))
                    : Ui.chip("ok", t(lang, "On track")));
        }
        b.append("</div>");
        if (shown == 0) {
            b.append(Ui.empty("gauge", t(lang, "No budgets yet"), t(lang, "No budgets yet. Set one below, or take a suggestion "
                    + "from your own spending."), ""));
        } else {
            b.append("<div class=\"pl-key\"><span><i class=\"now\"></i>").append(esc(t(lang, "Today in the month")))
                    .append("</span></div>").append(rows);
        }

        SmartBudgets.Line[] ideas = SmartBudgets.suggestions(d);
        if (ideas.length > 0) {
            b.append("<h3 class=\"pl-sub\">").append(esc(t(lang, "Suggested from your last 3 months"))).append("</h3><ul class=\"pl-ideas\">");
            for (int i = 0; i < ideas.length && i < 4; i++) {
                SmartBudgets.Line l = ideas[i];
                b.append("<li><span><b>").append(esc(I18n.category(lang, l.category))).append("</b><small>")
                        .append(esc(t(lang, "You usually spend {0} a month; {1} so far this month.", Money.format(l.usual),
                                Money.format(l.used)))).append("</small></span><form method=\"post\" action=\"/budget\">")
                        .append(Html.hidden("back", "/planning")).append(Html.hidden("category", l.category))
                        .append(Html.hidden("limit", Money.format(l.suggested).substring(2).replace(",", "")))
                        .append("<button class=\"secondary\">").append(esc(t(lang, "Set {0}", Money.format(l.suggested))))
                        .append("</button></form></li>");
            }
            b.append("</ul>");
        }
        b.append("<details class=\"disclose\"").append(shown == 0 && ideas.length == 0 ? " open" : "").append("><summary>")
                .append(esc(t(lang, "Set or change a budget"))).append("</summary><form method=\"post\" action=\"/budget\" ")
                .append("class=\"pl-form\">").append(Html.hidden("back", "/planning")).append("<label>").append(esc(t(lang, "Category")))
                .append(Html.categorySelect(lang, "category", Category.EXPENSE, null)).append("</label><label>")
                .append(esc(t(lang, "Limit (RM)"))).append("<input name=\"limit\" inputmode=\"decimal\" required></label><button>")
                .append(esc(t(lang, "Save budget"))).append("</button></form><p class=\"hint\">")
                .append(esc(t(lang, "Enter 0 to remove a budget."))).append("</p></details>");
        return b.append("</section>").toString();
    }

    // ----- goals -----

    private static String goals(String lang, UserData d) {
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"goals\" aria-labelledby=\"pg-h\"><div class=\"card-h\">")
                .append("<h2 id=\"pg-h\">").append(esc(t(lang, "Savings goals")));
        if (d.goals.length > 0) {
            b.append(" <span class=\"count\">").append(d.goals.length).append("</span>");
        }
        b.append("</h2>").append(Ui.icon("target")).append("</div>");
        String thisMonth = YearMonth.from(d.today).toString();
        long needed = 0;
        for (int i = 0; i < d.goals.length; i++) {
            Goal g = d.goals[i];
            needed += Math.max(0, g.monthlyNeeded(d.today) - g.savedIn(thisMonth));
            b.append("<article class=\"pl-goal\"><div class=\"pl-goal-top\"><h3>").append(esc(g.getName())).append("</h3><span>")
                    .append(Money.format(g.getSavedSen())).append(" <small>/ ").append(Money.format(g.getTargetSen()))
                    .append("</small></span></div><div class=\"pl-track").append(g.isReached() ? " done" : "")
                    .append("\" role=\"img\" aria-label=\"").append(esc(t(lang, "{0}% saved", g.percent()))).append("\" data-tip=\"")
                    .append(esc(t(lang, "{0}% saved", g.percent()))).append("\"><i style=\"width:").append(g.percent())
                    .append("%\"></i></div><p class=\"hint\">");
            if (g.isReached()) {
                b.append(esc(t(lang, "Reached. Well done!")));
            } else if (g.getDeadline().isEmpty()) {
                b.append(esc(t(lang, "{0}% saved, {1} to go. No deadline.", g.percent(), Money.format(g.remainingSen()))));
            } else {
                long still = Math.max(0, g.monthlyNeeded(d.today) - g.savedIn(thisMonth));
                b.append(esc(t(lang, "{0} to go by {1}: put aside {2} a month ({3} months).", Money.format(g.remainingSen()),
                        g.getDeadline(), Money.format(g.monthlyNeeded(d.today)), g.monthsLeft(d.today))));
                b.append(' ').append(esc(still == 0 ? t(lang, "This month's part is done.")
                        : t(lang, "Still {0} this month.", Money.format(still))));
            }
            b.append("</p><details class=\"disclose\"><summary>").append(esc(t(lang, "Put aside or take out")))
                    .append("</summary><form method=\"post\" action=\"/goals/save\" class=\"pl-row\">").append(Html.hidden("id", "" + g.getId()))
                    .append("<input name=\"amount\" inputmode=\"decimal\" required aria-label=\"").append(esc(t(lang, "Amount (RM)")))
                    .append("\" placeholder=\"").append(esc(t(lang, "Amount (RM)"))).append("\"><button name=\"do\" value=\"add\">")
                    .append(esc(t(lang, "Put aside"))).append("</button><button name=\"do\" value=\"out\" class=\"secondary\">")
                    .append(esc(t(lang, "Take out"))).append("</button></form><form method=\"post\" action=\"/goals/delete\" ")
                    .append("onsubmit=\"return confirm(this.dataset.q)\" data-q=\"").append(esc(t(lang, "Delete this goal?")))
                    .append("\">").append(Html.hidden("id", "" + g.getId())).append("<button class=\"linkish\">")
                    .append(esc(t(lang, "Delete goal"))).append("</button></form></details></article>");
        }
        if (d.goals.length == 0) {
            b.append(Ui.empty("target", t(lang, "No goals yet."), t(lang, "A laptop, a trip, a safety cushion: give it a name "
                    + "and a date, and BelanjaWise works out what to put aside each month."), ""));
        } else if (needed > 0) {
            b.append("<p class=\"note-line\">").append(Ui.icon("info")).append("<span>").append(esc(t(lang, "Safe to Spend keeps "
                    + "{0} out this month for your goals.", Money.format(needed)))).append("</span></p>");
        }
        if (d.goals.length < belanjawise.GoalStore.MAX_PER_USER) {
            b.append("<details class=\"disclose\"").append(d.goals.length == 0 ? " open" : "").append("><summary>")
                    .append(esc(t(lang, "New goal"))).append("</summary><form method=\"post\" action=\"/goals/add\" class=\"pl-form\">")
                    .append("<label>").append(esc(t(lang, "Name"))).append("<input name=\"name\" maxlength=\"40\" required placeholder=\"")
                    .append(esc(t(lang, "e.g. Laptop"))).append("\"></label><label>").append(esc(t(lang, "Target (RM)")))
                    .append("<input name=\"target\" inputmode=\"decimal\" required></label><label>")
                    .append(esc(t(lang, "Deadline (optional)"))).append("<input name=\"deadline\" type=\"date\" min=\"")
                    .append(d.today).append("\"></label><button>").append(esc(t(lang, "Add goal"))).append("</button></form></details>");
        }
        return b.append("</section>").toString();
    }

    // ----- subscriptions -----

    /** What still charges every month, the next charges, and a link to the full list. */
    private static String subscriptions(String lang, UserData d) {
        Insights in = d.insights;
        Insights.Subscription[] subs = in.subscriptions();
        long monthly = in.activeSubscriptionsMonthly();
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"c-subs\" aria-labelledby=\"psub-h\"><div class=\"card-h\">")
                .append("<h2 id=\"psub-h\">").append(esc(t(lang, "Subscriptions"))).append("</h2><a href=\"/subscriptions\">")
                .append(esc(t(lang, "See all"))).append(Ui.icon("right")).append("</a></div>");
        int active = 0;
        for (int i = 0; i < subs.length; i++) {
            if (subs[i].active) {
                active++;
            }
        }
        if (active == 0) {
            return b.append(Ui.empty("repeat", t(lang, "Nothing is still charging."), t(lang, "No subscriptions found yet. Netflix, "
                    + "Spotify, iCloud and anything that charges the same amount every month will show up here."), ""))
                    .append("</section>").toString();
        }
        b.append("<p class=\"pl-save\"><b>").append(Money.format(monthly)).append("</b> ").append(esc(t(lang, "a month")))
                .append(" <span class=\"muted\">· ").append(esc(t(lang, "{0} a year", Money.format(monthly * 12))))
                .append("</span></p><ul class=\"lst\">");
        // the active ones, soonest charge first
        int[] order = new int[active];
        String[] dates = new String[subs.length];
        for (int i = 0, k = 0; i < subs.length; i++) {
            dates[i] = subs[i].nextExpected == null ? "" : subs[i].nextExpected;
            if (subs[i].active) {
                order[k++] = i;
            }
        }
        Viz.sortByText(order, dates);
        for (int k = 0; k < order.length && k < 4; k++) {
            Insights.Subscription s = subs[order[k]];
            b.append("<li><span class=\"av\" style=\"--ink:").append(Html.appInk(s.app)).append("\" aria-hidden=\"true\">")
                    .append(Ui.icon("repeat")).append("</span><div class=\"li-t\"><b>").append(esc(s.displayName))
                    .append("</b><span>").append(esc(t(lang, "Next charge around {0}", nextDay(lang, s.nextExpected))))
                    .append("</span></div><span class=\"amt\">").append(Money.format(s.monthlyCost)).append("</span></li>");
        }
        return b.append("</ul></section>").toString();
    }

    private static String nextDay(String lang, String date) {
        try {
            return dayMonth(lang, date);
        } catch (RuntimeException e) {
            return date;
        }
    }

    // ----- what-if -----

    /**
     * What cutting one category by some percent would save, and what that means for the goals. The
     * answer is shown at once for the biggest category, and changes as the choice changes (the
     * server works it out; without the script the button sends the form).
     */
    private static String whatIf(String lang, UserData d, String category, int cut) {
        String chosen = category != null && Category.isExpenseCategory(category) ? category : biggest(d);
        int pct = isCut(cut) ? cut : 20;
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"whatif\" aria-labelledby=\"pw-h\"><div class=\"card-h\">")
                .append("<h2 id=\"pw-h\">").append(Ui.icon("sparkle")).append(esc(t(lang, "What if?"))).append("</h2></div>")
                .append("<p class=\"muted small\">").append(esc(t(lang, "See what spending less on one thing would change. Based "
                        + "on your usual month."))).append("</p><form method=\"get\" action=\"/planning\" class=\"wi-form\" ")
                .append("data-live=\"wi-out\"><label class=\"wi-cat\">").append(esc(t(lang, "If I spend less on")))
                .append(Html.categorySelect(lang, "wi", Category.EXPENSE, chosen)).append("</label><fieldset class=\"wi-cut\"><legend>")
                .append(esc(t(lang, "by"))).append("</legend><div class=\"seg\">");
        for (int i = 0; i < CUTS.length; i++) {
            b.append("<label><input type=\"radio\" name=\"cut\" value=\"").append(CUTS[i]).append('"')
                    .append(CUTS[i] == pct ? " checked" : "").append("><span>").append(CUTS[i]).append("%</span></label>");
        }
        b.append("</div></fieldset><button class=\"secondary\" data-live-hide>").append(esc(t(lang, "Show me")))
                .append("</button></form><div id=\"wi-out\" class=\"wi-out\" aria-live=\"polite\">");
        if (chosen != null) {
            b.append(whatIfResult(lang, d, chosen, pct));
        }
        return b.append("</div></section>").toString();
    }

    /** The expense category with the most usual spending, or null when there is none. */
    private static String biggest(UserData d) {
        String best = null;
        long most = 0;
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            SmartBudgets.Line l = SmartBudgets.forCategory(d, Category.EXPENSE[i]);
            long base = l.usual > 0 ? l.usual : l.forecast;
            if (base > most) {
                most = base;
                best = Category.EXPENSE[i];
            }
        }
        return best;
    }

    /** The what-if answer, in words with its numbers. */
    static String whatIfResult(String lang, UserData d, String category, int cut) {
        SmartBudgets.Line l = SmartBudgets.forCategory(d, category);
        String name = I18n.category(lang, category);
        long base = l.usual > 0 ? l.usual : l.forecast;
        StringBuilder b = new StringBuilder("<div class=\"pl-result\" role=\"status\">");
        if (base <= 0) {
            return b.append("<p>").append(esc(t(lang, "There is no {0} spending in your last three months or this month, so "
                    + "there is nothing to cut.", name))).append("</p></div>").toString();
        }
        long monthly = base * cut / 100;
        b.append("<p class=\"pl-big\">").append(esc(t(lang, "About {0} a month", Money.format(monthly)))).append("</p>")
                .append("<div class=\"wi-bar\" role=\"img\" aria-label=\"").append(esc(t(lang, "{0} less on {1}: from {2} to {3} a "
                        + "month, {4} a year.", cut + "%", name, Money.format(base), Money.format(base - monthly),
                        Money.format(monthly * 12)))).append("\"><i class=\"keep\" style=\"flex-grow:").append(base - monthly)
                .append("\" data-tip=\"").append(esc(Money.format(base - monthly))).append("\"></i><i class=\"cut\" style=\"flex-grow:")
                .append(monthly).append("\" data-tip=\"").append(esc(t(lang, "About {0} a month", Money.format(monthly))))
                .append("\"></i></div><ul class=\"wi-key\"><li><i class=\"keep\"></i>").append(esc(t(lang, "Spent")))
                .append("</li><li><i class=\"cut\"></i>").append(esc(t(lang, "Savings"))).append("</li></ul><p>")
                .append(esc(t(lang, "{0} less on {1}: from {2} to {3} a month, {4} a year.", cut + "%",
                        name, Money.format(base), Money.format(base - monthly), Money.format(monthly * 12)))).append("</p>");
        // what it means for the goals
        long needed = 0;
        Goal open = null;
        for (int i = 0; i < d.goals.length; i++) {
            Goal g = d.goals[i];
            needed += Math.max(0, g.monthlyNeeded(d.today));
            if (open == null && !g.isReached()) {
                open = g;
            }
        }
        if (needed > 0) {
            b.append("<p>").append(esc(monthly >= needed ? t(lang, "That is enough for the {0} a month your goals need.",
                    Money.format(needed)) : t(lang, "That covers {0}% of the {1} a month your goals need.",
                    Charts.percent(monthly, needed), Money.format(needed)))).append("</p>");
        } else if (open != null && monthly > 0) {
            long months = (open.remainingSen() + monthly - 1) / monthly;
            b.append("<p>").append(esc(t(lang, "Saved every month, it would reach your goal {0} in about {1} months.", open.getName(),
                    months))).append("</p>");
        }
        b.append("<p class=\"hint\">").append(esc(l.usual > 0 ? t(lang, "{0} is your average {1} month over the last three months.",
                Money.format(base), name) : t(lang, "{0} is this month's {1} forecast (no earlier months yet).", Money.format(base),
                name)));
        if (d.income > 0) {
            b.append(' ').append(esc(t(lang, "That is {0}% of your monthly income.", Charts.percent(monthly, d.income))));
        }
        return b.append("</p></div>").toString();
    }

    /** True for one of the offered cuts. */
    static boolean isCut(int cut) {
        for (int i = 0; i < CUTS.length; i++) {
            if (CUTS[i] == cut) {
                return true;
            }
        }
        return false;
    }

    private static String dayMonth(String lang, String date) {
        LocalDate d = LocalDate.parse(date);
        return I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
    }

    /** Styles for the Plan page. */
    static final String CSS = """
            .pl-budget{padding:2px 0 0}.pl-budget .hint{margin:0 0 6px}
            .pl-budget+.pl-budget{border-top:1px solid var(--line)}
            .pl-budget .meter{border-bottom:0}
            .pl-key{display:flex;justify-content:flex-end;gap:14px;font-size:12px;color:var(--muted);margin:-6px 0 2px}
            .pl-key span{display:flex;align-items:center;gap:6px}.pl-key i.now{width:2px;height:12px;background:var(--text);opacity:.55}
            .pl-sub{margin:18px 0 8px;font-size:13px;font-weight:650;color:var(--muted);text-transform:uppercase;letter-spacing:.05em}
            .pl-form{display:grid;gap:10px;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));align-items:end;margin:6px 0 4px}
            .pl-form label{display:grid;gap:6px;margin:0}
            .pl-ideas{list-style:none;padding:0;margin:0;display:grid}
            .pl-ideas li{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:10px 0;border-top:1px solid var(--line)}
            .pl-ideas li:first-child{border-top:0}
            .pl-ideas span{display:grid;gap:2px;min-width:0}.pl-ideas small{color:var(--muted);font-size:12.5px}
            .pl-ideas form{margin:0}.pl-ideas button{min-height:36px;padding:0 14px;font-size:13.5px}
            .card .disclose{margin-top:10px;border-top:1px solid var(--line)}
            .pl-save{margin:0 0 12px;font-size:15px}.pl-save b{font-size:26px;font-weight:700;letter-spacing:-.02em;font-variant-numeric:tabular-nums}
            .pl-goal{padding:14px 0 4px;border-top:1px solid var(--line)}
            .pl-goal:first-of-type{border-top:0;padding-top:2px}
            .pl-goal-top{display:flex;justify-content:space-between;gap:10px;align-items:baseline}
            .pl-goal-top h3{font-size:15px}.pl-goal-top span{font-variant-numeric:tabular-nums;font-weight:700;white-space:nowrap}
            .pl-goal-top small{color:var(--muted);font-weight:500;font-size:13px}
            .pl-track{height:10px;border-radius:5px;background:var(--surface-3);overflow:hidden;margin:10px 0 2px;cursor:crosshair}
            .pl-track i{display:block;height:100%;background:var(--bar-hi);border-radius:5px}
            .pl-track.done i{background:var(--good)}
            .pl-goal .hint{margin:6px 0 0}
            .pl-goal .disclose{border-top:0;margin-top:2px}
            .pl-row{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:0 0 8px}
            .pl-row input{flex:1 1 120px;min-width:0}
            .wi-form{display:grid;grid-template-columns:minmax(0,1fr) auto;gap:10px 14px;align-items:end;margin:6px 0 4px}
            .wi-cat{display:grid;gap:6px;margin:0}
            .wi-cut{border:0;margin:0;padding:0;min-width:0}
            .wi-cut legend{padding:0;margin:0 0 6px;font-weight:600;font-size:13.5px;color:var(--text-2)}
            .wi-form>button{grid-column:1/-1;justify-self:start}
            .seg>label{flex:1;position:relative;display:flex;margin:0;cursor:pointer}
            .seg>label input{position:absolute;opacity:0;width:1px;height:1px}
            .seg>label span{flex:1;display:grid;place-items:center;min-height:40px;padding:0 12px;border-radius:9px;color:var(--text-2);
            font-weight:650;font-size:14px;font-variant-numeric:tabular-nums}
            .seg>label:hover span{color:var(--text)}
            .seg>label input:checked+span{background:var(--surface);color:var(--text);box-shadow:0 1px 2px rgba(0,0,0,.14)}
            .seg>label input:focus-visible+span{outline:2px solid var(--focus);outline-offset:1px}
            .wi-cut .seg{min-height:46px}
            @media (max-width:560px){.wi-form{grid-template-columns:1fr}}
            .wi-out{margin-top:16px;transition:opacity .2s}.wi-out[aria-busy=true]{opacity:.5}
            .pl-result{background:var(--surface-2);border:1px solid var(--line);border-radius:var(--r-md);padding:16px 18px}
            .pl-result p{margin:0 0 8px;font-size:14.5px}.pl-result p:last-child{margin-bottom:0}
            .pl-big{font-size:28px!important;font-weight:750;letter-spacing:-.025em;line-height:1.15}
            .wi-bar{display:flex;gap:3px;height:12px;margin:12px 0 12px}
            .wi-bar i{display:block;border-radius:3px;min-width:4px;cursor:crosshair}
            .wi-bar .keep,.wi-key i.keep{background:var(--bar)}
            .wi-bar .cut,.wi-key i.cut{background:repeating-linear-gradient(135deg,var(--bar-hi) 0 1.6px,transparent 1.6px 4.6px);
            box-shadow:inset 0 0 0 1px color-mix(in srgb,var(--bar-hi) 60%,transparent)}
            .wi-key{display:flex;gap:16px;list-style:none;margin:-4px 0 10px;padding:0;font-size:12.5px;color:var(--text-2)}
            .wi-key li{display:flex;align-items:center;gap:6px}.wi-key i{display:block;width:12px;height:10px;border-radius:3px}
            """;
}
