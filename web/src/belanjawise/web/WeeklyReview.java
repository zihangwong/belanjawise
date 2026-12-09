package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.Money;
import belanjawise.Transaction;

/**
 * The weekly review: the last 7 days (today included) against the 7 days before, worked out in Java
 * from the user's payments. Totals, the categories that moved most, the biggest payment, days without
 * spending and money received; also as plain text the user can download and keep.
 */
public class WeeklyReview {

    /** First day of this week (today - 6). */
    public LocalDate from;
    /** Today. */
    public LocalDate to;
    /** Spent this week. */
    public long spent;
    /** Spent in the 7 days before. */
    public long lastWeek;
    /** Payments this week. */
    public int payments;
    /** Payments in the 7 days before. */
    public int lastPayments;
    /** Money received this week (refunds included). */
    public long received;
    /** Spent per category this week, in the order of Category.EXPENSE. */
    public long[] byCategory = new long[Category.EXPENSE.length];
    /** Spent per category the week before. */
    public long[] lastByCategory = new long[Category.EXPENSE.length];
    /** The biggest payment this week, or null. */
    public Transaction biggest;
    /** Days this week without any spending. */
    public int noSpendDays;

    /** The review for the 7 days ending at d.today. */
    public static WeeklyReview of(UserData d) {
        WeeklyReview w = new WeeklyReview();
        w.to = d.today;
        w.from = d.today.minusDays(6);
        LocalDate lastFrom = w.from.minusDays(7);
        boolean[] spentOn = new boolean[7];
        for (int i = 0; i < d.mine.length; i++) {
            Transaction t = d.mine[i];
            if (t == null || t.getDate() == null) {
                continue;
            }
            LocalDate when;
            try {
                when = LocalDate.parse(t.getDate());
            } catch (RuntimeException e) {
                continue;
            }
            boolean thisWeek = !when.isBefore(w.from) && !when.isAfter(w.to);
            boolean weekBefore = !when.isBefore(lastFrom) && when.isBefore(w.from);
            if ("INCOME".equals(t.getType()) && thisWeek) {
                w.received += t.getAmountSen();
            }
            if (!"EXPENSE".equals(t.getType()) || !(thisWeek || weekBefore)) {
                continue;
            }
            int c = indexOf(t.getCategory());
            if (thisWeek) {
                w.spent += t.getAmountSen();
                w.payments++;
                if (c >= 0) {
                    w.byCategory[c] += t.getAmountSen();
                }
                spentOn[(int) (when.toEpochDay() - w.from.toEpochDay())] = true;
                if (w.biggest == null || t.getAmountSen() > w.biggest.getAmountSen()) {
                    w.biggest = t;
                }
            } else {
                w.lastWeek += t.getAmountSen();
                w.lastPayments++;
                if (c >= 0) {
                    w.lastByCategory[c] += t.getAmountSen();
                }
            }
        }
        for (int i = 0; i < 7; i++) {
            if (!spentOn[i]) {
                w.noSpendDays++;
            }
        }
        return w;
    }

    /** Percent change from the week before (0 when there was nothing the week before). */
    public long changePercent() {
        return lastWeek <= 0 ? 0 : (spent - lastWeek) * 100 / lastWeek;
    }

    /**
     * Category positions sorted by how much they moved (up or down) against the week before, biggest
     * move first; only categories that moved.
     */
    public int[] movers() {
        int[] order = new int[byCategory.length];
        int n = 0;
        for (int c = 0; c < byCategory.length; c++) {
            long move = Math.abs(byCategory[c] - lastByCategory[c]);
            if (move == 0) {
                continue;
            }
            int j = n++;
            while (j > 0 && Math.abs(byCategory[order[j - 1]] - lastByCategory[order[j - 1]]) < move) {
                order[j] = order[j - 1];
                j--;
            }
            order[j] = c;
        }
        int[] result = new int[n];
        for (int i = 0; i < n; i++) {
            result[i] = order[i];
        }
        return result;
    }

    /** One sentence for the week, from the numbers above. */
    public String verdict(String lang) {
        if (spent == 0 && lastWeek == 0) {
            return I18n.t(lang, "No spending recorded in the last two weeks.");
        }
        if (lastWeek == 0) {
            return I18n.t(lang, "You spent {0} this week, across {1} payments.", Money.format(spent), payments);
        }
        long pct = Math.abs(changePercent());
        if (spent > lastWeek) {
            return I18n.t(lang, "You spent {0} this week, {1}% more than the week before ({2}).", Money.format(spent), pct,
                    Money.format(lastWeek));
        }
        if (spent < lastWeek) {
            return I18n.t(lang, "You spent {0} this week, {1}% less than the week before ({2}).", Money.format(spent), pct,
                    Money.format(lastWeek));
        }
        return I18n.t(lang, "You spent {0} this week, the same as the week before.", Money.format(spent));
    }

    /** The review as plain text, for the download. */
    public String text(String lang) {
        StringBuilder b = new StringBuilder("BelanjaWise - ").append(I18n.t(lang, "Weekly review")).append(' ')
                .append(from).append(" - ").append(to).append("\n\n").append(verdict(lang)).append("\n\n");
        b.append(I18n.t(lang, "Payments")).append(": ").append(payments).append(" (").append(lastPayments).append(")\n");
        b.append(I18n.t(lang, "Received")).append(": ").append(Money.format(received)).append('\n');
        b.append(I18n.t(lang, "Days without spending")).append(": ").append(noSpendDays).append(" / 7\n");
        if (biggest != null) {
            b.append(I18n.t(lang, "Biggest payment")).append(": ").append(Money.format(biggest.getAmountSen())).append(' ')
                    .append(biggest.getDescription()).append(" (").append(biggest.getDate()).append(")\n");
        }
        b.append('\n').append(I18n.t(lang, "By category")).append(" (").append(I18n.t(lang, "this week")).append(" / ")
                .append(I18n.t(lang, "week before")).append("):\n");
        for (int c = 0; c < byCategory.length; c++) {
            if (byCategory[c] > 0 || lastByCategory[c] > 0) {
                b.append("- ").append(I18n.category(lang, Category.EXPENSE[c])).append(": ").append(Money.format(byCategory[c]))
                        .append(" / ").append(Money.format(lastByCategory[c])).append('\n');
            }
        }
        return b.toString();
    }

    private static int indexOf(String category) {
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            if (Category.EXPENSE[i].equals(category)) {
                return i;
            }
        }
        return -1;
    }
}
