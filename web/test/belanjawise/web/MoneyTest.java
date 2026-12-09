package belanjawise.web;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;

import belanjawise.AccountStore;
import belanjawise.BalanceChange;
import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.Income;
import belanjawise.InvalidInputException;
import belanjawise.MoneyAccount;
import belanjawise.MoneyMoves;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import belanjawise.TransferDirection;
import belanjawise.Transfer;

/**
 * Tests for Unified Money: reading the direction of own-account transfers, the balances worked out
 * from confirmed amounts and notifications (transfers never change the total, nothing counted twice,
 * credit cards left out), reconciling, the trend, and the ledger's files. No internet.
 */
public class MoneyTest {

    private static int passed = 0;
    private static int failed = 0;

    /** Runs every check. */
    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("bw-money-test").toFile();
        try {
            directions();
            store();
            balances();
            bothSidesAndCards();
            ledger(dir);
        } finally {
            deleteAll(dir);
        }
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void directions() {
        String tng = PaymentApp.TNG;
        String mae = PaymentApp.MAE;
        check("wallet reloaded via a bank is in",
                MoneyMoves.IN.equals(TransferDirection.of("Your eWallet has been reloaded with RM50.00 via Maybank", tng)));
        check("other side is Maybank MAE",
                mae.equals(TransferDirection.counterpart("Your eWallet has been reloaded with RM50.00 via Maybank", tng)));
        check("bank reload to a wallet is out",
                MoneyMoves.OUT.equals(TransferDirection.of("You have successfully reloaded RM50.00 to Touch 'n Go eWallet", mae)));
        check("other side is Touch 'n Go",
                tng.equals(TransferDirection.counterpart("You have successfully reloaded RM50.00 to Touch 'n Go eWallet", mae)));
        check("transfer to own account is out", MoneyMoves.OUT.equals(TransferDirection.of("Transfer to own account successful",
                mae)));
        check("received from own account is in", MoneyMoves.IN.equals(TransferDirection.of("Received RM100.00 from own account",
                PaymentApp.CIMB)));
        check("plain top up says nothing", TransferDirection.of("Top up RM30.00 successful", tng) == null);
        check("Malay 'ke' is out", MoneyMoves.OUT.equals(TransferDirection.of("Pindahan RM50.00 ke Touch 'n Go berjaya", mae)));
        check("Chinese 'from' is in", MoneyMoves.IN.equals(TransferDirection.of("您已从 Maybank 转入 RM50.00", tng)));
        check("GO+ stays inside Touch 'n Go", tng.equals(TransferDirection.counterpart("GO+ cash out of RM100.00 to eWallet balance",
                tng)));
        check("credit card is the card side", MoneyMoves.CARD_SIDE.equals(TransferDirection.counterpart(
                "Payment of RM500.00 to your credit card ending 1234", mae)));
        check("Boost Juice is not a wallet", TransferDirection.counterpart("Paid RM15.00 to Boost Juice Bars", tng).isEmpty());
        check("the source's own name is not the other side",
                TransferDirection.counterpart("Touch 'n Go eWallet reload successful", tng).isEmpty());
    }

    private static void store() throws Exception {
        AccountStore s = new AccountStore();
        MoneyAccount wallet = s.create(MoneyAccount.EWALLET, "amir", "TNG wallet", PaymentApp.TNG, 10000, "2026-12-01", 0);
        check("wallet kind", "EWALLET".equals(wallet.getKind()) && wallet.transfersUsuallyComeIn());
        MoneyAccount bank = s.create(MoneyAccount.BANK, "amir", "Maybank", PaymentApp.MAE, 100000, "2026-12-01", 0);
        check("bank kind", "BANK".equals(bank.getKind()) && !bank.transfersUsuallyComeIn());
        MoneyAccount cash = s.create(MoneyAccount.CASH, "amir", "Cash", "", 5000, "2026-12-01", 0);
        check("cash follows manual entries", PaymentApp.MANUAL.equals(cash.getApp()));
        throwsInput("one account per app", () -> s.create(MoneyAccount.EWALLET, "amir", "Again", PaymentApp.TNG, 0, "2026-12-01", 0));
        throwsInput("bank needs a bank app", () -> s.create(MoneyAccount.BANK, "amir", "X", PaymentApp.GRABPAY, 0, "2026-12-01", 0));
        throwsInput("wallet needs a wallet app", () -> s.create(MoneyAccount.EWALLET, "amir", "X", PaymentApp.CIMB, 0, "2026-12-01",
                0));
        throwsInput("blank name", () -> s.create(MoneyAccount.BANK, "amir", " ", PaymentApp.CIMB, 0, "2026-12-01", 0));
        throwsInput("negative balance", () -> s.create(MoneyAccount.BANK, "amir", "C", PaymentApp.CIMB, -1, "2026-12-01", 0));
        throwsInput("unknown kind", () -> MoneyAccount.create("GOLD", 9, "amir", "X", "", 0, "2026-12-01", 0));
        check("account without an app is allowed", s.create(MoneyAccount.BANK, "amir", "Savings", "", 0, "2026-12-01", 0) != null);
        check("other users can use the same app", s.create(MoneyAccount.EWALLET, "siti", "TNG", PaymentApp.TNG, 0, "2026-12-01", 0)
                != null);
        check("for app", s.forApp("amir", PaymentApp.MAE) == bank && s.forApp("amir", PaymentApp.CIMB) == null);
        check("delete", s.delete(bank.getId(), "amir") && s.forUser("amir").length == 3);
        check("delete all for user", s.deleteAllForUser("amir") == 3 && s.forUser("siti").length == 1);
    }

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static MoneyAccount[] threeAccounts() throws InvalidInputException {
        AccountStore s = new AccountStore();
        s.create(MoneyAccount.EWALLET, "amir", "TNG", PaymentApp.TNG, 10000, "2026-12-01", 5);
        s.create(MoneyAccount.BANK, "amir", "Maybank", PaymentApp.MAE, 100000, "2026-12-01", 5);
        s.create(MoneyAccount.CASH, "amir", "Cash", "", 5000, "2026-12-01", 5);
        return s.forUser("amir");
    }

    private static void balances() throws Exception {
        MoneyAccount[] acc = threeAccounts();
        Transaction[] mine = {
            new Expense(4, "amir", "2026-12-01", 999, Category.FOOD, "Before confirming", PaymentApp.TNG),
            new Expense(6, "amir", "2026-12-02", 1000, Category.FOOD, "KFC", PaymentApp.TNG),
            new Income(7, "amir", "2026-12-03", 300000, Category.OTHER_INCOME, "Salary", PaymentApp.MAE),
            new Transfer(8, "amir", "2026-12-04", 5000, Category.INTERNAL, "Reload from MAE", PaymentApp.TNG),
            new Expense(9, "amir", "2026-12-05", 500, Category.FOOD, "Nasi lemak", PaymentApp.MANUAL),
            new Expense(10, "amir", "2026-12-06", 2000, Category.SHOPPING, "Shopee", PaymentApp.SHOPEEPAY),
            new Transfer(11, "amir", "2026-12-07", 10000, Category.INTERNAL, "GO+", PaymentApp.TNG),
            new Expense(12, "amir", "2026-12-20", 777, Category.FOOD, "Future", PaymentApp.TNG),
        };
        UnifiedMoney m = UnifiedMoney.of(acc, mine, new MoneyMoves(), TODAY);
        check("wallet: 100 - 10 + 50 reload = 140, got " + m.accounts[0].balance, m.accounts[0].balance == 14000);
        check("bank: 1000 + 3000 salary - 50 reload = 3950", m.accounts[1].balance == 395000);
        check("cash: 50 - 5 by hand = 45", m.accounts[2].balance == 4500);
        check("total", m.total == 14000 + 395000 + 4500);
        check("estimated after notifications", m.anyEstimated && m.accounts[0].estimated && m.accounts[0].changes == 2);
        check("newest change first", m.accounts[0].recent[0].transaction.getId() == 8);
        check("app without an account changes nothing", m.total == 10000 + 100000 + 5000 - 1000 + 300000 - 500);
        check("trend ends at today's total", m.trend[UnifiedMoney.TREND_DAYS - 1] == m.total
                && TODAY.toString().equals(m.trendDays[UnifiedMoney.TREND_DAYS - 1]));
        int dec3 = UnifiedMoney.TREND_DAYS - 1 - 7;
        check("trend before the salary was 3000 lower", m.trend[dec3 - 1] == m.trend[dec3] - 300000);
        check("trend undoes payments made before confirming too", m.trend[UnifiedMoney.TREND_DAYS - 11]
                == m.trend[UnifiedMoney.TREND_DAYS - 10] + 999);
        UnifiedMoney none = UnifiedMoney.of(acc, new Transaction[0], new MoneyMoves(), TODAY);
        check("no notifications: confirmed", !none.anyEstimated && none.total == 115000);
    }

    private static void bothSidesAndCards() throws Exception {
        MoneyAccount[] acc = threeAccounts();
        MoneyMoves moves = new MoneyMoves();
        Transaction[] mine = {
            new Transfer(20, "amir", "2026-12-04", 5000, Category.INTERNAL, "Touch 'n Go", PaymentApp.MAE),
            new Transfer(21, "amir", "2026-12-04", 5000, Category.INTERNAL, "Maybank", PaymentApp.TNG),
            new Expense(22, "amir", "2026-12-05", 20000, Category.SHOPPING, "Lazada", PaymentApp.MAE),
            new Transfer(23, "amir", "2026-12-06", 30000, Category.INTERNAL, "Credit card payment", PaymentApp.MAE),
            new Income(24, "amir", "2026-12-07", 30000, Category.TRANSFER_IN, "Payment for credit card", PaymentApp.MAE),
        };
        moves.record(20, "amir", MoneyMoves.OUT, PaymentApp.TNG);
        moves.record(21, "amir", MoneyMoves.IN, PaymentApp.MAE);
        moves.record(22, "amir", MoneyMoves.CARD, "");
        moves.record(23, "amir", MoneyMoves.OUT, MoneyMoves.CARD_SIDE);
        moves.record(24, "amir", MoneyMoves.CARD, "");
        UnifiedMoney m = UnifiedMoney.of(acc, mine, moves, TODAY);
        check("both sides: wallet +50 once, got " + m.accounts[0].balance, m.accounts[0].balance == 15000);
        check("both sides: bank -50 once, then -300 card bill", m.accounts[1].balance == 100000 - 5000 - 30000);
        check("own transfers do not change the total, card bill does", m.total == 115000 - 30000);
        check("card purchase and card side change nothing", m.accounts[1].changes == 2);

        MoneyMoves none = new MoneyMoves();
        Transaction[] oneSide = {new Transfer(30, "amir", "2026-12-04", 5000, Category.INTERNAL, "Touch 'n Go", PaymentApp.MAE)};
        UnifiedMoney one = UnifiedMoney.of(acc, oneSide, none, TODAY);
        check("one side only: the other account still gets it", one.accounts[0].balance == 15000
                && one.accounts[1].balance == 95000 && one.total == 115000);
        Transaction[] unknown = {new Transfer(31, "amir", "2026-12-04", 5000, Category.INTERNAL, "Touch 'n Go", PaymentApp.TNG)};
        UnifiedMoney u = UnifiedMoney.of(acc, unknown, none, TODAY);
        check("reload from somewhere unknown counts as untracked", u.untracked == 1 && u.accounts[0].balance == 15000);
    }

    private static void ledger(File root) throws Exception {
        File dir = new File(root, "ledger");
        dir.mkdirs();
        String config = new File(dir, "config.txt").getPath();
        WebLedger l = new WebLedger(dir.getPath(), config);
        check("register", l.register("amir", "amirpass1", "") == null);
        l.addExpense("amir", "Before", 1000, LocalDate.now().toString(), PaymentApp.TNG, Category.FOOD);
        check("add wallet", l.addAccount("amir", MoneyAccount.EWALLET, PaymentApp.TNG, "TNG eWallet", "100") == null);
        check("add bank", l.addAccount("amir", MoneyAccount.BANK, PaymentApp.MAE, "Maybank", "RM1,000.00") == null);
        check("add cash with zero", l.addAccount("amir", MoneyAccount.CASH, "", "Cash", "0") == null);
        check("bad balance refused", l.addAccount("amir", MoneyAccount.BANK, PaymentApp.CIMB, "CIMB", "abc") != null);
        check("same app refused", l.addAccount("amir", MoneyAccount.EWALLET, PaymentApp.TNG, "Again", "5") != null);
        UnifiedMoney start = l.money("amir");
        check("earlier payments do not change the new balances", start.total == 110000 && !start.anyEstimated);

        String today = LocalDate.now().toString();
        l.importEach("amir", "Touch 'n Go eWallet: Your eWallet has been reloaded with RM50.00 via Maybank", today,
                PaymentApp.TNG);
        l.importEach("amir", "Touch 'n Go eWallet: Payment of RM8.90 at TEALIVE successful", today, PaymentApp.TNG);
        UnifiedMoney after = l.money("amir");
        check("reload moved money from the bank to the wallet", after.accounts[0].balance == 10000 + 5000 - 890
                && after.accounts[1].balance == 100000 - 5000);
        check("the total only fell by the payment", after.total == 110000 - 890 && after.anyEstimated);
        check("direction was kept", l.moneyMoves().size() == 1);

        int walletId = after.accounts[0].account.getId();
        String[] problem = new String[1];
        BalanceChange change = l.reconcile("amir", walletId, "140.00", "TNG", problem);
        check("reconciled", change != null && change.getEstimatedSen() == 14110 && change.getActualSen() == 14000
                && change.difference() == -110);
        UnifiedMoney fixed = l.money("amir");
        check("confirmed again", fixed.accounts[0].balance == 14000 && !fixed.accounts[0].estimated
                && "TNG".equals(fixed.accounts[0].account.getName()));
        check("bad reconcile", l.reconcile("amir", walletId, "x", "", problem) == null && problem[0] != null);
        check("history newest first", l.balanceLog().forUser("amir")[0].getKind().equals(BalanceChange.RECONCILED)
                && l.balanceLog().forUser("amir").length == 4);

        Transaction dup = l.addExpense("amir", "TEALIVE", 890, today, PaymentApp.TNG, Category.FOOD);
        check("duplicate lowers the estimate", l.money("amir").accounts[0].balance == 14000 - 890);
        l.delete("amir", dup.getId());
        check("deleting the duplicate puts it back", l.money("amir").accounts[0].balance == 14000);

        WebLedger again = new WebLedger(dir.getPath(), config);
        UnifiedMoney reloaded = again.money("amir");
        check("accounts survive a restart", reloaded.accounts.length == 3 && reloaded.total == fixed.total);
        check("history survives a restart", again.balanceLog().forUser("amir").length == 4);
        check("delete account", again.deleteAccount("amir", walletId) && again.money("amir").accounts.length == 2
                && again.balanceLog().forUser("amir").length == 2);
        check("another user's account cannot be deleted", !again.deleteAccount("siti", walletId));
    }

    private interface Block {
        void run() throws Exception;
    }

    private static void throwsInput(String name, Block b) {
        try {
            b.run();
            check(name + " (no exception)", false);
        } catch (InvalidInputException e) {
            check(name, true);
        } catch (Exception e) {
            check(name + " (" + e + ")", false);
        }
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAILED: " + name);
        }
    }

    private static void deleteAll(File f) {
        File[] children = f.listFiles();
        for (int i = 0; children != null && i < children.length; i++) {
            deleteAll(children[i]);
        }
        f.delete();
    }
}
