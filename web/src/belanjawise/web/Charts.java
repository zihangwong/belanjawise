package belanjawise.web;

import belanjawise.Category;
import belanjawise.Money;

/**
 * Charts drawn on the server as inline SVG, so the pages need no JavaScript library. Every mark
 * has a title (hover tooltip). Colors come from CSS variables set in Html (light and dark mode):
 * --c1..--c7 are the categorical slots in a fixed order, one per expense category.
 */
public final class Charts {

    private Charts() {
    }

    /** The color variable for an expense category: fixed per category, never by rank. */
    public static String categoryColor(String code) {
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            if (Category.EXPENSE[i].equals(code)) {
                return "var(--c" + (i + 1) + ")";
            }
        }
        return "var(--muted)";
    }

    /**
     * Spending per day of the month as vertical bars, today's bar in full color, with a dashed line
     * at the average per day.
     *
     * @param lang       I18n language for the labels
     * @param days       amount per day, index 0 = the 1st
     * @param todayIndex index of today (days after it are drawn as faint outlines at the average)
     * @param month      month number 1-12, used in the tooltips
     */
    public static String dailyBars(String lang, long[] days, int todayIndex, long averagePerDay, int month) {
        int n = days.length;
        int slot = 24;
        int barWidth = 14;
        int top = 18;
        int plot = 170;
        int width = n * slot;
        int height = top + plot + 24;
        long max = averagePerDay;
        for (int i = 0; i < n; i++) {
            max = Math.max(max, days[i]);
        }
        StringBuilder svg = new StringBuilder();
        svg.append("<svg class=\"chart daily\" viewBox=\"0 0 ").append(width).append(' ').append(height)
                .append("\" role=\"img\" aria-label=\"").append(Html.esc(I18n.t(lang, "Spending per day"))).append("\">");
        int base = top + plot;
        svg.append("<line class=\"axis\" x1=\"0\" x2=\"").append(width).append("\" y1=\"").append(base)
                .append("\" y2=\"").append(base).append("\"/>");
        for (int i = 0; i < n && i <= todayIndex; i++) {
            if (days[i] <= 0 || max <= 0) {
                continue;
            }
            int h = (int) Math.max(2, days[i] * plot / max);
            int x = i * slot + (slot - barWidth) / 2;
            svg.append("<path class=\"").append(i == todayIndex ? "mark today" : "mark").append("\" style=\"--i:").append(frac(i, n)).append("\" d=\"")
                    .append(roundedTop(x, base - h, barWidth, h, 3)).append("\"><title>")
                    .append(Html.esc(I18n.dayMonth(lang, month, i + 1))).append(": ").append(Money.format(days[i]))
                    .append("</title></path>");
        }
        // the rest of the month printed faintly ahead at the average pace: the forecast before it lands
        if (averagePerDay > 0 && max > 0) {
            int h = (int) Math.max(2, averagePerDay * plot / max);
            for (int i = todayIndex + 1; i < n; i++) {
                int x = i * slot + (slot - barWidth) / 2;
                svg.append("<path class=\"mark ahead\" style=\"--i:").append(frac(i, n)).append("\" d=\"").append(roundedTop(x, base - h, barWidth, h, 3))
                        .append("\"><title>").append(Html.esc(I18n.dayMonth(lang, month, i + 1))).append(": ")
                        .append(Html.esc(I18n.t(lang, "about {0} at your current pace", Money.format(averagePerDay))))
                        .append("</title></path>");
            }
        }
        if (averagePerDay > 0 && max > 0) {
            int y = (int) (base - averagePerDay * plot / max);
            svg.append("<line class=\"avg\" x1=\"0\" x2=\"").append(width).append("\" y1=\"").append(y)
                    .append("\" y2=\"").append(y).append("\"><title>")
                    .append(Html.esc(I18n.t(lang, "{0} a day on average", Money.format(averagePerDay))))
                    .append("</title></line><text class=\"lbl\" x=\"").append(width - 2).append("\" y=\"").append(y - 4)
                    .append("\" text-anchor=\"end\">").append(Html.esc(I18n.t(lang, "avg {0}/day", Money.format(averagePerDay))))
                    .append("</text>");
        }
        for (int i = 0; i < n; i++) {
            int day = i + 1;
            if (day == 1 || day % 5 == 0 || i == todayIndex) {
                svg.append("<text class=\"lbl").append(i == todayIndex ? " strong" : "").append("\" x=\"")
                        .append(i * slot + slot / 2).append("\" y=\"").append(height - 6)
                        .append("\" text-anchor=\"middle\">").append(day).append("</text>");
            }
        }
        return svg.append("</svg>").toString();
    }

    /**
     * Weekly totals as vertical bars, oldest on the left; the last bar is this week so far and is
     * drawn in full color. Only this week and last week get value labels.
     */
    public static String weeklyBars(String lang, long[] totals, String[] labels) {
        int n = totals.length;
        int slot = 92;
        int barWidth = 40;
        int top = 22;
        int plot = 120;
        int width = n * slot;
        int height = top + plot + 26;
        long max = 0;
        for (int i = 0; i < n; i++) {
            max = Math.max(max, totals[i]);
        }
        int base = top + plot;
        StringBuilder svg = new StringBuilder();
        svg.append("<svg class=\"chart weekly\" viewBox=\"0 0 ").append(width).append(' ').append(height)
                .append("\" role=\"img\" aria-label=\"").append(Html.esc(I18n.t(lang, "Week by week"))).append("\">");
        svg.append("<line class=\"axis\" x1=\"0\" x2=\"").append(width).append("\" y1=\"").append(base)
                .append("\" y2=\"").append(base).append("\"/>");
        for (int i = 0; i < n; i++) {
            int x = i * slot + (slot - barWidth) / 2;
            boolean current = i == n - 1;
            if (totals[i] > 0 && max > 0) {
                int h = (int) Math.max(2, totals[i] * plot / max);
                svg.append("<path class=\"").append(current ? "mark today" : "mark").append("\" style=\"--i:").append(frac(i, n)).append("\" d=\"")
                        .append(roundedTop(x, base - h, barWidth, h, 4)).append("\"><title>")
                        .append(Html.esc(I18n.t(lang, current ? "Week of {0} (so far)" : "Week of {0}", labels[i])))
                        .append(": ").append(Money.format(totals[i])).append("</title></path>");
                if (i >= n - 2) {
                    svg.append("<text class=\"lbl strong\" x=\"").append(x + barWidth / 2).append("\" y=\"")
                            .append(base - h - 6).append("\" text-anchor=\"middle\">").append(Money.format(totals[i]))
                            .append("</text>");
                }
            }
            svg.append("<text class=\"lbl").append(current ? " strong" : "").append("\" x=\"").append(x + barWidth / 2)
                    .append("\" y=\"").append(height - 6).append("\" text-anchor=\"middle\">")
                    .append(Html.esc(current ? I18n.t(lang, "This week") : labels[i])).append("</text>");
        }
        return svg.append("</svg>").toString();
    }

    /**
     * A donut of spending per expense category (Category.EXPENSE order) with the total in the
     * middle, plus a legend table with amount and share, so identity never rests on color alone.
     */
    public static String categoryDonut(String lang, long[] perCategory) {
        long total = 0;
        for (int i = 0; i < perCategory.length; i++) {
            total += perCategory[i];
        }
        double r = 70;
        double circumference = 2 * Math.PI * r;
        StringBuilder svg = new StringBuilder();
        svg.append("<div class=\"donut-wrap\"><svg class=\"donut\" viewBox=\"0 0 200 200\" role=\"img\" ")
                .append("aria-label=\"").append(Html.esc(I18n.t(lang, "Where the money went"))).append("\"><circle class=\"track\" cx=\"100\" cy=\"100\" r=\"70\"/>");
        double offset = 0;
        int segments = 0;
        for (int i = 0; i < perCategory.length; i++) {
            if (perCategory[i] > 0) {
                segments++;
            }
        }
        double gap = segments > 1 ? 2 : 0;
        for (int i = 0; i < perCategory.length && total > 0; i++) {
            if (perCategory[i] <= 0) {
                continue;
            }
            double length = perCategory[i] * circumference / total;
            double drawn = Math.max(0.5, length - gap);
            svg.append("<circle class=\"seg\" data-i=\"").append(i).append("\" cx=\"100\" cy=\"100\" r=\"70\" stroke=\"")
                    .append(categoryColor(Category.EXPENSE[i])).append("\" stroke-dasharray=\"")
                    .append(fmt(drawn)).append(' ').append(fmt(circumference - drawn)).append("\" stroke-dashoffset=\"")
                    .append(fmt(-offset)).append("\" transform=\"rotate(-90 100 100)\"><title>")
                    .append(Html.esc(I18n.category(lang, Category.EXPENSE[i]))).append(": ").append(Money.format(perCategory[i]))
                    .append(" (").append(percent(perCategory[i], total)).append("%)</title></circle>");
            offset += length;
        }
        // a cover that the scroll sweeps away, so the ring is drawn round as it comes into view
        svg.append("<circle class=\"sweep\" cx=\"100\" cy=\"100\" r=\"70\" pathLength=\"1\" transform=\"rotate(-90 100 100)\"/>");
        svg.append("<text class=\"donut-total\" x=\"100\" y=\"98\" text-anchor=\"middle\">").append(Money.format(total))
                .append("</text><text class=\"lbl\" x=\"100\" y=\"120\" text-anchor=\"middle\">")
                .append(Html.esc(I18n.t(lang, "spent"))).append("</text></svg>");

        svg.append("<table class=\"legend\"><thead><tr><th>").append(Html.esc(I18n.t(lang, "Category")))
                .append("</th><th class=\"num\">").append(Html.esc(I18n.t(lang, "Amount")))
                .append("</th><th class=\"num\">").append(Html.esc(I18n.t(lang, "Share"))).append("</th></tr></thead><tbody>");
        for (int i = 0; i < perCategory.length; i++) {
            if (perCategory[i] <= 0) {
                continue;
            }
            svg.append("<tr data-i=\"").append(i).append("\"><td><span class=\"swatch\" style=\"background:").append(categoryColor(Category.EXPENSE[i]))
                    .append("\"></span>").append(Html.esc(I18n.category(lang, Category.EXPENSE[i]))).append("</td><td class=\"num\">")
                    .append(Money.format(perCategory[i])).append("</td><td class=\"num\">")
                    .append(percent(perCategory[i], total)).append("%</td></tr>");
        }
        return svg.append("</tbody></table></div>").toString();
    }

    /** A horizontal bar row: label, bar scaled to max, value text. */
    public static String barRow(String label, String sublabel, long value, long max) {
        long width = max <= 0 ? 0 : Math.max(1, value * 100 / max);
        return "<div class=\"hbar\"><div class=\"hbar-head\"><span>" + Html.esc(label) + "</span><span class=\"num\">"
                + Money.format(value) + "</span></div><div class=\"hbar-track\"><div class=\"hbar-fill\" style=\"width:"
                + width + "%\" title=\"" + Html.esc(label) + ": " + Money.format(value) + "\"></div></div>"
                + (sublabel == null ? "" : "<div class=\"muted small\">" + Html.esc(sublabel) + "</div>") + "</div>";
    }

    /** i / n with three decimals, the order of a bar along its chart (used to stagger it). */
    private static String frac(int i, int n) {
        return String.format(java.util.Locale.ROOT, "%.3f", n <= 1 ? 0 : (double) i / (n - 1));
    }

    /** part as a rounded whole percentage of total. */
    public static long percent(long part, long total) {
        return total <= 0 ? 0 : (part * 100 + total / 2) / total;
    }

    /** A bar path with rounded top corners and a square base, anchored to the baseline. */
    private static String roundedTop(int x, int y, int w, int h, int r) {
        int rr = Math.min(r, Math.min(w / 2, h));
        return "M" + x + "," + (y + h) + " V" + (y + rr) + " Q" + x + "," + y + " " + (x + rr) + "," + y
                + " H" + (x + w - rr) + " Q" + (x + w) + "," + y + " " + (x + w) + "," + (y + rr)
                + " V" + (y + h) + " Z";
    }

    private static String fmt(double d) {
        return String.valueOf(Math.round(d * 100) / 100.0);
    }
}
