package belanjawise;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * A savings goal: a name, a target amount, how much is saved so far and an optional deadline. It also
 * remembers how much was put aside in the latest month, so "Safe to spend" can reserve only what
 * this month still needs. Amounts are in sen.
 */
public class Goal {

    private final int id;
    private final String username;
    private String name;
    private long targetSen;
    private long savedSen;
    private String deadline;
    private String savedMonth;
    private long savedThisMonthSen;

    /**
     * @param deadline   yyyy-MM-dd, or "" for none
     * @param savedMonth the yyyy-MM month savedThisMonthSen belongs to, or ""
     */
    public Goal(int id, String username, String name, long targetSen, long savedSen, String deadline, String savedMonth,
                long savedThisMonthSen) {
        this.id = id;
        this.username = username;
        this.name = name;
        this.targetSen = targetSen;
        this.savedSen = Math.max(0, savedSen);
        this.deadline = deadline == null ? "" : deadline;
        this.savedMonth = savedMonth == null ? "" : savedMonth;
        this.savedThisMonthSen = savedThisMonthSen;
    }

    /** The goal's id. */
    public int getId() {
        return id;
    }

    /** The owner. */
    public String getUsername() {
        return username;
    }

    /** The goal's name, e.g. "Laptop". */
    public String getName() {
        return name;
    }

    /** The amount to reach, in sen. */
    public long getTargetSen() {
        return targetSen;
    }

    /** How much is saved so far, in sen. */
    public long getSavedSen() {
        return savedSen;
    }

    /** The deadline as yyyy-MM-dd, or "" when there is none. */
    public String getDeadline() {
        return deadline;
    }

    /** Changes the name, target and deadline (the caller checks them). */
    public void update(String name, long targetSen, String deadline) {
        this.name = name;
        this.targetSen = targetSen;
        this.deadline = deadline == null ? "" : deadline;
    }

    /**
     * Puts money aside (or takes it out, when sen is negative) in the given month. The saved total
     * never goes below 0.
     */
    public void addSaved(long sen, String month) {
        if (!month.equals(savedMonth)) {
            savedMonth = month;
            savedThisMonthSen = 0;
        }
        long before = savedSen;
        savedSen = Math.max(0, savedSen + sen);
        savedThisMonthSen += savedSen - before;
    }

    /** How much was put aside in this yyyy-MM month (0 for any other month). */
    public long savedIn(String month) {
        return month.equals(savedMonth) ? savedThisMonthSen : 0;
    }

    /** What is still missing to reach the target, in sen (0 when reached). */
    public long remainingSen() {
        return Math.max(0, targetSen - savedSen);
    }

    /** True when the target is reached. */
    public boolean isReached() {
        return savedSen >= targetSen;
    }

    /** Percent of the target saved, 0 to 100. */
    public int percent() {
        return targetSen <= 0 ? 100 : (int) Math.min(100, savedSen * 100 / targetSen);
    }

    /**
     * How much to put aside each month from now to reach the target by the deadline (this month
     * counts), rounded up to the sen. 0 when the goal is reached or has no deadline. A deadline in the
     * past asks for everything still missing now.
     */
    public long monthlyNeeded(LocalDate today) {
        int months = monthsLeft(today);
        if (isReached() || months <= 0) {
            return 0;
        }
        return (remainingSen() + months - 1) / months;
    }

    /**
     * Months from today's month to the deadline's month, both counted (a deadline later this month is
     * 1; a deadline in the past is 1, so the rest is due now). 0 when there is no deadline.
     */
    public int monthsLeft(LocalDate today) {
        if (deadline.isEmpty()) {
            return 0;
        }
        try {
            YearMonth end = YearMonth.from(LocalDate.parse(deadline));
            YearMonth now = YearMonth.from(today);
            long months = (end.getYear() - now.getYear()) * 12L + end.getMonthValue() - now.getMonthValue() + 1;
            return (int) Math.max(1, months);
        } catch (DateTimeParseException e) {
            return 0;
        }
    }

    /** The goals.txt line: id|username|name|targetSen|savedSen|deadline|savedMonth|savedThisMonthSen. */
    public String toFileLine() {
        return id + "|" + Transaction.sanitize(username) + "|" + Transaction.sanitize(name) + "|" + targetSen + "|" + savedSen
                + "|" + deadline + "|" + savedMonth + "|" + savedThisMonthSen;
    }
}
