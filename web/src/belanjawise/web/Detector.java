package belanjawise.web;

import belanjawise.Money;
import belanjawise.Transaction;

/**
 * Looks through one user's data for one kind of problem or pattern, and reports what it finds as
 * Findings. Abstract parent of the detectors (duplicates, transfers recorded wrongly, small
 * payments that add up, unusual payments, categories that creep up, budgets, income, subscriptions):
 * each subclass decides what to look for (polymorphism), and Findings runs them all.
 */
public abstract class Detector {

    /** Short name of what this detector looks for, e.g. "duplicate". */
    public abstract String kind();

    /**
     * The findings for this user, with texts in the given language. Never null; empty when there is
     * nothing to say. Findings the user dismissed are left out by Findings, not here.
     */
    public abstract Finding[] detect(UserData data, String lang);

    /** The texts in the user's language. */
    protected static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    /** RM amount text, e.g. "RM12.50". */
    protected static String rm(long sen) {
        return Money.format(sen);
    }

    /** The first n findings (or all of them when there are fewer). */
    protected static Finding[] first(Finding[] found, int count, int n) {
        Finding[] out = new Finding[Math.min(count, n)];
        for (int i = 0; i < out.length; i++) {
            out[i] = found[i];
        }
        return out;
    }

    /** True for an expense (spending), the only type most detectors look at. */
    protected static boolean isExpense(Transaction t) {
        return t != null && "EXPENSE".equals(t.getType()) && t.getDate() != null;
    }
}
