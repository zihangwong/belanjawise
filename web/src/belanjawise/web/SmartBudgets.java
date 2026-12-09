package belanjawise.web;

import java.time.LocalDate;
import java.time.YearMonth;

import belanjawise.Budget;
import belanjawise.Category;

/**
 * Budgets that say what to do: for each budget, what is left, how much that allows per day for the
 * rest of the month, the day it runs out at the current pace, and a suggested limit from the user's
 * own last three months. Also suggests budgets for big categories that have none. All in Java.
 */
public class SmartBudgets {

    /** One category's budget this month. */
    public static class Line {
        /** The category code. */
        public String category;
        /** The monthly limit (0 = no budget, only a suggestion). */
        public long limit;
        /** Spent this month so far. */
        public long used;
        /** limit - used (negative when over). */
        public long left;
        /** What is left per day, today included (0 when nothing is left). */
        public long perDay;
        /** Spent per day this month so far. */
        public long pace;
        /** yyyy-MM-dd when the budget runs out at this pace, if that is before the month ends; else null. */
        public String runOut;
        /** Average month in the last three months that had spending (0 when there is no history). */
        public long usual;
        /** A suggested limit: the usual month rounded up to RM10 (0 when there is no history). */
        public long suggested;
        /** Percent of the limit used. */
        public long percent;
        /** BudgetAlerts level: NEAR, OVER, PACE or null. */
        public String level;
        /** The month's expected total for this category at this pace. */
        public long forecast;
    }

    private SmartBudgets() {
    }

    /** The user's budgets this month, in the order they were set. */
    public static Line[] forBudgets(UserData d) {
        String month = YearMonth.from(d.today).toString();
        BudgetAlerts.Status[] status = BudgetAlerts.forMonth(d.budgets, d.mine, month, d.today);
        Line[] lines = new Line[status.length];
        for (int i = 0; i < status.length; i++) {
            lines[i] = line(d, status[i].category, status[i].limit, status[i]);
        }
        return lines;
    }

    /**
     * Categories without a budget whose usual month is at least RM50, biggest first: a suggested
     * limit for each, from the user's own history.
     */
    public static Line[] suggestions(UserData d) {
        Line[] found = new Line[Category.EXPENSE.length];
        int n = 0;
        for (int c = 0; c < Category.EXPENSE.length; c++) {
            String code = Category.EXPENSE[c];
            if (Category.TRANSFER_OUT.equals(code) || hasBudget(d.budgets, code)) {
                continue;
            }
            Line l = line(d, code, 0, null);
            if (l.usual >= 5000) {
                found[n++] = l;
            }
        }
        Line[] result = new Line[n];
        for (int i = 0; i < n; i++) {
            result[i] = found[i];
        }
        for (int i = 1; i < n; i++) {
            Line key = result[i];
            int j = i - 1;
            while (j >= 0 && result[j].usual < key.usual) {
                result[j + 1] = result[j];
                j--;
            }
            result[j + 1] = key;
        }
        return result;
    }

    /** One category this month without a limit: what is used, the usual month and the forecast (for what-if). */
    public static Line forCategory(UserData d, String category) {
        return line(d, category, 0, null);
    }

    private static boolean hasBudget(Budget[] budgets, String category) {
        for (int i = 0; i < budgets.length; i++) {
            if (budgets[i].getCategory().equals(category) && budgets[i].getLimitSen() > 0) {
                return true;
            }
        }
        return false;
    }

    private static Line line(UserData d, String category, long limit, BudgetAlerts.Status status) {
        Line l = new Line();
        YearMonth month = YearMonth.from(d.today);
        int day = d.today.getDayOfMonth();
        int daysLeft = month.lengthOfMonth() - day + 1;
        l.category = category;
        l.limit = limit;
        l.used = spent(d, category, month.atDay(1), d.today);
        l.left = limit - l.used;
        l.perDay = limit > 0 ? Math.max(0, l.left) / daysLeft : 0;
        l.pace = l.used / day;
        if (limit > 0 && l.left > 0 && l.pace > 0) {
            long days = (l.left + l.pace - 1) / l.pace;
            LocalDate out = d.today.plusDays(days);
            if (!out.isAfter(month.atEndOfMonth())) {
                l.runOut = out.toString();
            }
        }
        long total = 0;
        int months = 0;
        for (int back = 1; back <= 3; back++) {
            YearMonth m = month.minusMonths(back);
            if (d.insights.spentBetween(m.atDay(1), m.atEndOfMonth()) <= 0) {
                continue;
            }
            total += spent(d, category, m.atDay(1), m.atEndOfMonth());
            months++;
        }
        l.usual = months == 0 ? 0 : total / months;
        l.suggested = l.usual <= 0 ? 0 : (l.usual + 999) / 1000 * 1000;
        if (status != null) {
            l.percent = status.percent;
            l.level = status.level;
            l.forecast = status.forecast;
        } else {
            l.forecast = l.used * month.lengthOfMonth() / day;
        }
        return l;
    }

    private static long spent(UserData d, String category, LocalDate from, LocalDate to) {
        long sum = 0;
        for (int i = 0; i < d.mine.length; i++) {
            LocalDate when = Forecast.expenseDate(d.mine[i]);
            if (when != null && category.equals(d.mine[i].getCategory()) && !when.isBefore(from) && !when.isAfter(to)) {
                sum += d.mine[i].getAmountSen();
            }
        }
        return sum;
    }
}
