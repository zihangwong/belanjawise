package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Detectors about the month's plan: budgets that are over or will run out before the month ends,
 * and spending heading past the income. Grouped here as two small Detector subclasses.
 */
public final class PlanDetectors {

    private PlanDetectors() {
    }

    /** Budgets that are over, or that run out before the month ends at the current pace. */
    public static class Budgets extends Detector {

        /** {@inheritDoc} */
        @Override
        public String kind() {
            return "budget";
        }

        /** {@inheritDoc} */
        @Override
        public Finding[] detect(UserData d, String lang) {
            SmartBudgets.Line[] lines = SmartBudgets.forBudgets(d);
            String month = YearMonth.from(d.today).toString();
            Finding[] found = new Finding[lines.length];
            int n = 0;
            for (int i = 0; i < lines.length; i++) {
                SmartBudgets.Line l = lines[i];
                if (l.limit <= 0) {
                    continue;
                }
                String name = I18n.category(lang, l.category);
                String code = l.category.toLowerCase().replace('_', '-');
                if (l.left < 0) {
                    found[n++] = new Finding("budget-over:" + code + "-" + month, kind(), Finding.ALERT,
                            t(lang, "Over budget: {0}", name),
                            t(lang, "{0} spent of your {1} budget ({2}%).", rm(l.used), rm(l.limit), l.percent),
                            t(lang, "{0} more than you planned for {1}.", rm(-l.left), name),
                            t(lang, "Pause {0} spending for the rest of the month, or raise the budget if it was too low.",
                                    name),
                            t(lang, "Budgets"), "/planning#budgets", -l.left, new int[0]);
                } else if (l.runOut != null) {
                    LocalDate out = LocalDate.parse(l.runOut);
                    long over = Math.max(0, l.forecast - l.limit);
                    found[n++] = new Finding("budget-out:" + code + "-" + month, kind(), Finding.WARN,
                            t(lang, "{0} budget runs out around {1}", name,
                                    I18n.dayMonth(lang, out.getMonthValue(), out.getDayOfMonth())),
                            t(lang, "{0} left of {1}. You spend about {2} a day on {3}.", rm(l.left), rm(l.limit),
                                    rm(l.pace), name),
                            over > 0 ? t(lang, "At this pace you go over by about {0}.", rm(over))
                                    : t(lang, "It runs out before the month ends."),
                            t(lang, "Keep {0} to about {1} a day to make it last.", name, rm(l.perDay)),
                            t(lang, "Budgets"), "/planning#budgets", over, new int[0]);
                }
            }
            return first(found, n, n);
        }
    }

    /** Spending heading past the income, or a safe daily amount below the usual pace. */
    public static class Income extends Detector {

        /** {@inheritDoc} */
        @Override
        public String kind() {
            return "income";
        }

        /** {@inheritDoc} */
        @Override
        public Finding[] detect(UserData d, String lang) {
            Forecast f = d.forecast();
            SafeToSpend s = d.safeToSpend();
            String month = YearMonth.from(d.today).toString();
            if (!s.known() || f.spentSoFar == 0) {
                return new Finding[0];
            }
            long committed = f.expected + s.saving;
            if (committed > s.income) {
                return new Finding[] {new Finding("over-income:" + month, kind(), Finding.ALERT,
                        SafeToSpend.FROM_LIMIT.equals(s.incomeBasis) ? t(lang, "At this pace you will go past your limit")
                                : t(lang, "At this pace you will spend more than your income"),
                        SafeToSpend.FROM_LIMIT.equals(s.incomeBasis)
                                ? t(lang, "Expected {0} this month (likely {1} to {2}), against your {3} limit.", rm(f.expected),
                                        rm(f.low), rm(f.high), rm(s.income))
                                : s.saving > 0
                                ? t(lang, "Expected {0} this month (likely {1} to {2}), plus {3} you keep as savings, against "
                                        + "{4} income.", rm(f.expected), rm(f.low), rm(f.high), rm(s.saving), rm(s.income))
                                : t(lang, "Expected {0} this month (likely {1} to {2}), against {3} income.", rm(f.expected),
                                        rm(f.low), rm(f.high), rm(s.income)),
                        t(lang, "About {0} more than you have for the month.", rm(committed - s.income)),
                        s.safe > 0 ? t(lang, "Spend at most {0} a day for the next {1} days to stay within it.",
                                rm(s.perDay), s.daysLeft)
                                : t(lang, "Savings, spending and bills already use up the month's income: pause what can "
                                        + "wait."),
                        t(lang, "Plan"), "/planning", committed - s.income, new int[0])};
            }
            if ("tight".equals(s.status()) && s.daysLeft > 3) {
                return new Finding[] {new Finding("tight:" + month, kind(), Finding.WARN,
                        t(lang, "Your everyday spending is above what is safe"),
                        t(lang, "Safe to spend: {0} a day for {1} days. You usually spend {2} a day.", rm(s.perDay),
                                s.daysLeft, rm(s.usualPerDay)),
                        t(lang, "At your usual pace you would run short by about {0}.",
                                rm((s.usualPerDay - s.perDay) * s.daysLeft)),
                        t(lang, "Keep each day under {0}.", rm(s.perDay)),
                        null, null, (s.usualPerDay - s.perDay) * s.daysLeft, new int[0])};
            }
            return new Finding[0];
        }
    }
}
