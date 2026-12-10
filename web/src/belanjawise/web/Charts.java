package belanjawise.web;

import belanjawise.Category;
import belanjawise.Money;

/**
 * The charts, drawn on the server so the pages need no JavaScript library: bars per day, a donut of
 * the categories, small sparklines for the number tiles and the interactive striped trend. Geometry
 * is in percent, so every chart fits its card on a phone or a wide screen without scrolling, and the
 * labels stay real text. Every mark has a tooltip (data-tip) with its exact value, and every chart a
 * sentence for screen readers. Colours come from the theme tokens in Ui: --c1..--c7 are the
 * categorical slots (fixed order, one per expense category, checked for colour-blind separation in
 * both themes), --spark and --bar-hi the data accent, --bar the quiet bars.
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
     * Spending per day of the month as bars; today's bar in the accent, the days ahead as faint
     * outlines at the average pace, and a dashed line at the average per day.
     *
     * @param lang       I18n language for the labels
     * @param days       amount per day, index 0 = the 1st
     * @param todayIndex index of today (days after it are drawn at the average)
     * @param month      month number 1-12, used in the tooltips
     */
    public static String dailyBars(String lang, long[] days, int todayIndex, long averagePerDay, int month) {
        int n = days.length;
        long max = averagePerDay;
        for (int i = 0; i < n; i++) {
            max = Math.max(max, days[i]);
        }
        max = nice(max);
        StringBuilder b = new StringBuilder("<div class=\"days\" role=\"img\" aria-label=\"")
                .append(Html.esc(I18n.t(lang, "Spending per day") + ". " + I18n.t(lang, "{0} a day on average",
                        Money.format(averagePerDay)))).append("\"><div class=\"days-plot\" style=\"--n:").append(n).append("\">");
        if (averagePerDay > 0 && max > 0) {
            b.append("<span class=\"days-avg\" style=\"bottom:").append(pct(averagePerDay, max)).append("\"><em>")
                    .append(Html.esc(I18n.t(lang, "avg {0}/day", Money.format(averagePerDay)))).append("</em></span>");
        }
        for (int i = 0; i < n; i++) {
            String day = I18n.dayMonth(lang, month, i + 1);
            if (i <= todayIndex) {
                String tip = day + ": " + Money.format(days[i]);
                b.append("<span class=\"dcol").append(i == todayIndex ? " hi" : "").append("\" data-tip=\"").append(Html.esc(tip))
                        .append("\"><i style=\"height:").append(days[i] <= 0 || max <= 0 ? "0" : pct(Math.max(days[i], max / 90), max))
                        .append("\"></i></span>");
            } else {
                String tip = day + ": " + I18n.t(lang, "about {0} at your current pace", Money.format(averagePerDay));
                b.append("<span class=\"dcol ahead\" data-tip=\"").append(Html.esc(tip)).append("\"><i style=\"height:")
                        .append(averagePerDay <= 0 || max <= 0 ? "0" : pct(averagePerDay, max)).append("\"></i></span>");
            }
        }
        b.append("</div><div class=\"days-x\" style=\"--n:").append(n).append("\">");
        for (int i = 0; i < n; i++) {
            int day = i + 1;
            boolean show = day == 1 || day % 5 == 0 || i == todayIndex;
            if (i != todayIndex && Math.abs(i - todayIndex) <= 1 && day != 1) {
                show = false; // keep today's label clear of its neighbours
            }
            b.append("<span").append(i == todayIndex ? " class=\"hi\"" : "").append('>').append(show ? String.valueOf(day) : "")
                    .append("</span>");
        }
        return b.append("</div></div>").toString();
    }

    /**
     * Small bars for a number tile: each day so far, today in the accent, with an optional dashed
     * line (for example the daily allowance).
     *
     * @param upto  how many days have happened (bars after it are left out)
     * @param line  the value of the dashed line, or 0 for none
     */
    static String miniBars(String lang, long[] days, int upto, long line, String aria) {
        long max = line;
        for (int i = 0; i < upto && i < days.length; i++) {
            max = Math.max(max, days[i]);
        }
        StringBuilder b = new StringBuilder("<div class=\"mini-bars\" role=\"img\" aria-label=\"").append(Html.esc(aria))
                .append("\" style=\"--n:").append(Math.max(days.length, 1)).append("\">");
        if (line > 0 && max > 0) {
            b.append("<span class=\"mb-line\" style=\"bottom:").append(pct(line, max)).append("\"></span>");
        }
        for (int i = 0; i < days.length; i++) {
            if (i >= upto) {
                b.append("<i class=\"later\"></i>");
                continue;
            }
            b.append("<i").append(i == upto - 1 ? " class=\"hi\"" : "").append(" style=\"height:")
                    .append(days[i] <= 0 || max <= 0 ? "0" : pct(Math.max(days[i], max / 30), max)).append("\"></i>");
        }
        return b.append("</div>").toString();
    }

    /**
     * A small striped area with a line, for a number tile: the shape of values over time, the last
     * point marked. No axes; the tile's text gives the numbers.
     */
    static String spark(long[] values, String aria) {
        if (values == null || values.length < 2) {
            return "";
        }
        long min = values[0];
        long max = values[0];
        for (int i = 1; i < values.length; i++) {
            min = Math.min(min, values[i]);
            max = Math.max(max, values[i]);
        }
        long span = max - min;
        if (span == 0) {
            span = Math.max(1, Math.abs(max) / 10 + 1);
            min -= span / 2;
        }
        double[] x = new double[values.length];
        double[] y = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            x[i] = 100.0 * i / (values.length - 1);
            y[i] = 8 + 84 * (1 - (double) (values[i] - min) / span);
        }
        return "<div class=\"spark\" role=\"img\" aria-label=\"" + Html.esc(aria) + "\">" + area(x, y) + line(x, y, "sp-ln")
                + "<i class=\"sp-dot\" style=\"left:" + fmt(x[x.length - 1]) + "%;top:" + fmt(y[y.length - 1]) + "%\"></i></div>";
    }

    /**
     * The interactive trend: a striped area under a line (main), an optional dashed line to compare
     * with (comp), three labelled gridlines and one hover target per slot showing tips[i]. Values are
     * placed on a scale from 0 to a round number above the largest value.
     *
     * @param main  values for the first main.length slots (for example the days so far)
     * @param comp  values to compare with, or null
     * @param slots how many positions the x axis has (for example the days in the month)
     * @param axis  labels under the chart, spread from the first slot to the last
     */
    static String trend(String aria, long[] main, long[] comp, int slots, String[] tips, String[] axis) {
        return trend(aria, main, comp, slots, tips, axis, true);
    }

    /**
     * The trend, on a scale from 0 (zeroBase, for amounts that add up such as spending) or from just
     * below the lowest value to just above the highest (for a level such as a balance, where the
     * change is the point and the line is not read as a length).
     */
    static String trend(String aria, long[] main, long[] comp, int slots, String[] tips, String[] axis, boolean zeroBase) {
        long max = Long.MIN_VALUE;
        long min = Long.MAX_VALUE;
        for (int i = 0; i < main.length; i++) {
            max = Math.max(max, main[i]);
            min = Math.min(min, main[i]);
        }
        if (comp != null) {
            for (int i = 0; i < comp.length; i++) {
                max = Math.max(max, comp[i]);
                min = Math.min(min, comp[i]);
            }
        }
        long low;
        long high;
        if (zeroBase || min == Long.MAX_VALUE) {
            low = 0;
            high = nice(Math.max(max == Long.MIN_VALUE ? 0 : max, 100));
        } else {
            long pad = Math.max(100, (max - min) / 6);
            high = max + pad;
            low = min - pad;
            if (min >= 0 && low < 0) {
                low = 0;
            }
        }
        long span = Math.max(1, high - low);
        int n = Math.max(2, slots);
        StringBuilder b = new StringBuilder("<figure class=\"trend\" role=\"img\" aria-label=\"").append(Html.esc(aria))
                .append("\"><div class=\"tr-plot\">");
        for (int g = 2; g >= 0; g--) {
            long v = low + span * g / 2;
            b.append("<span class=\"tr-g\" style=\"top:").append(fmt(100.0 * (2 - g) / 2)).append("%\"><em>")
                    .append(Html.esc(short1(v))).append("</em></span>");
        }
        double[] cx = null;
        double[] cy = null;
        if (comp != null && comp.length >= 2) {
            cx = new double[comp.length];
            cy = new double[comp.length];
            for (int i = 0; i < comp.length; i++) {
                cx[i] = 100.0 * i / (n - 1);
                cy[i] = clamp(100.0 * (1 - (double) (comp[i] - low) / span));
            }
        }
        double[] x = new double[main.length];
        double[] y = new double[main.length];
        for (int i = 0; i < main.length; i++) {
            x[i] = 100.0 * i / (n - 1);
            y[i] = clamp(100.0 * (1 - (double) (main[i] - low) / span));
        }
        if (main.length >= 2) {
            b.append(area(x, y));
        }
        b.append("<svg viewBox=\"0 0 1000 1000\" preserveAspectRatio=\"none\" aria-hidden=\"true\">");
        if (cx != null) {
            b.append("<path class=\"tr-cmp\" d=\"").append(path(cx, cy)).append("\"/>");
        }
        if (main.length >= 2) {
            b.append("<path class=\"tr-ln\" d=\"").append(path(x, y)).append("\"/>");
        }
        double w = 1000.0 / n;
        for (int i = 0; i < n; i++) {
            String tip = tips != null && i < tips.length ? tips[i] : null;
            if (tip == null) {
                continue;
            }
            double px = 100.0 * i / (n - 1);
            double py = i < main.length ? y[i] : cy != null && i < cy.length ? cy[i] : 100;
            b.append("<rect class=\"hit\" x=\"").append(fmt(Math.max(0, px * 10 - w / 2))).append("\" y=\"0\" width=\"").append(fmt(w))
                    .append("\" height=\"1000\" data-px=\"").append(fmt(px)).append("\" data-py=\"").append(fmt(py))
                    .append("\" data-tip=\"").append(Html.esc(tip)).append("\"/>");
        }
        b.append("</svg><i class=\"xh\"></i><i class=\"xd\"></i>");
        if (main.length >= 1) {
            b.append("<i class=\"tr-now\" style=\"left:").append(fmt(x[main.length - 1])).append("%;top:")
                    .append(fmt(y[main.length - 1])).append("%\"></i>");
        }
        b.append("</div><figcaption class=\"tr-x\">");
        for (int i = 0; i < axis.length; i++) {
            b.append("<span>").append(Html.esc(axis[i])).append("</span>");
        }
        return b.append("</figcaption></figure>").toString();
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(100, v));
    }

    /**
     * A donut of parts of one whole (for example balances per account) with the total in the
     * middle and a table naming every part with its amount and share. Parts at or below zero are
     * listed but not drawn.
     *
     * @param colors one CSS colour per part (its identity colour)
     */
    static String donut(String lang, String aria, String[] names, String[] colors, long[] values, String center, String sub) {
        long total = 0;
        for (int i = 0; i < values.length; i++) {
            total += Math.max(0, values[i]);
        }
        double r = 70;
        double circumference = 2 * Math.PI * r;
        int segments = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > 0) {
                segments++;
            }
        }
        double gap = segments > 1 ? 3 : 0;
        StringBuilder b = new StringBuilder("<div class=\"donut-wrap stack\"><svg class=\"donut\" viewBox=\"0 0 200 200\" role=\"img\" ")
                .append("aria-label=\"").append(Html.esc(aria)).append("\"><circle class=\"track\" cx=\"100\" cy=\"100\" r=\"70\"/>");
        double offset = 0;
        for (int i = 0; i < values.length && total > 0; i++) {
            if (values[i] <= 0) {
                continue;
            }
            double length = values[i] * circumference / total;
            double drawn = Math.max(0.5, length - gap);
            b.append("<circle class=\"seg\" data-i=\"").append(i).append("\" cx=\"100\" cy=\"100\" r=\"70\" stroke=\"")
                    .append(colors[i]).append("\" stroke-dasharray=\"").append(fmt(drawn)).append(' ')
                    .append(fmt(circumference - drawn)).append("\" stroke-dashoffset=\"").append(fmt(-offset))
                    .append("\" transform=\"rotate(-90 100 100)\"><title>").append(Html.esc(names[i])).append(": ")
                    .append(Money.format(values[i])).append(" (").append(percent(values[i], total)).append("%)</title></circle>");
            offset += length;
        }
        b.append("<text class=\"donut-total").append(center.length() > 10 ? " long" : "")
                .append("\" x=\"100\" y=\"100\" text-anchor=\"middle\">").append(Html.esc(center))
                .append("</text><text class=\"donut-sub\" x=\"100\" y=\"122\" text-anchor=\"middle\">").append(Html.esc(sub))
                .append("</text></svg><table class=\"legend\"><tbody>");
        for (int i = 0; i < values.length; i++) {
            b.append("<tr data-i=\"").append(i).append("\"><td><span class=\"swatch\" style=\"background:").append(colors[i])
                    .append("\"></span>").append(Html.esc(names[i])).append("</td><td class=\"num\">")
                    .append(values[i] < 0 ? "\u2212" + Money.format(-values[i]) : Money.format(values[i])).append("</td><td class=\"num muted\">")
                    .append(values[i] > 0 ? percent(values[i], total) + "%" : "\u2013").append("</td></tr>");
        }
        return b.append("</tbody></table></div>").toString();
    }

    /** The striped area under a line, clipped to the shape in percent. */
    private static String area(double[] x, double[] y) {
        StringBuilder poly = new StringBuilder("polygon(").append(fmt(x[0])).append("% 100%");
        for (int i = 0; i < x.length; i++) {
            poly.append(',').append(fmt(x[i])).append("% ").append(fmt(y[i])).append('%');
        }
        poly.append(',').append(fmt(x[x.length - 1])).append("% 100%)");
        return "<div class=\"area\" style=\"clip-path:" + poly + "\"></div>";
    }

    /** A line through the points, in an SVG stretched to the box (the stroke keeps its width). */
    private static String line(double[] x, double[] y, String cls) {
        return "<svg viewBox=\"0 0 1000 1000\" preserveAspectRatio=\"none\" aria-hidden=\"true\"><path class=\"" + cls + "\" d=\""
                + path(x, y) + "\"/></svg>";
    }

    private static String path(double[] x, double[] y) {
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < x.length; i++) {
            d.append(i == 0 ? "M" : " L").append(fmt(x[i] * 10)).append(' ').append(fmt(y[i] * 10));
        }
        return d.toString();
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
        double gap = segments > 1 ? 3 : 0;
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
        svg.append("<text class=\"donut-total").append(Money.format(total).length() > 10 ? " long" : "")
                .append("\" x=\"100\" y=\"100\" text-anchor=\"middle\">").append(Money.format(total))
                .append("</text><text class=\"donut-sub\" x=\"100\" y=\"122\" text-anchor=\"middle\">")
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
                + width + "%\" data-tip=\"" + Html.esc(label) + ": " + Money.format(value) + "\"></div></div>"
                + (sublabel == null ? "" : "<div class=\"muted small\">" + Html.esc(sublabel) + "</div>") + "</div>";
    }

    /** part as a rounded whole percentage of total. */
    public static long percent(long part, long total) {
        return total <= 0 ? 0 : (part * 100 + total / 2) / total;
    }

    /** A round number at or above v (1, 2, 2.5 or 5 times a power of ten), for a scale's top. */
    static long nice(long v) {
        if (v <= 0) {
            return 1;
        }
        long step = 1;
        while (step * 10 <= v) {
            step *= 10;
        }
        long[] mult = {10, 20, 25, 50, 100};
        for (int i = 0; i < mult.length; i++) {
            long candidate = step * mult[i] / 10;
            if (candidate >= v) {
                return candidate;
            }
        }
        return step * 10;
    }

    /** A short money label for a scale: RM0, RM500, RM1.2k. */
    static String short1(long sen) {
        if (sen < 0) {
            return "\u2212" + short1(-sen);
        }
        long rm = sen / 100;
        if (rm >= 1000) {
            long tenths = (rm + 50) / 100;
            return "RM" + (tenths / 10) + (tenths % 10 == 0 ? "" : "." + (tenths % 10)) + "k";
        }
        return "RM" + rm;
    }

    /** part / whole as a CSS percentage with one decimal. */
    static String pct(long part, long whole) {
        long p = whole <= 0 ? 0 : Math.max(0, Math.min(1000, part * 1000 / whole));
        return (p / 10) + "." + (p % 10) + "%";
    }

    private static String fmt(double d) {
        return String.valueOf(Math.round(d * 100) / 100.0);
    }

    /** Styles for the charts above (the categorical slots and accents are theme tokens in Ui). */
    static final String CSS = """
            /* bars per day */
            .days{margin:4px 0 0}
            .days-plot{position:relative;display:grid;grid-template-columns:repeat(var(--n),minmax(0,1fr));align-items:end;gap:3px;height:190px;
            border-bottom:1px solid var(--axis)}
            .dcol{position:relative;height:100%;display:flex;align-items:flex-end;cursor:crosshair}
            .dcol i{display:block;width:100%;border-radius:4px 4px 1px 1px;background:var(--bar);transition:background-color .15s ease-out}
            .dcol:hover i{background:var(--bar-hi)}
            .dcol.hi i{background:var(--bar-hi)}
            .dcol.ahead i{background:transparent;box-shadow:inset 0 0 0 1px var(--axis);background-image:repeating-linear-gradient(135deg,transparent 0 3px,var(--grid) 3px 4.5px)}
            .days-avg{position:absolute;left:0;right:0;height:0;border-top:1.5px dashed var(--text-2);z-index:1;pointer-events:none}
            .days-avg em{position:absolute;right:0;bottom:4px;font-style:normal;font-size:11.5px;font-weight:600;color:var(--text-2);
            background:color-mix(in srgb,var(--surface) 85%,transparent);padding:1px 6px;border-radius:6px}
            .days-x{display:grid;grid-template-columns:repeat(var(--n),minmax(0,1fr));gap:3px;margin-top:6px;font-size:11px;color:var(--muted);text-align:center}
            .days-x span{white-space:nowrap;overflow:visible}.days-x .hi{color:var(--text);font-weight:700}
            @media (max-width:560px){.days-plot{gap:2px;height:150px}.days-x{gap:2px}}

            /* small bars in a number tile */
            .mini-bars{position:relative;display:grid;grid-template-columns:repeat(var(--n),minmax(0,1fr));align-items:end;gap:2px;height:44px;margin-top:14px}
            .mini-bars i{display:block;border-radius:2px 2px 0 0;background:var(--bar);min-height:0}
            .mini-bars i.hi{background:var(--bar-hi)}
            .mini-bars i.later{height:2px;background:var(--grid)}
            .mb-line{position:absolute;left:0;right:0;border-top:1.5px dashed var(--text-2);pointer-events:none}

            /* sparkline and trend: a striped area under a line */
            .spark{position:relative;height:52px;margin-top:12px}
            .area{position:absolute;inset:0;background:repeating-linear-gradient(135deg,color-mix(in srgb,var(--spark) 34%,transparent) 0 1.5px,transparent 1.5px 6px),
            linear-gradient(to bottom,color-mix(in srgb,var(--spark) 16%,transparent),transparent 92%)}
            .spark svg,.tr-plot svg{position:absolute;inset:0;width:100%;height:100%;overflow:visible}
            .sp-ln,.tr-ln{fill:none;stroke:var(--spark);stroke-width:2;vector-effect:non-scaling-stroke;stroke-linejoin:round;stroke-linecap:round}
            .sp-dot,.tr-now,.xd{position:absolute;width:10px;height:10px;margin:-5px 0 0 -5px;border-radius:50%;background:var(--spark);
            box-shadow:0 0 0 3px var(--surface);pointer-events:none}
            .trend{margin:0}
            .tr-plot{position:relative;height:var(--tr-h,220px);margin:22px 0 0 0}
            .tr-g{position:absolute;left:0;right:0;height:0;border-top:1px solid var(--grid);pointer-events:none}
            .tr-g em{position:absolute;left:0;top:-17px;font-style:normal;font-size:11px;color:var(--muted);font-variant-numeric:tabular-nums}
            .tr-g:last-of-type{border-top:1px solid var(--axis)}
            .tr-cmp{fill:none;stroke:var(--muted);stroke-width:1.6;stroke-dasharray:5 5;vector-effect:non-scaling-stroke}
            .hit{fill:transparent;cursor:crosshair}
            .xh{position:absolute;top:0;bottom:0;width:0;border-left:1px solid var(--text-2);opacity:0;pointer-events:none;transition:opacity .1s}
            .xd{opacity:0;transition:opacity .1s;background:var(--surface);box-shadow:0 0 0 2.5px var(--spark)}
            .tr-x{display:flex;justify-content:space-between;gap:8px;margin-top:8px;font-size:11.5px;color:var(--muted)}
            .tr-key{display:flex;flex-wrap:wrap;gap:6px 16px;list-style:none;margin:0 0 6px;padding:0;font-size:12.5px;color:var(--text-2)}
            .tr-key li{display:flex;align-items:center;gap:6px}
            .tr-key i{display:block;width:16px;height:0;border-top:2px solid var(--spark)}
            .tr-key i.cmp{border-top:2px dashed var(--muted)}

            /* donut and its legend */
            .donut-wrap{display:grid;grid-template-columns:minmax(140px,190px) minmax(0,1fr);gap:20px;align-items:center}
            @media (max-width:480px){.donut-wrap{grid-template-columns:1fr}.donut{max-width:190px;margin:0 auto}}
            .donut-wrap.stack{grid-template-columns:1fr;gap:12px}.donut-wrap.stack .donut{max-width:200px;margin:0 auto}
            svg.donut{width:100%;height:auto;display:block}
            svg.donut .track{fill:none;stroke:var(--surface-3);stroke-width:20}
            svg.donut .seg{fill:none;stroke-width:20;cursor:crosshair;transition:stroke-width .15s ease-out,opacity .15s}
            svg.donut .seg:hover{stroke-width:26}
            svg.donut .donut-total{fill:var(--text);font-size:19px;font-weight:700;font-family:var(--font);letter-spacing:-.02em}
            svg.donut .donut-total.long{font-size:15.5px}
            svg.donut .donut-sub{fill:var(--muted);font-size:11px;font-family:var(--font)}
            table.legend td{padding:7px 6px}table.legend th{padding:6px}
            .swatch{display:inline-block;width:10px;height:10px;border-radius:3px;margin-right:8px;vertical-align:middle}
            .donut-wrap tbody tr{transition:background-color .15s}.donut-wrap tbody tr:hover{background:var(--surface-2)}
            .donut-wrap:has(tbody tr:hover) .seg{opacity:.25}
            .donut-wrap:has(tbody tr[data-i="0"]:hover) .seg[data-i="0"],.donut-wrap:has(tbody tr[data-i="1"]:hover) .seg[data-i="1"],
            .donut-wrap:has(tbody tr[data-i="2"]:hover) .seg[data-i="2"],.donut-wrap:has(tbody tr[data-i="3"]:hover) .seg[data-i="3"],
            .donut-wrap:has(tbody tr[data-i="4"]:hover) .seg[data-i="4"],.donut-wrap:has(tbody tr[data-i="5"]:hover) .seg[data-i="5"],
            .donut-wrap:has(tbody tr[data-i="6"]:hover) .seg[data-i="6"]{opacity:1;stroke-width:26}

            /* horizontal bars */
            .hbar{margin:12px 0}.hbar:first-child{margin-top:0}
            .hbar-head{display:flex;justify-content:space-between;gap:8px;font-weight:600;font-size:14px}
            .hbar-track{height:8px;background:var(--surface-3);border-radius:4px;margin-top:6px;overflow:hidden}
            .hbar-fill{height:100%;background:var(--bar-hi);border-radius:4px;cursor:crosshair}
            """;
}
