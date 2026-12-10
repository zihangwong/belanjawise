package belanjawise;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Tests for Task 2 (Person A): FileManager saving and loading the .txt files. */
public class FileManagerTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        saveThenLoadKeepsEverything();
        badLinesAreSkippedAndCounted();
        missingFilesMeanEmptyData();
        parseTransactionRejectsUnknownType();
        reportsAreSavedToFiles();
        aiLogKeepsEachReplyOnOneLine();
        sourceCanBeAnyPaymentApp();
        profilesAreSavedAndLoaded();
        inboxIsReadAsBlocks();
    }

    private static void sourceCanBeAnyPaymentApp() throws Exception {
        Check.equal("SHOPEEPAY source accepted", "SHOPEEPAY",
                FileManager.parseTransaction("1|ali|EXPENSE|2026-12-03|100|FOOD|x|SHOPEEPAY").getSource());
        Check.throwsType("unknown source rejected", InvalidInputException.class,
                () -> FileManager.parseTransaction("1|ali|EXPENSE|2026-12-03|100|FOOD|x|PAYPAL"));
    }

    private static void profilesAreSavedAndLoaded() throws Exception {
        File dir = new File(Files.createTempDirectory("bw-profile").toFile(), "data");
        FileManager files = new FileManager(dir.getPath());
        ProfileStore profiles = new ProfileStore();
        profiles.setIncome("ali", 350000);
        profiles.setSavingsTarget("ali", 50000);
        profiles.setSpendingLimit("sam", 80000);
        files.saveAll(new UserStore(), new TransactionStore(), new BudgetStore(), new RuleStore(), profiles);

        // The old 4-argument save must not wipe profiles.txt.
        files.saveAll(new UserStore(), new TransactionStore(), new BudgetStore(), new RuleStore());

        ProfileStore loaded = new ProfileStore();
        write(new File(dir, "profiles.txt"), read(new File(dir, "profiles.txt")) + "bob|lots\n");
        int skipped = files.loadAll(new UserStore(), new TransactionStore(), new BudgetStore(), new RuleStore(), loaded);
        Check.equal("profile income reloaded", 350000L, loaded.getIncome("ali"));
        Check.equal("bad profile line skipped", 1, skipped);
        Check.equal("savings target reloaded", 50000L, loaded.getSavingsTarget("ali"));
        Check.equal("student limit reloaded without income", 80000L, loaded.getSpendingLimit("sam"));
        Check.equal("student has no target", -1L, loaded.getSavingsTarget("sam"));
    }

    private static void inboxIsReadAsBlocks() throws Exception {
        File dir = Files.createTempDirectory("bw-inbox").toFile();
        FileManager files = new FileManager(dir.getPath());
        Check.equal("no inbox file means no notifications", 0, files.readInbox().length);
        write(new File(dir, "inbox.txt"),
                "﻿Touch 'n Go eWallet\r\nYou have paid RM12.50 to KFC.\r\n\r\n\r\n"
                + "ShopeePay: Payment of RM8.00 to 99 SPEEDMART successful\n\n");
        String[] blocks = files.readInbox();
        Check.equal("two notifications", 2, blocks.length);
        Check.equal("multi-line notification kept together",
                "Touch 'n Go eWallet\nYou have paid RM12.50 to KFC.", blocks[0]);
        Check.equal("second notification", "ShopeePay: Payment of RM8.00 to 99 SPEEDMART successful", blocks[1]);
        files.clearInbox();
        Check.equal("inbox empty after clearInbox", 0, files.readInbox().length);
    }

    private static void saveThenLoadKeepsEverything() throws Exception {
        File dir = new File(Files.createTempDirectory("bw-save").toFile(), "data");
        UserStore users = new UserStore();
        TransactionStore txns = new TransactionStore();
        BudgetStore budgets = new BudgetStore();
        RuleStore rules = new RuleStore();
        users.add(new AdminUser("admin", PasswordUtil.hash("admin123")));
        users.add(new MemberUser("ali", PasswordUtil.hash("pw123")));
        txns.add(new Expense(1, "ali", "2026-12-03", 1250, "FOOD", "Restoran A|B\nC", "MANUAL"));
        txns.add(new Income(2, "ali", "2026-12-04", 5000, "TRANSFER_IN", "TAN AH KOW", "TNG"));
        txns.add(new Transfer(7, "ali", "2026-12-05", 10000, "INTERNAL", "Reload", "TNG"));
        budgets.setLimit("ali", "FOOD", 30000);
        rules.addKeyword("MAMAK", "FOOD");
        rules.addKeyword("99 SPEEDMART", "SHOPPING");
        rules.learn("ali", "WARUNG PAK ABU", "FOOD");

        FileManager files = new FileManager(dir.getPath());
        files.saveAll(users, txns, budgets, rules);

        UserStore users2 = new UserStore();
        TransactionStore txns2 = new TransactionStore();
        BudgetStore budgets2 = new BudgetStore();
        RuleStore rules2 = new RuleStore();
        int skipped = new FileManager(dir.getPath()).loadAll(users2, txns2, budgets2, rules2);

        Check.equal("round trip skips nothing", 0, skipped);
        Check.equal("users reloaded", 2, users2.size());
        Check.isTrue("admin is an AdminUser", users2.find("admin") instanceof AdminUser);
        Check.isTrue("ali is a MemberUser", users2.find("ali") instanceof MemberUser);
        Check.isTrue("password still checks", users2.find("ali").checkPassword("pw123"));
        Check.equal("transactions reloaded", 3, txns2.size());
        for (int i = 0; i < 3; i++) {
            Check.equal("transaction line " + i, txns.get(i).toFileLine(), txns2.get(i).toFileLine());
        }
        Check.isTrue("income reloads as Income", txns2.findById(2) instanceof Income);
        Check.isTrue("transfer reloads as Transfer", txns2.findById(7) instanceof Transfer);
        Check.equal("nextId continues after loaded ids", 8, txns2.nextId());
        Check.equal("budget reloaded", 30000L, budgets2.getLimit("ali", "FOOD"));
        Check.equal("keywords reloaded", 2, rules2.keywordCount());
        Check.equal("merchant rule reloaded", "FOOD", rules2.learnedCategory("ali", "WARUNG PAK ABU"));
    }

    private static void badLinesAreSkippedAndCounted() throws Exception {
        File dir = Files.createTempDirectory("bw-bad").toFile();
        write(new File(dir, "transactions.txt"),
                "1|ali|EXPENSE|2026-12-03|1250|FOOD|Kopi|MANUAL\n"
                + "garbage\n"
                + "1|ali|EXPENSE|2026-12-03|notanumber|FOOD|x|MANUAL\n");
        write(new File(dir, "users.txt"), "﻿ali|abc|MEMBER\nbob|abc|KING\n\n");
        TransactionStore txns = new TransactionStore();
        UserStore users = new UserStore();
        int skipped = new FileManager(dir.getPath()).loadAll(users, txns, new BudgetStore(), new RuleStore());
        Check.equal("3 bad lines skipped (2 transactions, 1 user)", 3, skipped);
        Check.equal("good transaction loaded", 1, txns.size());
        Check.equal("user line with a byte-order mark still loads", "ali", users.get(0).getUsername());
    }

    private static void missingFilesMeanEmptyData() throws Exception {
        File dir = new File(Files.createTempDirectory("bw-empty").toFile(), "does-not-exist");
        UserStore users = new UserStore();
        TransactionStore txns = new TransactionStore();
        int skipped = new FileManager(dir.getPath()).loadAll(users, txns, new BudgetStore(), new RuleStore());
        Check.equal("missing folder skips nothing", 0, skipped);
        Check.equal("no users", 0, users.size());
        Check.equal("no transactions", 0, txns.size());
    }

    private static void parseTransactionRejectsUnknownType() {
        Check.throwsType("unknown type", InvalidInputException.class,
                () -> FileManager.parseTransaction("1|ali|BOGUS|2026-12-03|100|FOOD|x|MANUAL"));
        Check.throwsType("impossible date", InvalidInputException.class,
                () -> FileManager.parseTransaction("1|ali|EXPENSE|2026-02-30|100|FOOD|x|MANUAL"));
        Check.throwsType("unknown category", InvalidInputException.class,
                () -> FileManager.parseTransaction("1|ali|EXPENSE|2026-12-03|100|PIZZA|x|MANUAL"));
    }

    private static void reportsAreSavedToFiles() throws Exception {
        File dir = new File(Files.createTempDirectory("bw-report").toFile(), "data");
        String path = new FileManager(dir.getPath()).saveReport("ali_2026-12.txt", "hello");
        File report = new File(path);
        Check.isTrue("report file exists", report.exists());
        Check.isTrue("report is in data/reports", report.getParentFile().getName().equals("reports"));
        Check.isTrue("report content", read(report).contains("hello"));
    }

    private static void aiLogKeepsEachReplyOnOneLine() throws Exception {
        File dir = new File(Files.createTempDirectory("bw-ailog").toFile(), "data");
        FileManager files = new FileManager(dir.getPath());
        Check.equal("empty log message", "(no AI replies yet)", files.readAiLog());
        files.appendAiLog("ali", "advice", "line1\nline2");
        files.appendAiLog("ali", "category", "FOOD");
        String log = files.readAiLog();
        Check.isTrue("reply newline stored as \\n", log.contains("|ali|advice|line1\\nline2"));
        Check.isTrue("second reply appended", log.contains("|ali|category|FOOD"));
        Check.equal("two lines in ai_log.txt", 2, Files.readAllLines(new File(dir, "ai_log.txt").toPath()).size());
    }

    private static void write(File file, String content) throws Exception {
        Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
    }

    private static String read(File file) throws Exception {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }
}
