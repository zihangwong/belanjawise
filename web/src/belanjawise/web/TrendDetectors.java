package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

import belanjawise.Category;

/**
 * Detectors that compare months: a category creeping up three months in a row, and a category
 * running above the user's usual amount by this day of the month. Grouped here as two small
 * Detector subclasses.
 */
public final class TrendDetectors {

    private TrendDetectors() {
    }

    /**
     * A category that went up three full months in a row, by at least 20% and RM30 in total: slow
     * growth that is easy to miss month by month.
     */
    public static class Creep extends Detector {

        /** {@inheritDoc} */
        @Override
        public String kind() {
            return "creep";
        }

        /** {@inheritDoc} */
        @Override
        public Finding[] detect(UserData d, String lang) {
            YearMonth now = YearMonth.from(d.today);
            YearMonth m1 = now.minusMonths(1);
            YearMonth m2 = now.minusMonths(2);
            YearMonth m3 = now.minusMonths(3);
            Finding[] found = new Finding[Category.EXPENSE.length];
            int n = 0;
            for (int c = 0; c < Category.EXPENSE.length; c++) {
                String code = Category.EXPENSE[c];
                if (Category.TRANSFER_OUT.equals(code)) {
                    continue;
                }
                long a = spent(d, code, m3);
                long b = spent(d, code, m2);
                long last = spent(d, code, m1);
                if (a <= 0 || !(a < b && b < last) || last * 100 < a * 120 || last - a < 3000) {
                    continue;
                }
                String name = I18n.category(lang, code);
                long avg = (a + b + last) / 3;
                found[n++] = new Finding("creep:" + code.toLowerCase().replace('_', '-') + "-" + now, kind(), Finding.INFO,
                        t(lang, "{0} has gone up 3 months in a row", name),
                        t(lang, "{0}: {1}, {2}: {3}, {4}: {5}.", I18n.shortMonth(lang, m3.toString()), rm(a),
                                I18n.shortMonth(lang, m2.toString()), rm(b), I18n.shortMonth(lang, m1.toString()), rm(last)),
                        t(lang, "{0} a month more than three months ago.", rm(last - a)),
                        t(lang, "A {0} budget of about {1} (your 3-month average) would hold it there.", name,
                                rm((avg + 999) / 1000 * 1000)),
                        t(lang, "Set a budget"), "/planning#budgets", last - a, new int[0]);
            }
            Finding[] result = first(found, n, n);
            Findings.sort(result);
            return result;
        }
    }

    /** A category this month that is at least 25% and RM20 above the usual amount by the same day. */
    public static class Habit extends Detector {

        /** {@inheritDoc} */
        @Override
        public String kind() {
            return "habit";
        }

        /** {@inheritDoc} */
        @Override
        public Finding[] detect(UserData d, String lang) {
            Insights.Habit[] habits = d.insights.risingHabits();
            YearMonth month = YearMonth.from(d.today);
            int day = d.today.getDayOfMonth();
            Finding[] found = new Finding[habits.length];
            for (int i = 0; i < habits.length; i++) {
                Insights.Habit h = habits[i];
                String name = I18n.category(lang, h.category);
                long more = h.thisMonth - h.usual;
                long endMore = more * month.lengthOfMonth() / day;
                found[i] = new Finding("habit:" + h.category.toLowerCase().replace('_', '-') + "-" + month, kind(),
                        Finding.WARN,
                        t(lang, "{0} is {1}% above your usual", name, h.percentMore),
                        t(lang, "{0} so far this month. By this day you usually spend about {1} (average of earlier months).",
                                rm(h.thisMonth), rm(h.usual)),
                        t(lang, "{0} more than usual so far; about {1} more by the end of the month at this pace.",
                                rm(more), rm(endMore)),
                        t(lang, "Look at this month's {0} payments and pick one to cut.", name),
                        t(lang, "See payments"), "/transactions?month=" + month, more, new int[0]);
            }
            return found;
        }
    }

    private static long spent(UserData d, String category, YearMonth m) {
        long sum = 0;
        LocalDate from = m.atDay(1);
        LocalDate to = m.atEndOfMonth();
        for (int i = 0; i < d.mine.length; i++) {
            LocalDate when = Forecast.expenseDate(d.mine[i]);
            if (when != null && category.equals(d.mine[i].getCategory()) && !when.isBefore(from) && !when.isAfter(to)) {
                sum += d.mine[i].getAmountSen();
            }
        }
        return sum;
    }
}
