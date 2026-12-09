package belanjawise.web;

import belanjawise.Category;
import belanjawise.Money;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Figures built as plain HTML so they reflow on a phone: a split bar of one whole, a this-month versus
 * last-month dumbbell, a calendar of daily spending, budget meters, ranked bars and a charge timeline.
 *
 * Rules kept throughout: each category keeps one fixed colour (--c1..--c7, checked for colour-blind
 * separation in light and dark), magnitude uses one blue ramp, text stays in text colours, every
 * mark names its value on hover or tap (data-tip) and in its accessible name, and the page keeps a
 * table or the plain report as the readable twin. --v (from the scroll layer) builds each figure in.
 * Every text goes through I18n, so the figures read in English, Chinese or Malay.
 */
public class Viz {

    /** Percent with two decimals, for widths and positions. */
    private static String pct(double fraction) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0, fraction) * 100);
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    /**
     * One whole split into its parts: a tall bar, each category its own block with its share printed
     * where it fits, and a legend of names. Categories are in Category.EXPENSE order.
     */
    public static String split(String lang, long[] perCategory) {
        long total = 0;
        for (int i = 0; i < perCategory.length; i++) {
            total += perCategory[i];
        }
        if (total <= 0) {
            return "<p class=\"muted\">" + esc(t(lang, "No spending in this month.")) + "</p>";
        }
        StringBuilder bar = new StringBuilder();
        StringBuilder key = new StringBuilder("<ul class=\"split-key\">");
        StringBuilder name = new StringBuilder(t(lang, "Spending by category")).append(": ");
        int shown = 0;
        for (int i = 0; i < perCategory.length; i++) {
            if (perCategory[i] <= 0) {
                continue;
            }
            long share = Charts.percent(perCategory[i], total);
            String label = I18n.category(lang, Category.EXPENSE[i]);
            String says = label + ": " + Money.format(perCategory[i]) + " (" + share + "%)";
            bar.append("<span class=\"sb k").append(i + 1).append("\" style=\"flex-grow:").append(perCategory[i])
                    .append("\" data-tip=\"").append(esc(says)).append("\">")
                    .append(share >= 8 ? "<b>" + share + "%</b>" : "").append("</span>");
            key.append("<li><i class=\"k").append(i + 1).append("\"></i>").append(esc(label)).append("</li>");
            name.append(shown++ == 0 ? "" : ", ").append(says);
        }
        return "<div class=\"split\" role=\"img\" aria-label=\"" + esc(name.toString()) + "\">" + bar + "</div>"
                + key.append("</ul>");
    }

    /**
     * Each category this month against last month on one shared axis: a hollow dot for last month, a
     * filled dot for this month and a line between them, largest first.
     */
    public static String dumbbell(String lang, long[] now, long[] before) {
        int n = now.length;
        int[] order = new int[n];
        long max = 0;
        int rows = 0;
        for (int i = 0; i < n; i++) {
            order[i] = i;
            max = Math.max(max, Math.max(now[i], before[i]));
            if (now[i] > 0 || before[i] > 0) {
                rows++;
            }
        }
        if (rows == 0 || max <= 0) {
            return "<p class=\"muted\">" + esc(t(lang, "Nothing to compare yet.")) + "</p>";
        }
        sortLargestFirst(order, now);
        StringBuilder b = new StringBuilder("<div class=\"legend-row\"><span><i class=\"dot now\"></i>")
                .append(esc(t(lang, "This month"))).append("</span><span><i class=\"dot before\"></i>")
                .append(esc(t(lang, "Last month"))).append("</span></div><div class=\"db\">");
        for (int k = 0; k < n; k++) {
            int i = order[k];
            if (now[i] <= 0 && before[i] <= 0) {
                continue;
            }
            String label = I18n.category(lang, Category.EXPENSE[i]);
            double a = (double) before[i] / max;
            double c = (double) now[i] / max;
            String change;
            if (before[i] <= 0) {
                change = "<span class=\"chg\">" + esc(t(lang, "new")) + "</span>";
            } else {
                long p = (now[i] - before[i]) * 100 / before[i];
                change = p == 0 ? "<span class=\"chg\">" + esc(t(lang, "same")) + "</span>"
                        : "<span class=\"chg " + (p > 0 ? "up\">&#9650; " + p : "down\">&#9660; " + (-p)) + "%</span>";
            }
            b.append("<div class=\"db-row\"><span class=\"db-name\"><i class=\"k").append(i + 1).append("\"></i>")
                    .append(esc(label)).append("</span><span class=\"db-track\" role=\"img\" aria-label=\"")
                    .append(esc(t(lang, "{0}: {1} this month, {2} last month", label, Money.format(now[i]),
                            Money.format(before[i])))).append("\"><i class=\"db-line\" style=\"left:")
                    .append(pct(Math.min(a, c))).append("%;width:").append(pct(Math.abs(c - a))).append("%\"></i>")
                    .append("<i class=\"dot before\" style=\"left:").append(pct(a)).append("%\" data-tip=\"")
                    .append(esc(label + " · " + t(lang, "Last month") + ": " + Money.format(before[i]))).append("\"></i>")
                    .append("<i class=\"dot now\" style=\"left:").append(pct(c)).append("%\" data-tip=\"")
                    .append(esc(label + " · " + t(lang, "This month") + ": " + Money.format(now[i])))
                    .append("\"></i></span><span class=\"db-val\"><b>").append(Money.format(now[i])).append("</b>")
                    .append(change).append("</span></div>");
        }
        return b.append("</div>").toString();
    }

    /**
     * The month as a calendar, Monday first: each day shaded by how much was spent (one blue, four
     * steps, darker is more), days with no spending left open, days still to come hatched.
     */
    public static String calendar(String lang, long[] daily, YearMonth ym, int lastDay) {
        long max = 0;
        int biggest = -1;
        for (int i = 0; i < daily.length && i < lastDay; i++) {
            if (daily[i] > max) {
                max = daily[i];
                biggest = i;
            }
        }
        int m = ym.getMonthValue();
        StringBuilder b = new StringBuilder("<div class=\"cal\" role=\"img\" aria-label=\"")
                .append(esc(t(lang, "Spending per day in {0}, darker is more", I18n.monthName(lang, ym.toString()))))
                .append("\">");
        String[] heads = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (int i = 0; i < heads.length; i++) {
            b.append("<span class=\"cal-h\">").append(esc(t(lang, heads[i]))).append("</span>");
        }
        int lead = ym.atDay(1).getDayOfWeek().getValue() - 1;
        for (int i = 0; i < lead; i++) {
            b.append("<span class=\"cal-c blank\"></span>");
        }
        int days = ym.lengthOfMonth();
        for (int d = 1; d <= days; d++) {
            long v = d - 1 < daily.length ? daily[d - 1] : 0;
            String day = I18n.dayMonth(lang, m, d);
            String cls;
            String tip;
            if (d > lastDay) {
                cls = "future";
                tip = day + ": " + t(lang, "still to come");
            } else if (v <= 0 || max <= 0) {
                cls = "zero";
                tip = day + ": " + t(lang, "nothing spent");
            } else {
                int step = (int) Math.min(4, Math.max(1, Math.ceil(4.0 * v / max)));
                cls = "q" + step + (d - 1 == biggest ? " top" : "");
                tip = day + ": " + Money.format(v);
            }
            b.append("<span class=\"cal-c ").append(cls).append("\" style=\"--i:")
                    .append(String.format(Locale.ROOT, "%.3f", (double) (d - 1) / Math.max(1, days - 1)))
                    .append("\" data-tip=\"").append(esc(tip)).append("\"><small>").append(d).append("</small></span>");
        }
        b.append("</div><div class=\"cal-key\"><span>").append(esc(t(lang, "Less")))
                .append("</span><i class=\"q1\"></i><i class=\"q2\"></i><i class=\"q3\"></i><i class=\"q4\"></i><span>")
                .append(esc(t(lang, "More"))).append("</span>");
        if (biggest >= 0) {
            b.append("<span class=\"cal-top\">").append(esc(t(lang, "Biggest day"))).append(": <b>")
                    .append(esc(I18n.dayMonth(lang, m, biggest + 1))).append(", ").append(Money.format(max)).append("</b></span>");
        }
        return b.append("</div>").toString();
    }

    /**
     * Orders the indexes in order so that values[order[k]] goes from largest to smallest. Insertion
     * sort on a plain array; equal values keep their order.
     */
    static void sortLargestFirst(int[] order, long[] values) {
        for (int k = 1; k < order.length; k++) {
            int item = order[k];
            int j = k - 1;
            while (j >= 0 && values[order[j]] < values[item]) {
                order[j + 1] = order[j];
                j--;
            }
            order[j + 1] = item;
        }
    }

    /** Orders the indexes in order so that keys[order[k]] goes A to Z (yyyy-MM-dd dates: oldest first). */
    static void sortByText(int[] order, String[] keys) {
        for (int k = 1; k < order.length; k++) {
            int item = order[k];
            int j = k - 1;
            while (j >= 0 && String.valueOf(keys[order[j]]).compareTo(String.valueOf(keys[item])) > 0) {
                order[j + 1] = order[j];
                j--;
            }
            order[j + 1] = item;
        }
    }

    /** Budgets as meters, one row per budget (see meter). */
    public static String meters(String lang, String[] categories, long[] spent, long[] limits) {
        StringBuilder b = new StringBuilder("<div class=\"meters\">");
        for (int i = 0; i < categories.length; i++) {
            b.append(meter(lang, I18n.category(lang, categories[i]), spent[i], limits[i], t(lang, "of the budget")));
        }
        return b.append("</div>").toString();
    }

    /**
     * One meter row: spent against a limit on a track of the same hue; the fill turns amber at 80% and
     * red past the limit, and the words say so too (never colour alone).
     */
    public static String meter(String lang, String label, long spent, long limit, String ofWhat) {
        return meter(lang, label, spent, limit, ofWhat, -1, 0, false);
    }

    /**
     * A meter that also knows the month: a thin mark on the track shows how much of the month has gone
     * (monthPercent, or -1 for none), and onPace turns it amber before 80% with the month-end figure
     * in words ("On pace for RM620").
     */
    public static String meter(String lang, String label, long spent, long limit, String ofWhat, long monthPercent,
                               long forecast, boolean onPace) {
        long used = limit <= 0 ? 0 : spent * 100 / limit;
        String state = used > 100 ? "over" : used >= 80 ? "near" : onPace ? "near pace" : "ok";
        String words = used > 100 ? "&#9888; " + esc(t(lang, "Over by {0}", Money.format(spent - limit)))
                : used >= 80 ? "&#9888; " + esc(t(lang, "{0} left", Money.format(limit - spent)))
                : onPace ? "&#9888; " + esc(t(lang, "On pace for {0}", Money.format(forecast)))
                : esc(t(lang, "{0} left", Money.format(limit - spent)));
        String now = monthPercent < 0 || monthPercent >= 100 ? ""
                : "<b class=\"m-now\" style=\"left:" + monthPercent + "%\"></b>";
        String tip = label + ": " + used + "% " + ofWhat
                + (now.isEmpty() ? "" : " · " + t(lang, "{0}% of the month gone", monthPercent));
        return "<div class=\"meter " + state + "\"><span class=\"m-name\">" + esc(label)
                + "</span><span class=\"m-track\" role=\"img\" aria-label=\"" + esc(label + ": " + Money.format(spent)
                + " / " + Money.format(limit) + ", " + used + "%") + "\" data-tip=\"" + esc(tip)
                + "\"><i style=\"width:" + Math.min(100, used) + "%\"></i>" + now + "</span><span class=\"m-fig\">"
                + Money.format(spent) + " <span class=\"muted\">/ " + Money.format(limit) + "</span><span class=\"m-say\">"
                + words + "</span></span></div>";
    }

    /**
     * Ranked horizontal bars in one hue, largest first, with a small swatch (the identity colour)
     * beside each name. swatches are CSS colours; figures are the text shown at the end of each bar.
     */
    public static String ranked(String[] names, String[] swatches, long[] values, String[] figures) {
        long max = 0;
        for (int i = 0; i < values.length; i++) {
            max = Math.max(max, values[i]);
        }
        int[] order = new int[values.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        sortLargestFirst(order, values);
        StringBuilder b = new StringBuilder("<div class=\"rk\">");
        for (int k = 0; k < order.length; k++) {
            int i = order[k];
            if (values[i] <= 0) {
                continue;
            }
            b.append("<div class=\"rk-row\"><span class=\"rk-name\">")
                    .append(swatches == null ? "" : "<i style=\"background:" + swatches[i] + "\"></i>")
                    .append(esc(names[i])).append("</span><span class=\"rk-bar\"><i style=\"width:")
                    .append(pct(max <= 0 ? 0 : (double) values[i] / max)).append("%\" data-tip=\"")
                    .append(esc(names[i] + ": " + figures[i])).append("\"></i></span><span class=\"rk-fig\">")
                    .append(esc(figures[i])).append("</span></div>");
        }
        return b.append("</div>").toString();
    }

    /**
     * The next 30 days as a strip, one lane per subscription, a dot on the day it is expected to charge.
     * dates are ISO dates (yyyy-mm-dd); a date outside the window is left out.
     */
    public static String timeline(String lang, String[] names, String[] dates, long[] amounts, LocalDate from) {
        int span = 30;
        StringBuilder b = new StringBuilder("<div class=\"tl\"><div class=\"tl-axis\"><span></span><span class=\"tl-scale\">");
        for (int d = 0; d <= span; d += 7) {
            LocalDate day = from.plusDays(d);
            b.append("<em style=\"left:").append(pct((double) d / span)).append("%\">")
                    .append(esc(d == 0 ? t(lang, "Today") : I18n.dayMonth(lang, day.getMonthValue(), day.getDayOfMonth())))
                    .append("</em>");
        }
        b.append("</span><span></span></div>");
        int shown = 0;
        int[] order = new int[names.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        sortByText(order, dates);
        for (int k = 0; k < order.length; k++) {
            int i = order[k];
            LocalDate when;
            try {
                when = LocalDate.parse(dates[i]);
            } catch (RuntimeException e) {
                continue;
            }
            long d = ChronoUnit.DAYS.between(from, when);
            if (d < 0 || d > span) {
                continue;
            }
            shown++;
            String day = I18n.dayMonth(lang, when.getMonthValue(), when.getDayOfMonth());
            b.append("<div class=\"tl-row\"><span class=\"tl-name\">").append(esc(names[i])).append("</span>")
                    .append("<span class=\"tl-lane\" role=\"img\" aria-label=\"")
                    .append(esc(t(lang, "{0}: about {1} around {2}", names[i], Money.format(amounts[i]), day)))
                    .append("\"><i style=\"left:").append(pct((double) d / span)).append("%\" data-tip=\"")
                    .append(esc(t(lang, "{0}: about {1} around {2}", names[i], Money.format(amounts[i]), day)))
                    .append("\"></i></span><span class=\"tl-fig\">").append(Money.format(amounts[i])).append("</span></div>");
        }
        if (shown == 0) {
            b.append("<p class=\"muted\">").append(esc(t(lang, "No charges expected in the next 30 days."))).append("</p>");
        }
        return b.append("</div>").toString();
    }

    /** Styles for the figures above. */
    static final String CSS = """
            /* categorical slots, fixed order (Category.EXPENSE), validated for colour-blind separation */
            :root{--c1:#c8343a;--c2:#2b5aa8;--c3:#a87a00;--c4:#00809a;--c5:#c95a12;--c6:#23824f;--c7:#6b7a72;
            --q1:#97b3e0;--q2:#6f93d2;--q3:#4672bf;--q4:#244f99;--warn:#9a6700;
            --on-1:#fff;--on-2:#fff;--on-3:#17202b;--on-4:#fff;--on-5:#fff;--on-6:#fff;--on-7:#fff}
            @media (prefers-color-scheme:dark){:root{--c1:#e85a60;--c2:#5f8fe0;--c3:#b98d1e;--c4:#1fa2b8;--c5:#e07a2c;--c6:#3aa96c;--c7:#93a39b;
            --q1:#3a5a8c;--q2:#4d76b8;--q3:#6f97da;--q4:#a3c3f3;--warn:#e0b44a;
            --on-1:#0f151b;--on-2:#0f151b;--on-3:#0f151b;--on-4:#0f151b;--on-5:#0f151b;--on-6:#0f151b;--on-7:#0f151b}}
            .k1{--k:var(--c1);--on:var(--on-1)}.k2{--k:var(--c2);--on:var(--on-2)}.k3{--k:var(--c3);--on:var(--on-3)}.k4{--k:var(--c4);--on:var(--on-4)}
            .k5{--k:var(--c5);--on:var(--on-5)}.k6{--k:var(--c6);--on:var(--on-6)}.k7{--k:var(--c7);--on:var(--on-7)}

            /* split bar */
            .split{display:flex;gap:2px;height:28px;margin:6px 0 12px;clip-path:inset(0 calc((1 - var(--v,1)) * 100%) 0 0)}
            .split .sb{flex:1 1 0;min-width:3px;background:var(--k);border-radius:4px;display:flex;align-items:center;padding:0 8px;overflow:hidden;cursor:crosshair}
            .split .sb b{color:var(--on);font-size:13px;font-weight:800;white-space:nowrap}
            .split .sb:hover{filter:brightness(1.08)}
            .split.thin{height:8px;margin:0 0 14px}.split.thin .sb{border-radius:4px;padding:0}
            .split-key,.legend-row{display:flex;flex-wrap:wrap;gap:6px 16px;list-style:none;margin:0;padding:0;font-size:14px;color:var(--ink-2)}
            .split-key li{display:flex;align-items:center;gap:6px}
            .split-key i,.db-name i{width:10px;height:10px;border-radius:2px;background:var(--k);flex:none}

            /* dumbbell */
            .legend-row{margin-bottom:10px}.legend-row span{display:flex;align-items:center;gap:6px}
            .dot{position:absolute;top:50%;width:12px;height:12px;margin:-6px 0 0 -6px;border-radius:50%;box-shadow:0 0 0 2px var(--sheet);cursor:crosshair}
            .legend-row .dot{position:static;margin:0}
            .dot.now{background:var(--mark)}.dot.before{background:var(--sheet);border:2px solid var(--rule-2)}
            .db{display:grid;gap:2px}
            .db-row{display:grid;grid-template-columns:minmax(110px,170px) minmax(0,1fr) 150px;gap:14px;align-items:center;min-height:40px;border-bottom:1px solid var(--rule)}
            .db-row:last-child{border-bottom:0}
            .db-name{display:flex;align-items:center;gap:8px;font-weight:600}
            .db-track{position:relative;height:28px;margin:0 8px;background:linear-gradient(var(--rule),var(--rule)) 0 50%/100% 1px no-repeat}
            .db-line{position:absolute;top:50%;height:2px;margin-top:-1px;background:var(--mark-soft);transform-origin:left;transform:scaleX(var(--v,1))}
            .db-track .dot{opacity:var(--v,1)}
            .db-val{display:flex;justify-content:flex-end;align-items:baseline;gap:8px;white-space:nowrap}
            .chg{font-size:13px;font-weight:700;color:var(--muted)}.chg.up{color:var(--bad)}.chg.down{color:var(--good)}
            @media (max-width:640px){.db-row{grid-template-columns:1fr auto;padding:6px 0}.db-track{grid-column:1/-1;grid-row:2;margin:0 6px}}

            /* calendar */
            .cal{display:grid;grid-template-columns:repeat(7,minmax(0,1fr));gap:4px;max-width:560px}
            .cal-h{font-size:12px;font-weight:700;color:var(--muted);text-align:center;padding-bottom:2px}
            .cal-c{position:relative;aspect-ratio:1;border-radius:4px;background:transparent;cursor:crosshair;
            opacity:clamp(0,calc((var(--v,1) - var(--i,0) * .5) / .5),1)}
            .cal-c small{position:absolute;left:5px;top:3px;font-size:11px;font-weight:700;color:var(--ink-2)}
            .cal-c.blank{cursor:default}
            .cal-c.zero{box-shadow:inset 0 0 0 1px var(--rule)}
            .cal-c.future{box-shadow:inset 0 0 0 1px var(--rule);background:repeating-linear-gradient(135deg,transparent 0 4px,color-mix(in srgb,var(--rule) 60%,transparent) 4px 5px)}
            .cal-c.future small{color:var(--muted)}
            .cal-c.q1,.cal-key .q1{background:var(--q1)}.cal-c.q2,.cal-key .q2{background:var(--q2)}
            .cal-c.q3,.cal-key .q3{background:var(--q3)}.cal-c.q4,.cal-key .q4{background:var(--q4)}
            .cal-c.q3 small,.cal-c.q4 small{color:#fff}
            @media (prefers-color-scheme:dark){.cal-c.q3 small,.cal-c.q4 small{color:#0f151b}}
            .cal-c.top{box-shadow:0 0 0 2px var(--sheet),0 0 0 4px var(--serial)}
            .cal-c:hover{outline:2px solid var(--ink);outline-offset:1px}
            .cal-key{display:flex;flex-wrap:wrap;align-items:center;gap:4px 6px;margin-top:12px;font-size:13px;color:var(--muted)}
            .cal-key i{width:14px;height:14px;border-radius:3px}
            .cal-top{margin-left:auto;color:var(--ink-2)}.cal-top b{color:var(--ink)}

            /* meters */
            .meters{display:grid;gap:4px}
            .meter{display:grid;grid-template-columns:minmax(100px,150px) minmax(0,1fr) minmax(150px,auto);gap:14px;align-items:center;min-height:44px;border-bottom:1px solid var(--rule)}
            .meter:last-child{border-bottom:0}
            .m-name{font-weight:600}
            .m-track{position:relative;height:10px;border-radius:5px;background:color-mix(in srgb,var(--mark) 18%,transparent);overflow:hidden;cursor:crosshair}
            .m-now{position:absolute;top:0;bottom:0;width:2px;margin-left:-1px;background:var(--ink);opacity:.6}
            .m-track i{display:block;height:100%;border-radius:5px;background:var(--mark);transform-origin:left;transform:scaleX(var(--v,1))}
            .meter.near .m-track{background:color-mix(in srgb,var(--warn) 20%,transparent)}.meter.near .m-track i{background:var(--warn)}
            .meter.over .m-track{background:color-mix(in srgb,var(--bad) 20%,transparent)}.meter.over .m-track i{background:var(--bad)}
            .m-fig{text-align:right;white-space:nowrap;font-weight:700}
            .m-say{display:block;font-size:13px;font-weight:600;color:var(--muted)}
            .meter.near .m-say{color:var(--ink-2)}.meter.over .m-say{color:var(--bad)}
            @media (max-width:640px){.meter{grid-template-columns:1fr auto;padding:6px 0}.m-track{grid-column:1/-1;grid-row:2}}

            /* ranked bars */
            .rk{display:grid;gap:2px}
            .rk-row{display:grid;grid-template-columns:minmax(110px,170px) minmax(0,1fr) auto;gap:14px;align-items:center;min-height:38px}
            .rk-name{display:flex;align-items:center;gap:8px;font-weight:600;min-width:0}
            .rk-name i{width:10px;height:10px;border-radius:50%;flex:none}
            .rk-bar{height:16px}
            .rk-bar i{display:block;height:100%;min-width:3px;background:var(--mark);border-radius:0 4px 4px 0;transform-origin:left;transform:scaleX(var(--v,1));cursor:crosshair}
            .rk-bar i:hover{background:var(--ink-tng);filter:brightness(1.1)}
            .rk-fig{font-weight:700;white-space:nowrap;text-align:right}
            @media (max-width:640px){.rk-row{grid-template-columns:1fr auto}.rk-bar{grid-column:1/-1;grid-row:2}}

            /* timeline */
            .tl-axis,.tl-row{display:grid;grid-template-columns:minmax(110px,170px) minmax(0,1fr) 90px;gap:14px;align-items:center}
            .tl-scale{position:relative;height:22px;border-bottom:1px solid var(--rule-2)}
            .tl-scale em{position:absolute;bottom:4px;transform:translateX(-50%);font-style:normal;font-size:12px;color:var(--muted);white-space:nowrap}
            .tl-scale em:first-child{transform:none}
            .tl-row{min-height:38px;border-bottom:1px solid var(--rule)}
            .tl-name{font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .tl-lane{position:relative;height:24px;background:linear-gradient(var(--rule),var(--rule)) 0 50%/100% 1px no-repeat}
            .tl-lane i{position:absolute;top:50%;width:14px;height:14px;margin:-7px 0 0 -7px;border-radius:50%;background:var(--mark);
            box-shadow:0 0 0 2px var(--sheet);cursor:crosshair;transform:scale(var(--v,1))}
            .tl-fig{text-align:right;font-weight:700;white-space:nowrap}
            @media (max-width:640px){.tl-axis{grid-template-columns:1fr}.tl-axis>span:not(.tl-scale){display:none}
            .tl-row{grid-template-columns:1fr auto;padding:6px 0}.tl-lane{grid-column:1/-1;grid-row:2}}

            /* report hero and advice */
            .rep-hero{display:grid;grid-template-columns:minmax(0,auto) minmax(0,1fr);gap:28px;align-items:end;margin:0 0 8px}
            .rep-hero .big{font-size:clamp(48px,6vw,80px);line-height:.95;font-weight:800;font-stretch:var(--wide);letter-spacing:-.03em;white-space:nowrap}
            .rep-hero .big small{font-size:.36em;vertical-align:.9em;margin-right:.1em;letter-spacing:0}
            .rep-hero .cap{display:block;color:var(--muted);font-size:14px;margin-top:8px}
            .rep-hero .tiles{margin:0}
            .rep-hero.one{grid-template-columns:1fr}
            @media (max-width:860px){.rep-hero{grid-template-columns:1fr}}
            details.plain{margin:4px 0 20px}details.plain summary{cursor:pointer;font-weight:700;min-height:44px;display:flex;align-items:center}
            .tips{list-style:none;margin:0;padding:0;counter-reset:t;display:grid;gap:10px}
            .tips li{display:grid;grid-template-columns:40px minmax(0,1fr);gap:14px;align-items:start;padding:14px 16px;background:var(--note);border-radius:var(--r)}
            .tips li::before{counter-increment:t;content:counter(t,decimal-leading-zero);font-weight:800;font-stretch:var(--wide);color:var(--serial);font-size:20px;line-height:1.2}
            """;
}
