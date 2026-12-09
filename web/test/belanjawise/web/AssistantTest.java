package belanjawise.web;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;

import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.Income;
import belanjawise.PasswordUtil;
import belanjawise.Transaction;
import belanjawise.Transfer;

/**
 * Tests for BelanjaWise 2.0's safety and accuracy parts: the login limit, the phone upload guard,
 * remembered answers, the duplicate and wrong-type detectors, the review list's HTML, password
 * upgrades and savings goals in the ledger. Uses a temporary data folder and never the internet.
 */
public class AssistantTest {

    private static int passed = 0;
    private static int failed = 0;
    private static long clock = 1_800_000_000L;

    /** A login guard with a clock the test can move. */
    private static class TestLoginGuard extends LoginGuard {
        @Override
        long nowSeconds() {
            return clock;
        }
    }

    /** An upload guard with a clock the test can move. */
    private static class TestUploadGuard extends UploadGuard {
        TestUploadGuard(File file) {
            super(file, null);
        }

        @Override
        long nowSeconds() {
            return clock;
        }
    }

    /** Runs every check. */
    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("bw-assistant-test").toFile();
        try {
            loginGuard();
            uploadGuard(dir);
            reviewStore(dir);
            duplicates();
            wrongTypes();
            findingsOrderAndDismissal();
            reviewHtml();
            ledger(dir);
        } finally {
            deleteAll(dir);
        }
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ----- login limit -----

    private static void loginGuard() {
        LoginGuard g = new TestLoginGuard();
        for (int i = 0; i < LoginGuard.MAX_FAILURES - 1; i++) {
            g.failed("Amir");
        }
        check("4 wrong passwords: not locked", !g.isLocked("amir"));
        g.failed("AMIR ");
        check("5th wrong password locks (name case and spaces ignored)", g.isLocked("amir"));
        check("other users are not locked", !g.isLocked("siti"));
        clock += LoginGuard.LOCK_SECONDS + 1;
        check("unlocked after the wait", !g.isLocked("amir"));
        g.failed("amir");
        check("one more failure after the lock does not lock again", !g.isLocked("amir"));
        g.succeeded("amir");
        for (int i = 0; i < LoginGuard.MAX_FAILURES - 1; i++) {
            g.failed("amir");
        }
        check("a correct login cleared the count", !g.isLocked("amir"));
        clock += LoginGuard.WINDOW_SECONDS + 1;
        g.failed("amir");
        check("old failures fall out of the window", !g.isLocked("amir"));
        for (int i = 0; i < 300; i++) {
            g.failed("user" + i);
        }
        check("many names do not break the guard", !g.isLocked("user299"));
        check("null name is safe", !g.isLocked(null));
    }

    // ----- phone uploads -----

    private static void uploadGuard(File dir) throws Exception {
        File file = new File(dir, "upload_keys.txt");
        UploadGuard g = new TestUploadGuard(file);
        check("new key not seen", !g.seen("amir", "k1"));
        check("checking does not remember", !g.seen("amir", "k1"));
        g.remember("amir", "k1");
        check("remembered key is seen", g.seen("amir", "k1"));
        check("same key from another user is not", !g.seen("siti", "k1"));
        check("blank key is never seen", !g.seen("amir", " "));
        g.remember("amir", "");
        check("blank key is not remembered", !g.seen("amir", ""));
        check("null key is safe", !g.seen("amir", null));
        UploadGuard again = new TestUploadGuard(file);
        check("keys survive a restart", again.seen("amir", "k1"));
        clock += UploadGuard.KEEP_SECONDS + 1;
        check("keys expire after a week", !again.seen("amir", "k1"));
        UploadGuard later = new TestUploadGuard(file);
        check("expired keys are not loaded", !later.seen("amir", "k1"));
        g.remember("amir", "a|b");
        check("bar in a key is safe", g.seen("amir", "a|b"));
        String saved = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        check("file lines have three parts", saved.trim().split("\n")[0].split("\\|").length == 3);
    }

    // ----- answered findings -----

    private static void reviewStore(File dir) {
        File file = new File(dir, "reviews.txt");
        int[] pushes = {0};
        ReviewStore r = new ReviewStore(file, () -> pushes[0]++);
        r.dismiss("amir", "dup:1-2");
        r.dismiss("amir", "dup:1-2");
        r.dismiss("amir", "bad|key");
        r.dismiss("amir", " ");
        check("answer remembered", r.isDismissed("amir", "dup:1-2"));
        check("only for that user", !r.isDismissed("siti", "dup:1-2"));
        check("repeats and bad keys ignored", r.size() == 1);
        check("saved once and pushed to the cloud", pushes[0] == 1);
        for (int i = 0; i < 40; i++) {
            r.dismiss("siti", "transfer:" + i);
        }
        ReviewStore loaded = new ReviewStore(file, null);
        check("answers survive a restart", loaded.isDismissed("amir", "dup:1-2") && loaded.isDismissed("siti", "transfer:39"));
        loaded.deleteForUser("siti");
        check("deleting a user's answers", loaded.size() == 1 && !loaded.isDismissed("siti", "transfer:3"));
    }

    // ----- detectors -----

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private static Expense e(int id, String date, long sen, String shop, String app) {
        return new Expense(id, "amir", date, sen, Category.FOOD, shop, app);
    }

    private static UserData data(Transaction[] mine, ReviewStore reviews) {
        return new UserData("amir", mine, TODAY, 0, null, null, reviews);
    }

    private static void duplicates() {
        Transaction[] mine = {
            e(1, "2026-12-08", 890, "TEALIVE SUNWAY", "TNG"),
            e(2, "2026-12-08", 890, "Tealive Sunway", "TNG"),
            e(3, "2026-12-08", 890, "ZUS COFFEE", "TNG"),
            e(4, "2026-12-05", 2500, "Grab", "GRABPAY"),
            e(5, "2026-12-06", 2500, "", "MAE"),
            e(6, "2026-12-01", 1200, "KFC", "TNG"),
            e(7, "2026-12-03", 1200, "KFC", "MAE"),
            e(8, "2026-10-01", 500, "OLD", "TNG"),
            e(9, "2026-10-01", 500, "OLD", "TNG"),
        };
        Finding[] f = new DuplicateDetector().detect(data(mine, null), I18n.EN);
        check("two duplicates found, got " + f.length, f.length == 2);
        check("same shop, same app, same day", has(f, "dup:1-2"));
        check("different shop is not a duplicate", !has(f, "dup:1-3") && !has(f, "dup:2-3"));
        check("bank alert without a shop next day", has(f, "dup:4-5"));
        check("two days apart is not a duplicate", !has(f, "dup:6-7"));
        check("older than two months is not checked", !has(f, "dup:8-9"));
        Finding dup = find(f, "dup:1-2");
        check("evidence names both ids", dup.evidence.contains("#1") && dup.evidence.contains("#2"));
        check("impact is the amount", dup.impact.contains("RM8.90") && dup.impactSen == 890);
        check("ids are kept", dup.txIds.length == 2 && dup.txIds[0] == 1 && dup.txIds[1] == 2);
        check("same app needs the same shop", !DuplicateDetector.same(e(1, "2026-12-08", 100, "", "TNG"),
                e(2, "2026-12-08", 100, "", "TNG")));
        check("translated", new DuplicateDetector().detect(data(mine, null), I18n.ZH)[0].title.startsWith("可能重复"));
    }

    private static void wrongTypes() {
        check("reload from a bank is a transfer", !TransferCheckDetector.looksLikeSpending("Reload from MAE"));
        check("phone reload is spending", TransferCheckDetector.looksLikeSpending("Hotlink reload"));
        check("Boost Juice is spending", TransferCheckDetector.looksLikeSpending("Boost Juice Bars"));
        check("a shop name is spending", TransferCheckDetector.looksLikeSpending("SUNWAY UNIVERSITY"));
        check("wallet name is a transfer", !TransferCheckDetector.looksLikeSpending("Touch 'n Go"));
        check("no description is a transfer", !TransferCheckDetector.looksLikeSpending(""));
        check("own account is a transfer", !TransferCheckDetector.looksLikeSpending("Transfer to own account"));
        check("card payment", TransferCheckDetector.isCardPayment("CIMB Credit Card"));
        Transaction[] mine = {
            new Transfer(1, "amir", "2026-12-01", 5000, Category.INTERNAL, "Reload from MAE", "TNG"),
            new Transfer(2, "amir", "2026-12-02", 1000, Category.INTERNAL, "Hotlink reload", "TNG"),
            new Income(3, "amir", "2026-12-03", 50000, Category.TRANSFER_IN, "Payment for credit card 1234", "CIMB"),
            new Income(4, "amir", "2026-12-04", 2500, Category.TRANSFER_IN, "SITI AMINAH", "TNG"),
            new Transfer(5, "amir", "2026-08-01", 1000, Category.INTERNAL, "Digi prepaid", "TNG"),
        };
        Finding[] f = new TransferCheckDetector().detect(data(mine, null), I18n.EN);
        check("two wrong types found, got " + f.length, f.length == 2);
        check("phone reload saved as transfer", has(f, "transfer:2"));
        check("card payment saved as income", has(f, "income:3"));
        check("money from a friend is fine", !has(f, "income:4"));
        check("older than three months is not checked", !has(f, "transfer:5"));
        check("transfer finding kind", "transfer-check".equals(find(f, "transfer:2").kind));
    }

    private static void findingsOrderAndDismissal() {
        ReviewStore reviews = new ReviewStore();
        Transaction[] mine = {
            e(1, "2026-12-08", 890, "TEALIVE", "TNG"),
            e(2, "2026-12-08", 890, "TEALIVE", "TNG"),
            e(3, "2026-12-07", 9900, "UNIQLO", "TNG"),
            e(4, "2026-12-07", 9900, "UNIQLO", "TNG"),
            new Transfer(5, "amir", "2026-12-02", 1000, Category.INTERNAL, "Hotlink reload", "TNG"),
        };
        Finding[] f = Findings.review(data(mine, reviews), I18n.EN);
        check("three to review", f.length == 3);
        check("bigger amount first", "dup:3-4".equals(f[0].key));
        reviews.dismiss("amir", "dup:3-4");
        Finding[] after = Findings.review(data(mine, reviews), I18n.EN);
        check("answered finding is left out", after.length == 2 && !has(after, "dup:3-4"));
        Finding[] list = {
            new Finding("a", "x", Finding.INFO, "", "", "", "", null, null, 900, null),
            new Finding("b", "x", Finding.ALERT, "", "", "", "", null, null, 100, null),
            new Finding("c", "x", Finding.INFO, "", "", "", "", null, null, 5000, null),
        };
        Findings.sort(list);
        check("alerts first, then by money", "b".equals(list[0].key) && "c".equals(list[1].key) && "a".equals(list[2].key));
        check("level names", "alert".equals(list[0].levelName()) && "info".equals(list[1].levelName()));
    }

    private static void reviewHtml() {
        Finding dup = new Finding("dup:1-2", "duplicate", Finding.WARN, "Possible <b>duplicate</b>", "ev", "imp", "act",
                null, null, 890, new int[] {1, 2});
        Finding tr = new Finding("transfer:5", "transfer-check", Finding.WARN, "t", "e", "i", "a", null, null, 1000,
                new int[] {5});
        String html = Cards.review(I18n.EN, new Finding[] {dup, tr}, "2026-12", "");
        check("title escaped", html.contains("Possible &lt;b&gt;duplicate&lt;/b&gt;"));
        check("delete offers the later copy", html.contains("action=\"/transactions/delete\"") && html.contains("value=\"2\""));
        check("keep both remembers the key", html.contains("action=\"/review/keep\"") && html.contains("value=\"dup:1-2\""));
        check("count as spending", html.contains("action=\"/transactions/expense\"") && html.contains("Count as spending"));
        check("four parts shown", html.contains("Based on") && html.contains("Impact") && html.contains("What you can do"));
        check("nothing to review, no section", Cards.review(I18n.EN, new Finding[0], "2026-12", "").isEmpty());
        check("finding keys", WebServer.isFindingKey("dup:12-15") && WebServer.isFindingKey("transfer:40")
                && WebServer.isFindingKey("income:7"));
        check("bad finding keys", !WebServer.isFindingKey("x") && !WebServer.isFindingKey("dup:1|2")
                && !WebServer.isFindingKey("<s>:1") && !WebServer.isFindingKey("dup:") && !WebServer.isFindingKey(":1"));
    }

    // ----- the ledger: password upgrade, wrong types, goals -----

    private static void ledger(File root) throws Exception {
        File dir = new File(root, "ledger");
        dir.mkdirs();
        String config = new File(dir, "config.txt").getPath();
        Files.writeString(new File(dir, "users.txt").toPath(),
                "admin|" + PasswordUtil.hash("admin123") + "|ADMIN\nold|" + PasswordUtil.hash("oldpass1") + "|MEMBER\n",
                StandardCharsets.UTF_8);
        WebLedger l = new WebLedger(dir.getPath(), config);
        check("old hash logs in", l.login("old", "oldpass1") != null);
        String users = Files.readString(new File(dir, "users.txt").toPath(), StandardCharsets.UTF_8);
        check("login upgraded the stored hash", users.contains("old|pbkdf2$"));
        check("upgraded hash still logs in", l.login("old", "oldpass1") != null);
        check("wrong password still fails", l.login("old", "oldpass2") == null);
        check("register stores a salted hash", l.register("newbie", "newpass1", "") == null
                && Files.readString(new File(dir, "users.txt").toPath(), StandardCharsets.UTF_8).contains("newbie|pbkdf2$"));

        Transaction reload = l.addTransfer("newbie", "Hotlink reload", 1000, "2026-12-02", "TNG");
        Transaction food = l.addExpense("newbie", "KFC", 1200, "2026-12-02", "TNG", Category.FOOD);
        Transaction asExpense = l.convertToExpense("newbie", reload.getId());
        check("transfer became an expense", asExpense != null && "EXPENSE".equals(asExpense.getType()));
        check("phone reload is a bill", Category.BILLS.equals(asExpense.getCategory()));
        check("same id, amount and date", asExpense.getId() == reload.getId() && asExpense.getAmountSen() == 1000
                && "2026-12-02".equals(asExpense.getDate()));
        check("an expense is not converted again", l.convertToExpense("newbie", food.getId()) == null);
        check("another user's record is not converted", l.convertToExpense("old", food.getId()) == null);

        check("goal created", l.createGoal("newbie", "Laptop", "3000", "") == null);
        check("bad target refused", l.createGoal("newbie", "Laptop", "abc", "") != null);
        check("bad deadline refused", l.createGoal("newbie", "Laptop", "100", "next year") != null);
        check("past deadline refused", l.createGoal("newbie", "Laptop", "100", "2020-01-01") != null);
        int id = l.goals().forUser("newbie")[0].getId();
        check("money put aside", l.addToGoal("newbie", id, "150.50", false) == null);
        check("money taken out", l.addToGoal("newbie", id, "50.50", true) == null);
        check("bad amount refused", l.addToGoal("newbie", id, "-5", false) != null);
        check("another user's goal refused", l.addToGoal("old", id, "5", false) != null);
        l.reviews().dismiss("newbie", "dup:1-2");

        WebLedger restarted = new WebLedger(dir.getPath(), config);
        check("goal survives a restart", restarted.goals().forUser("newbie").length == 1
                && restarted.goals().forUser("newbie")[0].getSavedSen() == 10000);
        check("answers survive a restart", restarted.reviews().isDismissed("newbie", "dup:1-2"));
        UserData d = restarted.userData("newbie");
        check("user data has the goal and transactions", d.goals.length == 1 && d.mine.length == 2);
        check("delete goal", restarted.deleteGoal("newbie", id) && restarted.goals().forUser("newbie").length == 0);
        check("delete twice fails", !restarted.deleteGoal("newbie", id));
    }

    // ----- helpers -----

    private static boolean has(Finding[] list, String key) {
        return find(list, key) != null;
    }

    private static Finding find(Finding[] list, String key) {
        for (int i = 0; i < list.length; i++) {
            if (list[i].key.equals(key)) {
                return list[i];
            }
        }
        return null;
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
