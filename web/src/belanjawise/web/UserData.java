package belanjawise.web;

import java.time.LocalDate;

import belanjawise.Budget;
import belanjawise.Goal;
import belanjawise.Transaction;

/**
 * Everything the detectors and planners read about one user, gathered once per page: the user's
 * transactions, today, the monthly income they set, their budgets and savings goals, and the
 * findings they already answered. Insights (totals, habits, subscriptions) is worked out once here.
 */
public class UserData {

    /** The user. */
    public final String username;
    /** All of the user's transactions. */
    public final Transaction[] mine;
    /** Today. */
    public final LocalDate today;
    /** The monthly income set in Settings, in sen (0 = not set). */
    public final long income;
    /** The monthly savings target set on Planning, in sen (Profile.NOT_SET = not set). */
    public final long savingsTarget;
    /** The monthly spending limit set on Planning, in sen (0 = not set). */
    public final long spendingLimit;
    /** The user's monthly budgets. */
    public final Budget[] budgets;
    /** The user's savings goals. */
    public final Goal[] goals;
    /** Totals, habits and subscriptions from the transactions. */
    public final Insights insights;
    private final ReviewStore reviews;
    private Forecast forecast;
    private SafeToSpend safe;

    /**
     * @param reviews the answered findings, or null when none are stored
     */
    public UserData(String username, Transaction[] mine, LocalDate today, long income, Budget[] budgets, Goal[] goals,
                    ReviewStore reviews) {
        this(username, mine, today, income, -1, budgets, goals, reviews);
    }

    /**
     * @param savingsTarget the monthly savings target in sen, or -1 when not set
     * @param reviews       the answered findings, or null when none are stored
     */
    public UserData(String username, Transaction[] mine, LocalDate today, long income, long savingsTarget, Budget[] budgets,
                    Goal[] goals, ReviewStore reviews) {
        this(username, mine, today, income, savingsTarget, 0, budgets, goals, reviews);
    }

    /**
     * @param spendingLimit the monthly spending limit in sen, or 0 when not set
     * @param reviews       the answered findings, or null when none are stored
     */
    public UserData(String username, Transaction[] mine, LocalDate today, long income, long savingsTarget, long spendingLimit,
                    Budget[] budgets, Goal[] goals, ReviewStore reviews) {
        this.username = username;
        this.savingsTarget = savingsTarget;
        this.spendingLimit = spendingLimit;
        this.mine = mine == null ? new Transaction[0] : mine;
        this.today = today;
        this.income = income;
        this.budgets = budgets == null ? new Budget[0] : budgets;
        this.goals = goals == null ? new Goal[0] : goals;
        this.reviews = reviews;
        this.insights = new Insights(this.mine, today);
    }

    /** This month's forecast (worked out on first use). */
    public Forecast forecast() {
        if (forecast == null) {
            forecast = Forecast.of(this);
        }
        return forecast;
    }

    /** This month's safe-to-spend amount (worked out on first use). */
    public SafeToSpend safeToSpend() {
        if (safe == null) {
            safe = SafeToSpend.of(this, forecast());
        }
        return safe;
    }

    /** True when the user already answered the finding with this key. */
    public boolean dismissed(String key) {
        return reviews != null && reviews.isDismissed(username, key);
    }

    /** The user's transaction with this id, or null. */
    public Transaction find(int id) {
        for (int i = 0; i < mine.length; i++) {
            if (mine[i] != null && mine[i].getId() == id) {
                return mine[i];
            }
        }
        return null;
    }
}
