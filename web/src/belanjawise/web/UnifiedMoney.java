package belanjawise.web;

import java.time.LocalDate;

import belanjawise.MoneyAccount;
import belanjawise.MoneyMoves;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import belanjawise.TransferDirection;

/**
 * All of one user's money in one place, worked out in Java from what the user confirmed and the
 * payment notifications since (BelanjaWise never reads a bank's live balance).
 *
 * Each account's balance is its last confirmed balance plus the effect of every later transaction
 * from that account's app: a payment takes money out, money received or a refund puts it in. An
 * own-account transfer takes money out of one account and puts it into the other, so the total does
 * not change; when both sides sent a notification, each side moves only its own account, so nothing
 * is counted twice. A credit card payment changes no balance until the card bill is paid. Because the
 * balances are worked out again on every page from the saved transactions, deleting a duplicate or
 * fixing a transaction fixes the balance too.
 */
public class UnifiedMoney {

    /** Days in the trend. */
    public static final int TREND_DAYS = 30;

    /** One account with its balance now. */
    public static class AccountView {
        /** The account. */
        public MoneyAccount account;
        /** Its balance now: confirmed plus the changes since. */
        public long balance;
        /** True when notifications changed it since the user confirmed it. */
        public boolean estimated;
        /** How many transactions changed it since it was confirmed. */
        public int changes;
        /** The latest changes since it was confirmed, newest first (up to 5). */
        public Change[] recent = new Change[0];
    }

    /** One transaction's effect on one account. */
    public static class Change {
        /** The transaction. */
        public Transaction transaction;
        /** Money in (positive) or out (negative), in sen. */
        public long amount;
        /** For a transfer, the app on the other side ("" when unknown). */
        public String otherApp = "";
    }

    /** Each account, in the order they were added. */
    public AccountView[] accounts = new AccountView[0];
    /** The sum of all balances. */
    public long total;
    /** True when at least one balance is an estimate. */
    public boolean anyEstimated;
    /** The estimated total at the end of each of the last TREND_DAYS days, oldest first (today last). */
    public long[] trend = new long[0];
    /** The days of the trend, yyyy-MM-dd. */
    public String[] trendDays = new String[0];
    /** Transfers in which money came from, or went to, an app that has no account here (count). */
    public int untracked;

    /** Works out every balance for this user. */
    public static UnifiedMoney of(MoneyAccount[] accounts, Transaction[] mine, MoneyMoves moves, LocalDate today) {
        UnifiedMoney m = new UnifiedMoney();
        int n = accounts == null ? 0 : accounts.length;
        Transaction[] all = mine == null ? new Transaction[0] : mine;
        m.accounts = new AccountView[n];
        Change[][] recent = new Change[n][5];
        int[] recentCount = new int[n];
        for (int a = 0; a < n; a++) {
            m.accounts[a] = new AccountView();
            m.accounts[a].account = accounts[a];
            m.accounts[a].balance = accounts[a].getConfirmedSen();
        }
        String todayText = today.toString();
        long[] perDayEffect = new long[TREND_DAYS];
        LocalDate firstDay = today.minusDays(TREND_DAYS - 1);
        int[] idx = new int[2];
        long[] amt = new long[2];
        Transaction[] sorted = WebServer.newestFirst(all);
        for (int i = sorted.length - 1; i >= 0; i--) {
            Transaction t = sorted[i];
            if (t.getDate() == null || t.getDate().compareTo(todayText) > 0) {
                continue;
            }
            int count = effects(t, accounts, moves, all, idx, amt);
            if (count < 0) {
                m.untracked++;
                count = -count - 1;
            }
            for (int k = 0; k < count; k++) {
                AccountView v = m.accounts[idx[k]];
                if (v.account.isAfterConfirmation(t)) {
                    v.balance += amt[k];
                    v.changes++;
                    v.estimated = true;
                    Change c = new Change();
                    c.transaction = t;
                    c.amount = amt[k];
                    c.otherApp = "TRANSFER".equals(t.getType()) ? otherSide(t, moves) : "";
                    // newest first: shift down and put this one on top
                    for (int r = Math.min(recentCount[idx[k]], 4); r > 0; r--) {
                        recent[idx[k]][r] = recent[idx[k]][r - 1];
                    }
                    recent[idx[k]][0] = c;
                    recentCount[idx[k]] = Math.min(5, recentCount[idx[k]] + 1);
                }
                // the trend undoes every transaction after a day, confirmed or not
                LocalDate when = LocalDate.parse(t.getDate());
                if (!when.isBefore(firstDay)) {
                    perDayEffect[(int) (when.toEpochDay() - firstDay.toEpochDay())] += amt[k];
                }
            }
        }
        for (int a = 0; a < n; a++) {
            m.total += m.accounts[a].balance;
            m.anyEstimated |= m.accounts[a].estimated;
            m.accounts[a].recent = new Change[recentCount[a]];
            for (int r = 0; r < recentCount[a]; r++) {
                m.accounts[a].recent[r] = recent[a][r];
            }
        }
        m.trend = new long[TREND_DAYS];
        m.trendDays = new String[TREND_DAYS];
        long running = m.total;
        for (int dd = TREND_DAYS - 1; dd >= 0; dd--) {
            m.trend[dd] = running;
            m.trendDays[dd] = firstDay.plusDays(dd).toString();
            running -= perDayEffect[dd];
        }
        return m;
    }

    /**
     * The effect of one transaction: fills idx (account positions) and amt (signed sen) and returns
     * how many accounts it changes (0, 1 or 2). Returns -(count + 1) when the transfer's other side is
     * a bank or wallet that has no account here.
     */
    static int effects(Transaction t, MoneyAccount[] accounts, MoneyMoves moves, Transaction[] mine, int[] idx, long[] amt) {
        int own = ownerOf(accounts, t.getSource());
        String said = moves == null ? null : moves.directionOf(t.getId());
        long amount = t.getAmountSen();
        if (MoneyMoves.CARD.equals(said) && !"TRANSFER".equals(t.getType())) {
            return 0; // paid or refunded with a credit card: no bank or wallet balance changes yet
        }
        if ("EXPENSE".equals(t.getType()) || "INCOME".equals(t.getType())) {
            if (own < 0) {
                return 0;
            }
            idx[0] = own;
            amt[0] = "EXPENSE".equals(t.getType()) ? -amount : amount;
            return 1;
        }
        // an own-account transfer
        String other = otherSide(t, moves);
        String direction = said != null ? said : TransferDirection.of(t.getDescription(), t.getSource());
        if (direction == null) {
            direction = own >= 0 ? (accounts[own].transfersUsuallyComeIn() ? MoneyMoves.IN : MoneyMoves.OUT)
                    : PaymentApp.isBank(t.getSource()) ? MoneyMoves.OUT : MoneyMoves.IN;
        }
        if (MoneyMoves.CARD_SIDE.equals(other)) {
            // paying a credit card bill takes money out; the card's side of it changes no balance here
            if (own < 0 || MoneyMoves.IN.equals(direction)) {
                return 0;
            }
            idx[0] = own;
            amt[0] = -amount;
            return 1;
        }
        if (other.equals(t.getSource())) {
            return 0; // inside one wallet (Touch 'n Go GO+ and its eWallet)
        }
        long signed = MoneyMoves.IN.equals(direction) ? amount : -amount;
        int count = 0;
        if (own >= 0) {
            idx[count] = own;
            amt[count++] = signed;
        }
        int theirs = other.isEmpty() ? -1 : ownerOf(accounts, other);
        if (theirs >= 0 && theirs != own && !hasOtherSide(t, other, mine)) {
            idx[count] = theirs;
            amt[count++] = -signed;
        }
        boolean untracked = !other.isEmpty() && theirs < 0 || other.isEmpty() && own >= 0;
        return untracked && count > 0 ? -(count + 1) : count;
    }

    /** The app on the other side of a transfer: as the notification said, else from the description. */
    static String otherSide(Transaction t, MoneyMoves moves) {
        String other = moves == null ? "" : moves.counterpartOf(t.getId());
        return other.isEmpty() ? TransferDirection.counterpart(t.getDescription(), t.getSource()) : other;
    }

    /**
     * True when the other app sent its own notification for the same move: a transfer from that app,
     * same amount, at most a day apart. Then each notification moves only its own account.
     */
    static boolean hasOtherSide(Transaction t, String otherApp, Transaction[] mine) {
        LocalDate day = LocalDate.parse(t.getDate());
        for (int i = 0; i < mine.length; i++) {
            Transaction o = mine[i];
            if (o != t && o != null && "TRANSFER".equals(o.getType()) && otherApp.equals(o.getSource())
                    && o.getAmountSen() == t.getAmountSen() && o.getDate() != null) {
                long apart = Math.abs(LocalDate.parse(o.getDate()).toEpochDay() - day.toEpochDay());
                if (apart <= 1) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The position of the account for this app, or -1. */
    static int ownerOf(MoneyAccount[] accounts, String app) {
        for (int a = 0; accounts != null && a < accounts.length; a++) {
            if (!accounts[a].getApp().isEmpty() && accounts[a].getApp().equals(app)) {
                return a;
            }
        }
        return -1;
    }

    /** The balance of one account now (used to log the estimate before the user corrects it). */
    public long balanceOf(int accountId) {
        for (int a = 0; a < accounts.length; a++) {
            if (accounts[a].account.getId() == accountId) {
                return accounts[a].balance;
            }
        }
        return 0;
    }
}
