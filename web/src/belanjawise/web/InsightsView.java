package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.Money;

/**
 * HTML for the Insights page's weekly review and financial memory. The numbers come from WeeklyReview
 * and Memory.
 */
final class InsightsView {

    private InsightsView() {
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    private static String day(String lang, LocalDate d) {
        return I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
    }

    /** The weekly review card: the two weeks side by side, what moved, and the download. */
    static String weekly(String lang, WeeklyReview w) {
        return weekly(lang, w, "");
    }

    /** The weekly review card with extra classes (its place on the grid). */
    static String weekly(String lang, WeeklyReview w, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card wk ").append(cls).append("\" id=\"c-week\" aria-labelledby=\"wk-h\">")
                .append("<div class=\"card-h\"><h2 id=\"wk-h\">").append(esc(t(lang, "Weekly review"))).append("</h2><span class=\"chip\">")
                .append(esc(day(lang, w.from))).append(" \u2013 ").append(esc(day(lang, w.to))).append("</span></div>")
                .append("<p class=\"lead-line\">").append(esc(w.verdict(lang))).append("</p>");
        long max = Math.max(1, Math.max(w.spent, w.lastWeek));
        b.append("<div class=\"wk-bars\" role=\"img\" aria-label=\"").append(esc(t(lang, "This week") + " " + Money.format(w.spent)
                + ", " + t(lang, "week before") + " " + Money.format(w.lastWeek))).append("\">")
                .append(bar(t(lang, "This week"), w.spent, max, "now")).append(bar(t(lang, "Week before"), w.lastWeek, max, "then"))
                .append("</div>");
        int[] movers = w.movers();
        if (movers.length > 0) {
            b.append("<h3 class=\"sub-k\">").append(esc(t(lang, "What moved"))).append("</h3><ul class=\"wk-moves\">");
            for (int i = 0; i < movers.length && i < 4; i++) {
                int c = movers[i];
                long diff = w.byCategory[c] - w.lastByCategory[c];
                b.append("<li><span><i class=\"k").append(c + 1).append("\"></i>").append(esc(I18n.category(lang, Category.EXPENSE[c])))
                        .append("</span><span class=\"muted\">").append(Money.format(w.lastByCategory[c])).append(" \u2192 ")
                        .append(Money.format(w.byCategory[c])).append("</span><b class=\"").append(diff > 0 ? "up" : "down").append("\">")
                        .append(diff > 0 ? "+" : "\u2212").append(Money.format(Math.abs(diff))).append("</b></li>");
            }
            b.append("</ul>");
        }
        b.append("<a class=\"button secondary wk-dl\" href=\"/insights/week.txt\" download>").append(Ui.icon("download"))
                .append(esc(t(lang, "Download this review (.txt)"))).append("</a></section>");
        return b.toString();
    }

    private static String bar(String label, long sen, long max, String kind) {
        long pct = sen * 100 / max;
        return "<div class=\"wk-row\"><span>" + esc(label) + "</span><span class=\"wk-track\"><i class=\"" + kind
                + "\" style=\"width:" + Math.max(1, pct) + "%\" data-tip=\"" + esc(label + ": " + Money.format(sen)) + "\"></i></span><b>"
                + Money.format(sen) + "</b></div>";
    }

    /** The financial memory card: facts from the user's own records, each with its date and amount. */
    static String memory(String lang, Memory m) {
        return memory(lang, m, "");
    }

    /** The financial memory card with extra classes (its place on the grid). */
    static String memory(String lang, Memory m, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card mem ").append(cls).append("\" id=\"c-memory\" aria-labelledby=\"mem-h\">")
                .append("<div class=\"card-h\"><h2 id=\"mem-h\">").append(esc(t(lang, "Financial memory"))).append("</h2>")
                .append(Ui.icon("calendar")).append("</div><p class=\"lead-line\">").append(esc(m.averageMonths == 0
                        ? t(lang, "Your records so far.") : t(lang, "Your usual month: {0}.", Money.format(m.averageMonth))))
                .append("</p><ul>");
        int facts = 0;
        if (m.sameDayLastYear >= 0) {
            b.append(fact(t(lang, "This time last year"), t(lang, "{0} by this day, against {1} now.",
                    Money.format(m.sameDayLastYear), Money.format(m.thisMonthSoFar))));
            facts++;
        }
        if (m.averageMonths > 0) {
            b.append(fact(t(lang, "Your usual month"), m.averageMonths == 1 ? t(lang, "{0} (1 month of records).",
                    Money.format(m.averageMonth)) : t(lang, "{0} (average of {1} months).", Money.format(m.averageMonth),
                    m.averageMonths)));
            facts++;
        }
        if (m.highestMonth != null && m.monthsKnown >= 2) {
            b.append(fact(t(lang, "Most expensive month"), I18n.monthName(lang, m.highestMonth) + ": " + Money.format(m.highestTotal)));
            b.append(fact(t(lang, "Least expensive month"), I18n.monthName(lang, m.lowestMonth) + ": " + Money.format(m.lowestTotal)));
            facts += 2;
        }
        if (m.biggest != null) {
            LocalDate when = LocalDate.parse(m.biggest.getDate());
            b.append(fact(t(lang, "Biggest payment"), Money.format(m.biggest.getAmountSen()) + " · " + m.biggest.getDescription()
                    + " · " + day(lang, when) + " " + when.getYear()));
            facts++;
        }
        if (m.topShop != null) {
            b.append(fact(t(lang, "Paid most often (90 days)"), t(lang, "{0}: {1} times, {2} in total.", m.topShop, m.topShopCount,
                    Money.format(m.topShopTotal))));
            facts++;
        }
        if (m.longestNoSpend >= 2) {
            b.append(fact(t(lang, "Longest break from spending (90 days)"), t(lang, "{0} days in a row, until {1}.",
                    m.longestNoSpend, day(lang, m.noSpendEnd))));
            facts++;
        }
        if (facts == 0) {
            b.append("<li class=\"muted\">").append(esc(t(lang, "Not much to remember yet: facts appear as your records grow.")))
                    .append("</li>");
        }
        return b.append("</ul><p class=\"hint\">").append(esc(t(lang, "Remembered from your own records."))).append("</p></section>")
                .toString();
    }

    private static String fact(String label, String text) {
        return "<li><span>" + esc(label) + "</span><b>" + esc(text) + "</b></li>";
    }

    /** Styles for the Insights page. */
    static final String CSS = """
            .sub-k{margin:16px 0 6px;font-size:12px;font-weight:650;letter-spacing:.06em;text-transform:uppercase;color:var(--muted)}
            .wk-bars{display:grid;gap:10px;margin:0 0 6px}
            .wk-row{display:grid;grid-template-columns:7.5em minmax(0,1fr) auto;gap:12px;align-items:center;font-size:14px}
            .wk-track{height:12px;border-radius:6px;background:var(--surface-3);overflow:hidden}
            .wk-track i{display:block;height:100%;border-radius:6px;cursor:crosshair}
            .wk-track i.now{background:var(--bar-hi)}.wk-track i.then{background:var(--bar)}
            .wk-row b{font-variant-numeric:tabular-nums;font-weight:650}
            .wk-moves{list-style:none;padding:0;margin:0 0 14px;display:grid}
            .wk-moves li{display:grid;grid-template-columns:minmax(0,1fr) auto auto;gap:12px;align-items:baseline;font-size:14px;padding:8px 0;
            border-top:1px solid var(--line)}
            .wk-moves li:first-child{border-top:0}
            .wk-moves li>span:first-child{display:flex;align-items:center;gap:8px}
            .wk-moves i{flex:none;width:10px;height:10px;border-radius:3px;background:var(--k)}
            .wk-moves b{font-variant-numeric:tabular-nums;font-weight:650}.wk-moves b.up{color:var(--risk)}.wk-moves b.down{color:var(--good)}
            .wk-dl .gi{width:18px;height:18px}
            @media (max-width:560px){.wk-moves li{grid-template-columns:minmax(0,1fr) auto;row-gap:2px}
            .wk-moves li>span.muted{grid-column:1/-1;grid-row:2;font-size:13px;padding-left:18px}.wk-moves li>b{grid-column:2;grid-row:1}}
            .mem ul{list-style:none;padding:0;margin:0;display:grid}
            .mem li{display:grid;grid-template-columns:minmax(8em,13em) minmax(0,1fr);gap:12px;border-top:1px solid var(--line);padding:10px 0}
            .mem li:first-child{border-top:0;padding-top:0}
            .mem li span{color:var(--muted);font-size:13.5px}.mem li b{font-weight:600;font-size:14px}
            @media (max-width:560px){.mem li{grid-template-columns:1fr;gap:2px}}
            .ai-card .tips li{background:var(--surface-2)}
            .ai-src{margin:12px 0 0;font-size:12.5px;color:var(--muted)}
            .lazy{display:grid;gap:4px}
            .rep-card .actions{margin-top:14px}
            .rep-mini{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;margin:4px 0 0}
            .rep-mini div{border-top:1px solid var(--line);padding-top:8px}
            .rep-mini dt{font-size:12px;color:var(--muted)}.rep-mini dd{margin:2px 0 0;font-weight:700;font-variant-numeric:tabular-nums}
            """;
}
