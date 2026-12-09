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

    /** The weekly review card: the two weeks side by side, what moved, the week's facts and the download. */
    static String weekly(String lang, WeeklyReview w) {
        StringBuilder b = new StringBuilder("<div class=\"card wk\"><h2>").append(esc(t(lang, "Weekly review")))
                .append(" <span class=\"muted\">").append(esc(day(lang, w.from))).append(" – ").append(esc(day(lang, w.to)))
                .append("</span></h2>");
        long max = Math.max(1, Math.max(w.spent, w.lastWeek));
        b.append("<div class=\"wk-bars\" role=\"img\" aria-label=\"").append(esc(t(lang, "This week") + " " + Money.format(w.spent)
                + ", " + t(lang, "week before") + " " + Money.format(w.lastWeek))).append("\">")
                .append(bar(t(lang, "This week"), w.spent, max, "now")).append(bar(t(lang, "Week before"), w.lastWeek, max, "then"))
                .append("</div>");
        int[] movers = w.movers();
        if (movers.length > 0) {
            b.append("<h3>").append(esc(t(lang, "What moved"))).append("</h3><ul class=\"wk-moves\">");
            for (int i = 0; i < movers.length && i < 4; i++) {
                int c = movers[i];
                long diff = w.byCategory[c] - w.lastByCategory[c];
                b.append("<li><span>").append(esc(I18n.category(lang, Category.EXPENSE[c]))).append("</span><span class=\"muted\">")
                        .append(Money.format(w.lastByCategory[c])).append(" → ").append(Money.format(w.byCategory[c]))
                        .append("</span><b class=\"").append(diff > 0 ? "up" : "down").append("\">").append(diff > 0 ? "+" : "−")
                        .append(Money.format(Math.abs(diff))).append("</b></li>");
            }
            b.append("</ul>");
        }
        b.append("<dl class=\"wk-facts\"><div><dt>").append(esc(t(lang, "Payments"))).append("</dt><dd>").append(w.payments)
                .append("</dd></div><div><dt>").append(esc(t(lang, "Days without spending"))).append("</dt><dd>").append(w.noSpendDays)
                .append(" / 7</dd></div><div><dt>").append(esc(t(lang, "Received"))).append("</dt><dd>").append(Money.format(w.received))
                .append("</dd></div>");
        if (w.biggest != null) {
            b.append("<div><dt>").append(esc(t(lang, "Biggest payment"))).append("</dt><dd>").append(Money.format(w.biggest.getAmountSen()))
                    .append(" <small>").append(esc(w.biggest.getDescription())).append("</small></dd></div>");
        }
        b.append("</dl><a class=\"button secondary\" href=\"/insights/week.txt\" download>")
                .append(esc(t(lang, "Download this review (.txt)"))).append("</a></div>");
        return b.toString();
    }

    private static String bar(String label, long sen, long max, String kind) {
        long pct = sen * 100 / max;
        return "<div class=\"wk-row\"><span>" + esc(label) + "</span><i class=\"" + kind + "\" style=\"width:" + Math.max(1, pct)
                + "%\"></i><b>" + Money.format(sen) + "</b></div>";
    }

    /** The financial memory card: facts from the user's own records, each with its date and amount. */
    static String memory(String lang, Memory m) {
        StringBuilder b = new StringBuilder("<div class=\"card mem\"><h2>").append(esc(t(lang, "Financial memory")))
                .append("</h2><p class=\"muted small\">").append(esc(t(lang, "Remembered from your own records."))).append("</p><ul>");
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
        return b.append("</ul></div>").toString();
    }

    private static String fact(String label, String text) {
        return "<li><span>" + esc(label) + "</span><b>" + esc(text) + "</b></li>";
    }

    /** Styles for the weekly review and the memory card. */
    static final String CSS = """
            .wk-bars{display:grid;gap:6px;margin:0 0 12px}
            .wk-row{display:grid;grid-template-columns:7.5em 1fr auto;gap:10px;align-items:center;font-size:14px}
            .wk-row i{display:block;height:12px;border-radius:6px}
            .wk-row i.now{background:var(--link)}.wk-row i.then{background:var(--rule)}
            .wk-row b{font-variant-numeric:tabular-nums}
            .wk-moves{list-style:none;padding:0;margin:6px 0 12px;display:grid;gap:6px}
            .wk-moves li{display:grid;grid-template-columns:1fr auto auto;gap:12px;align-items:baseline;font-size:14px}
            .wk-moves b{font-variant-numeric:tabular-nums}.wk-moves b.up{color:var(--bad)}.wk-moves b.down{color:var(--good)}
            .wk-facts{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px;margin:0 0 12px}
            .wk-facts div{border-top:1px solid var(--rule);padding-top:6px}
            .wk-facts dt{font-size:12px;color:var(--muted)}.wk-facts dd{margin:2px 0 0;font-weight:700}
            .wk-facts small{display:block;font-weight:400;color:var(--muted)}
            .mem ul{list-style:none;padding:0;margin:0;display:grid;gap:8px}
            .mem li{display:grid;grid-template-columns:minmax(9em,14em) 1fr;gap:12px;border-top:1px solid var(--rule);padding-top:8px}
            .mem li span{color:var(--muted);font-size:14px}
            @media (max-width:560px){.mem li{grid-template-columns:1fr;gap:2px}}
            """;
}
