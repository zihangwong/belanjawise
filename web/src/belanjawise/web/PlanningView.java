package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

import belanjawise.Category;
import belanjawise.Goal;
import belanjawise.Money;

/**
 * The Planning page (BelanjaWise 2.0): smart budgets (how much is left per day and when a budget runs
 * out at this pace, with limits suggested from the user's own last three months), savings goals (what
 * to put aside each month to reach each one in time) and a what-if calculator. Every number is worked
 * out in Java from the user's records.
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

    /** The whole page body. whatIfCategory is null when the what-if form was not sent. */
    static String page(String lang, UserData d, String whatIfCategory, int whatIfCut) {
        StringBuilder b = new StringBuilder("<h1>").append(esc(t(lang, "Planning"))).append("</h1><p class=\"muted\">")
                .append(esc(t(lang, "Budgets, savings goals and what-if, worked out from your own spending."))).append("</p>");
        b.append(savings(lang, d));
        b.append(budgets(lang, d));
        b.append(goals(lang, d));
        b.append(whatIf(lang, d, whatIfCategory, whatIfCut));
        return b.toString();
    }

    // ----- savings -----

    /** The monthly savings target: what is kept aside before anything is safe to spend, and the form to change it. */
    private static String savings(String lang, UserData d) {
        SafeToSpend s = d.safeToSpend();
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"savings\" aria-labelledby=\"ps-h\"><h2 id=\"ps-h\">")
                .append(esc(t(lang, "Monthly savings"))).append("</h2>");
        if (s.known()) {
            String share = s.income > 0 ? t(lang, "{0}% of your income", s.saving * 100 / s.income) : "";
            b.append("<p class=\"pl-save\"><b>").append(Money.format(s.saving)).append("</b> ").append(esc(t(lang, "a month")))
                    .append(share.isEmpty() ? "" : " <span class=\"muted\">\u00b7 " + esc(share) + "</span>").append("</p>");
        }
        b.append("<p class=\"muted\">").append(esc(t(lang, "Safe to Spend keeps this aside first, every month. Money you put "
                + "into your goals counts towards it."))).append("</p>");
        if (SafeToSpend.SAVE_GOALS.equals(s.savingBasis)) {
            b.append("<p class=\"muted\">").append(esc(t(lang, "Your goals need {0} this month, more than your target of {1}, "
                    + "so that is what is kept aside.", Money.format(s.goalsMonth), Money.format(s.target)))).append("</p>");
        }
        String current = d.savingsTarget >= 0 ? Money.format(d.savingsTarget).substring(2).replace(",", "") : "";
        b.append("<form method=\"post\" action=\"/savings/target\"><label for=\"sv\">").append(esc(t(lang, "Savings target a "
                + "month (RM)"))).append("</label><input id=\"sv\" name=\"target\" inputmode=\"decimal\" value=\"")
                .append(esc(current)).append("\"><p class=\"muted small\">").append(esc(t(lang, "Leave it blank to keep {0}% of "
                + "your income.", SafeToSpend.DEFAULT_PERCENT))).append("</p><button>").append(esc(t(lang, "Save target")))
                .append("</button></form></section>");
        return b.toString();
    }

    // ----- budgets -----

    private static String budgets(String lang, UserData d) {
        SmartBudgets.Line[] lines = SmartBudgets.forBudgets(d);
        YearMonth month = YearMonth.from(d.today);
        long monthPercent = d.today.getDayOfMonth() * 100L / month.lengthOfMonth();
        int daysLeft = month.lengthOfMonth() - d.today.getDayOfMonth() + 1;
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"budgets\" aria-labelledby=\"pb-h\"><h2 id=\"pb-h\">")
                .append(esc(t(lang, "Smart budgets"))).append("</h2>");
        int shown = 0;
        for (int i = 0; i < lines.length; i++) {
            SmartBudgets.Line l = lines[i];
            if (l.limit <= 0) {
                continue;
            }
            shown++;
            b.append("<div class=\"pl-budget\">").append(Viz.meter(lang, I18n.category(lang, l.category), l.used, l.limit,
                    t(lang, "of the budget"), monthPercent, l.forecast, BudgetAlerts.PACE.equals(l.level)))
                    .append("<p class=\"muted small\">");
            if (l.left < 0) {
                b.append(esc(t(lang, "Over by {0}. Anything more in {1} this month adds to it.", Money.format(-l.left),
                        I18n.category(lang, l.category))));
            } else if (l.runOut != null) {
                b.append(esc(t(lang, "At {0} a day it runs out on {1}. To make it last, keep to about {2} a day.",
                        Money.format(l.pace), dayMonth(lang, l.runOut), Money.format(l.perDay))));
            } else {
                b.append(esc(t(lang, "{0} left: about {1} a day for {2} days.", Money.format(l.left), Money.format(l.perDay),
                        daysLeft)));
            }
            if (l.usual > 0) {
                b.append(' ').append(esc(t(lang, "Your usual month: {0}.", Money.format(l.usual))));
            }
            b.append("</p></div>");
        }
        if (shown == 0) {
            b.append("<p class=\"muted\">").append(esc(t(lang, "No budgets yet. Set one below, or take a suggestion from "
                    + "your own spending."))).append("</p>");
        }
        b.append("<form method=\"post\" action=\"/budget\" class=\"pl-form\">").append(Html.hidden("back", "/planning"))
                .append("<label>").append(esc(t(lang, "Category")))
                .append(Html.categorySelect(lang, "category", Category.EXPENSE, null)).append("</label><label>")
                .append(esc(t(lang, "Limit (RM)"))).append("<input name=\"limit\" inputmode=\"decimal\" required></label><button>")
                .append(esc(t(lang, "Save budget"))).append("</button></form><p class=\"muted small\">")
                .append(esc(t(lang, "Enter 0 to remove a budget."))).append("</p>");

        SmartBudgets.Line[] ideas = SmartBudgets.suggestions(d);
        if (ideas.length > 0) {
            b.append("<h3>").append(esc(t(lang, "Suggested from your last 3 months"))).append("</h3><ul class=\"pl-ideas\">");
            for (int i = 0; i < ideas.length && i < 4; i++) {
                SmartBudgets.Line l = ideas[i];
                b.append("<li><span><b>").append(esc(I18n.category(lang, l.category))).append("</b> ")
                        .append(esc(t(lang, "You usually spend {0} a month; {1} so far this month.", Money.format(l.usual),
                                Money.format(l.used)))).append("</span><form method=\"post\" action=\"/budget\">")
                        .append(Html.hidden("back", "/planning")).append(Html.hidden("category", l.category))
                        .append(Html.hidden("limit", Money.format(l.suggested).substring(2).replace(",", "")))
                        .append("<button class=\"secondary\">").append(esc(t(lang, "Set {0}", Money.format(l.suggested))))
                        .append("</button></form></li>");
            }
            b.append("</ul>");
        }
        return b.append("</section>").toString();
    }

    // ----- goals -----

    private static String goals(String lang, UserData d) {
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"goals\" aria-labelledby=\"pg-h\"><h2 id=\"pg-h\">")
                .append(esc(t(lang, "Savings goals"))).append("</h2>");
        String thisMonth = YearMonth.from(d.today).toString();
        long needed = 0;
        for (int i = 0; i < d.goals.length; i++) {
            Goal g = d.goals[i];
            needed += Math.max(0, g.monthlyNeeded(d.today) - g.savedIn(thisMonth));
            b.append("<article class=\"pl-goal\"><div class=\"pl-goal-top\"><h3>").append(esc(g.getName())).append("</h3><span>")
                    .append(Money.format(g.getSavedSen())).append(" / ").append(Money.format(g.getTargetSen())).append("</span></div>")
                    .append("<div class=\"pl-track\" role=\"img\" aria-label=\"").append(esc(t(lang, "{0}% saved", g.percent())))
                    .append("\"><i style=\"width:").append(g.percent()).append("%\"></i></div><p class=\"muted small\">");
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
            b.append("</p><form method=\"post\" action=\"/goals/save\" class=\"pl-row\">").append(Html.hidden("id", "" + g.getId()))
                    .append("<input name=\"amount\" inputmode=\"decimal\" required aria-label=\"").append(esc(t(lang, "Amount (RM)")))
                    .append("\" placeholder=\"").append(esc(t(lang, "Amount (RM)"))).append("\"><button name=\"do\" value=\"add\">")
                    .append(esc(t(lang, "Put aside"))).append("</button><button name=\"do\" value=\"out\" class=\"secondary\">")
                    .append(esc(t(lang, "Take out"))).append("</button></form><form method=\"post\" action=\"/goals/delete\" ")
                    .append("onsubmit=\"return confirm(this.dataset.q)\" data-q=\"").append(esc(t(lang, "Delete this goal?")))
                    .append("\">").append(Html.hidden("id", "" + g.getId())).append("<button class=\"link\">")
                    .append(esc(t(lang, "Delete goal"))).append("</button></form></article>");
        }
        if (d.goals.length == 0) {
            b.append("<p class=\"muted\">").append(esc(t(lang, "No goals yet. A goal with a deadline tells you how much to put "
                    + "aside each month, and Safe to Spend keeps that money out."))).append("</p>");
        } else if (needed > 0) {
            b.append("<p class=\"small\">").append(esc(t(lang, "Safe to Spend keeps {0} out this month for your goals.",
                    Money.format(needed)))).append("</p>");
        }
        if (d.goals.length < belanjawise.GoalStore.MAX_PER_USER) {
            b.append("<h3>").append(esc(t(lang, "New goal"))).append("</h3><form method=\"post\" action=\"/goals/add\" class=\"pl-form\">")
                    .append("<label>").append(esc(t(lang, "Name"))).append("<input name=\"name\" maxlength=\"40\" required placeholder=\"")
                    .append(esc(t(lang, "e.g. Laptop"))).append("\"></label><label>").append(esc(t(lang, "Target (RM)")))
                    .append("<input name=\"target\" inputmode=\"decimal\" required></label><label>")
                    .append(esc(t(lang, "Deadline (optional)"))).append("<input name=\"deadline\" type=\"date\" min=\"")
                    .append(d.today).append("\"></label><button>").append(esc(t(lang, "Add goal"))).append("</button></form>");
        }
        return b.append("</section>").toString();
    }

    // ----- what-if -----

    /** What cutting one category by some percent would save, and what that means for the goals. */
    private static String whatIf(String lang, UserData d, String category, int cut) {
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"whatif\" aria-labelledby=\"pw-h\"><h2 id=\"pw-h\">")
                .append(esc(t(lang, "What if?"))).append("</h2><p class=\"muted small\">")
                .append(esc(t(lang, "See what spending less on one thing would change. Based on your usual month."))).append("</p>")
                .append("<form method=\"get\" action=\"/planning\" class=\"pl-form\"><label>").append(esc(t(lang, "If I spend less on")))
                .append(Html.categorySelect(lang, "wi", Category.EXPENSE, category)).append("</label><label>")
                .append(esc(t(lang, "by"))).append("<select name=\"cut\">");
        for (int i = 0; i < CUTS.length; i++) {
            b.append("<option value=\"").append(CUTS[i]).append('"').append(CUTS[i] == cut ? " selected" : "").append('>')
                    .append(CUTS[i]).append("%</option>");
        }
        b.append("</select></label><button>").append(esc(t(lang, "Show me"))).append("</button></form>");
        if (category != null && Category.isExpenseCategory(category) && isCut(cut)) {
            b.append(whatIfResult(lang, d, category, cut));
        }
        return b.append("</section>").toString();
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
        b.append("<p class=\"pl-big\">").append(esc(t(lang, "About {0} a month", Money.format(monthly)))).append("</p><p>")
                .append(esc(t(lang, "{0} less on {1}: from {2} to {3} a month, {4} a year.", cut + "%", name, Money.format(base),
                        Money.format(base - monthly), Money.format(monthly * 12)))).append("</p><p class=\"muted small\">")
                .append(esc(l.usual > 0 ? t(lang, "{0} is your average {1} month over the last three months.", Money.format(base), name)
                        : t(lang, "{0} is this month's {1} forecast (no earlier months yet).", Money.format(base), name)))
                .append("</p>");
        // what it means for the goals
        String thisMonth = YearMonth.from(d.today).toString();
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
        if (thisMonth.equals(YearMonth.from(d.today).toString()) && d.income > 0) {
            b.append("<p class=\"muted small\">").append(esc(t(lang, "That is {0}% of your monthly income.",
                    Charts.percent(monthly, d.income)))).append("</p>");
        }
        return b.append("</div>").toString();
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

    /** Styles for the Planning page. */
    static final String CSS = """
            .pl-budget{margin:0 0 12px}.pl-budget p{margin:4px 0 0}
            .pl-form{display:grid;gap:10px;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));align-items:end;margin:10px 0 4px}
            .pl-form label{display:grid;gap:4px;font-size:14px}
            .pl-ideas{list-style:none;padding:0;margin:8px 0 0;display:grid;gap:8px}
            .pl-ideas li{display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap}
            .pl-ideas form{margin:0}
            .pl-goal{border-top:1px solid var(--rule);padding:12px 0}
            .pl-goal-top{display:flex;justify-content:space-between;gap:10px;align-items:baseline}
            .pl-goal-top h3{margin:0}.pl-goal-top span{font-variant-numeric:tabular-nums;font-weight:700}
            .pl-track{height:10px;border-radius:5px;background:var(--rule);overflow:hidden;margin:8px 0 4px}
            .pl-track i{display:block;height:100%;background:var(--good);border-radius:5px}
            .pl-row{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin:6px 0}
            .pl-row input{max-width:160px}
            .pl-result{border-left:3px solid var(--link);padding:4px 0 4px 14px;margin-top:12px}
            .pl-big{font-size:26px;font-weight:800;margin:0}
            """;
}
