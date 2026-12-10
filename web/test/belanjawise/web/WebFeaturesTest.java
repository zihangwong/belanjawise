package belanjawise.web;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;

import belanjawise.Budget;
import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.Income;
import belanjawise.PaymentApp;
import belanjawise.Transaction;

/**
 * Tests for the web app's own features: logins that survive a restart, editing a transaction,
 * budget alerts, the installable-app files and the translations. Uses a temporary data folder and
 * never the internet. Prints PASSED n, FAILED m and exits 1 when anything fails.
 */
public class WebFeaturesTest {

    private static int passed = 0;
    private static int failed = 0;

    /** The clock the test sessions use, in seconds. */
    private static long clock = 1_800_000_000L;

    /** Sessions with a clock the test can move. */
    private static class TestSessions extends Sessions {
        TestSessions(File file, Runnable onChange) {
            super(file, onChange);
        }

        @Override
        long nowSeconds() {
            return clock;
        }
    }

    /** Runs every check. */
    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("bw-web-test").toFile();
        try {
            sessionsSurviveARestart(dir);
            emailLogin(dir);
            editTransaction(dir);
            budgetAlerts();
            importEachReportsEveryNotification(dir);
            ownTransfersAcrossApps(dir);
            pwaFiles();
            translations();
            helpers();
            phoneApi(dir);
        } finally {
            deleteAll(dir);
        }
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ----- sessions -----

    private static void sessionsSurviveARestart(File dir) throws Exception {
        File file = new File(dir, "sessions.txt");
        int[] pushes = {0};
        Sessions first = new TestSessions(file, () -> pushes[0]++);
        String alice = first.start("alice");
        String bob = first.start("bob");
        check("token is 48 hex characters", alice.length() == 48 && alice.matches("[0-9a-f]+"));
        check("two different tokens", !alice.equals(bob));
        check("each login is uploaded", pushes[0] == 2);
        String saved = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        check("the file never holds the token itself", !saved.contains(alice) && !saved.contains(bob));
        check("the file holds the token's hash", saved.contains(Sessions.hash(alice)));

        first.flash(alice, "hello");
        Sessions second = new TestSessions(file, null);
        check("login survives a restart", "alice".equals(second.user(alice)) && "bob".equals(second.user(bob)));
        check("flash messages are not saved", second.takeFlash(alice) == null);
        check("unknown token", second.user("nope") == null && second.user(null) == null);

        second.end(bob);
        check("logged-out token stops working", second.user(bob) == null);
        check("logout is saved", new TestSessions(file, null).user(bob) == null);

        clock += Sessions.LIFETIME_SECONDS + 1;
        check("expired after 30 days", second.user(alice) == null);
        Sessions third = new TestSessions(file, null);
        check("expired logins are dropped when loading", third.size() == 0);
        clock -= Sessions.LIFETIME_SECONDS + 1;

        Sessions many = new TestSessions(new File(dir, "many.txt"), null);
        String last = null;
        for (int i = 0; i < 250; i++) {
            last = many.start(i % 2 == 0 ? "carol" : "dave");
        }
        check("arrays grow past 100 logins", many.size() == 250 && "dave".equals(many.user(last)));
        many.endAllFor("carol");
        check("endAllFor ends only that user's logins", many.size() == 125);

        Files.write(new File(dir, "bad.txt").toPath(), "garbage\nabc|x|1\n".getBytes(StandardCharsets.UTF_8));
        check("bad lines are ignored", new TestSessions(new File(dir, "bad.txt"), null).size() == 0);
        Sessions memory = new Sessions();
        check("memory-only sessions still work", "erin".equals(memory.user(memory.start("erin"))));
    }

    // ----- email login -----

    private static void emailLogin(File dir) {
        check("a plain email is accepted", WebServer.isEmail("aina@um.edu.my"));
        check("bad emails are refused", !WebServer.isEmail("aina") && !WebServer.isEmail("@um.my")
                && !WebServer.isEmail("aina@um") && !WebServer.isEmail("a b@um.my") && !WebServer.isEmail("a@@um.my")
                && !WebServer.isEmail("a@um.") && !WebServer.isEmail("a|b@um.my"));
        check("an email login is lower-cased", "aina@um.edu.my".equals(WebServer.loginName("  Aina@UM.edu.my ")));
        check("an old username keeps its case", "Aina".equals(WebServer.loginName(" Aina ")));
        check("the greeting uses the part before @", "aina".equals(WebServer.displayName("aina@um.edu.my"))
                && "ben".equals(WebServer.displayName("ben")));
        File data = new File(dir, "email");
        data.mkdirs();
        WebLedger ledger = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        check("register with an email", ledger.register("aina@um.edu.my", "secret1", "") == null);
        check("log in with the same email typed in capitals",
                ledger.login(WebServer.loginName("AINA@um.edu.my"), "secret1") != null);
        check("the same email cannot register twice", ledger.register("aina@um.edu.my", "x", "") != null);
    }

    // ----- editing -----

    private static void editTransaction(File dir) {
        File data = new File(dir, "edit");
        data.mkdirs();
        WebLedger ledger = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        ledger.register("amy", "secret1", "");
        ledger.register("ben", "secret2", "");
        Transaction t = ledger.addExpense("amy", "Tealive", 850, "2026-12-01", PaymentApp.MANUAL, Category.FOOD);
        int id = t.getId();

        check("someone else can't edit it",
                ledger.edit("ben", id, "2026-12-02", 100, "Hack", Category.OTHER, PaymentApp.MANUAL) == null);
        Transaction changed = ledger.edit("amy", id, "2026-12-03", 1290, "Tealive Mid Valley", Category.SHOPPING,
                PaymentApp.ALL[0]);
        check("edit returns the changed transaction", changed != null && changed.getId() == id);
        Transaction found = ledger.findOwn("amy", id);
        check("edit is stored", found != null && found.getAmountSen() == 1290 && "2026-12-03".equals(found.getDate())
                && "Tealive Mid Valley".equals(found.getDescription()) && Category.SHOPPING.equals(found.getCategory())
                && PaymentApp.ALL[0].equals(found.getSource()));
        check("still an expense", found instanceof Expense);
        check("the category is learned for the shop", Category.SHOPPING.equals(ledger.classify("amy", "Tealive Mid Valley")));
        check("only one transaction", ledger.transactions().forUser("amy").length == 1);

        WebLedger reloaded = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        Transaction again = reloaded.findOwn("amy", id);
        check("edit survives a reload", again != null && again.getAmountSen() == 1290);

        Transaction pay = ledger.addIncome("amy", "Salary", 300000, "2026-12-01", PaymentApp.MANUAL, Category.OTHER_INCOME);
        Transaction paid = ledger.edit("amy", pay.getId(), "2026-12-01", 310000, "Salary Dec", Category.REFUND,
                PaymentApp.MANUAL);
        check("income stays income", paid instanceof Income && Category.REFUND.equals(paid.getCategory()));

        Transaction move = ledger.addTransfer("amy", "Reload TNG", 5000, "2026-12-01", PaymentApp.MANUAL);
        Transaction moved = ledger.edit("amy", move.getId(), "2026-12-02", 6000, "Reload TNG", Category.FOOD,
                PaymentApp.MANUAL);
        check("transfer stays internal", Category.INTERNAL.equals(moved.getCategory()) && moved.getAmountSen() == 6000);

        Transaction[] sorted = WebServer.newestFirst(ledger.transactions().forUser("amy"));
        check("newest first", sorted.length == 3 && "2026-12-03".equals(sorted[0].getDate())
                && "2026-12-02".equals(sorted[1].getDate()) && "2026-12-01".equals(sorted[2].getDate()));
    }

    // ----- budgets -----

    private static void budgetAlerts() {
        check("no limit, no alert", BudgetAlerts.level(5000, 0) == null);
        check("79% is fine", BudgetAlerts.level(7900, 10000) == null);
        check("80% is near", BudgetAlerts.NEAR.equals(BudgetAlerts.level(8000, 10000)));
        check("99% is near", BudgetAlerts.NEAR.equals(BudgetAlerts.level(9999, 10000)));
        check("100% is over", BudgetAlerts.OVER.equals(BudgetAlerts.level(10000, 10000)));
        check("120% is over", BudgetAlerts.OVER.equals(BudgetAlerts.level(12000, 10000)));

        Budget[] budgets = {new Budget("amy", Category.FOOD, 10000), new Budget("amy", Category.TRANSPORT, 5000)};
        Transaction[] mine = {
            new Expense(1, "amy", "2026-12-01", 6000, Category.FOOD, "Nasi lemak", PaymentApp.MANUAL),
            new Expense(2, "amy", "2026-12-05", 2500, Category.FOOD, "Mamak", PaymentApp.MANUAL),
            new Expense(3, "amy", "2026-11-30", 9000, Category.FOOD, "Last month", PaymentApp.MANUAL),
            new Income(4, "amy", "2026-12-02", 9000, Category.REFUND, "Refund", PaymentApp.MANUAL),
            new Expense(5, "amy", "2026-12-03", 1000, Category.TRANSPORT, "Grab", PaymentApp.MANUAL),
        };
        BudgetAlerts.Status food = BudgetAlerts.check(budgets, mine, Category.FOOD, "2026-12");
        check("only this month's expenses count", food != null && food.used == 8500 && food.percent == 85);
        check("food is near", food != null && BudgetAlerts.NEAR.equals(food.level));
        check("transport is fine, no alert", BudgetAlerts.check(budgets, mine, Category.TRANSPORT, "2026-12") == null);
        check("no budget, no alert", BudgetAlerts.check(budgets, mine, Category.SHOPPING, "2026-12") == null);
        BudgetAlerts.Status[] all = BudgetAlerts.forMonth(budgets, mine, "2026-12");
        check("forMonth lists every budget", all.length == 2 && all[1].used == 1000 && all[1].level == null);

        // pace: day 10 of 31 with 50% of the transport budget used -> ends near 155%
        java.time.LocalDate day10 = java.time.LocalDate.of(2026, 12, 10);
        Transaction[] fast = {new Expense(6, "amy", "2026-12-04", 2500, Category.TRANSPORT, "Grab", PaymentApp.MANUAL)};
        BudgetAlerts.Status pace = BudgetAlerts.check(budgets, fast, Category.TRANSPORT, "2026-12", day10);
        check("spending faster than the month is on pace to go over", pace != null && BudgetAlerts.PACE.equals(pace.level)
                && pace.forecast == 7750 && pace.monthPercent == 32);
        check("same spend on day 25 is fine", BudgetAlerts.check(budgets, fast, Category.TRANSPORT, "2026-12",
                java.time.LocalDate.of(2026, 12, 25)) == null);
        check("no pace warning in the first week", BudgetAlerts.check(budgets, fast, Category.TRANSPORT, "2026-12",
                java.time.LocalDate.of(2026, 12, 4)) == null);
        check("a past month has no pace", BudgetAlerts.check(budgets, fast, Category.TRANSPORT, "2026-12",
                java.time.LocalDate.of(2027, 1, 10)) == null);
        check("80% still wins over pace", BudgetAlerts.NEAR.equals(BudgetAlerts.check(budgets, mine, Category.FOOD, "2026-12",
                day10).level));
        check("onPaceToGoOver rule", BudgetAlerts.onPaceToGoOver(3000, 10000, 7, 30)
                && !BudgetAlerts.onPaceToGoOver(2000, 10000, 7, 30) && !BudgetAlerts.onPaceToGoOver(9000, 10000, 30, 30));
    }

    private static void importEachReportsEveryNotification(File dir) {
        File data = new File(dir, "import");
        data.mkdirs();
        WebLedger ledger = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        ledger.register("cara", "secret3", "");
        WebLedger.Imported[] r = ledger.importEach("cara",
                "You have paid RM12.50 to Restoran ABC\n\nhello world", "2026-12-09");
        check("one result per notification", r.length == 2);
        check("first is saved", r[0].transaction != null && r[0].transaction.getAmountSen() == 1250);
        check("second is skipped with a reason", r[1].transaction == null && r[1].error != null);
    }

    private static void ownTransfersAcrossApps(File dir) {
        File data = new File(dir, "own");
        data.mkdirs();
        WebLedger ledger = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        ledger.register("dina", "secret4", "");
        WebLedger.Imported[] out = ledger.importEach("dina", "Maybank: You have transferred RM150.00 to DINA BINTI ALI",
                "2026-12-09", PaymentApp.MAE);
        check("money to a person is spending at first", "EXPENSE".equals(out[0].transaction.getType()));
        WebLedger.Imported[] in = ledger.importEach("dina", "Touch 'n Go eWallet: You have received RM150.00 from DINA BINTI ALI",
                "2026-12-10", PaymentApp.TNG);
        check("the same amount arriving in another app makes both one own transfer", "TRANSFER".equals(in[0].transaction.getType())
                && in[0].pairedWith == out[0].transaction.getId()
                && "TRANSFER".equals(ledger.transactions().findById(out[0].transaction.getId()).getType()));
        WebLedger.Imported[] later = ledger.importEach("dina", "Maybank: You have transferred RM40.00 to DINA BINTI ALI",
                "2026-12-11", PaymentApp.MAE);
        check("the name is remembered as the user's own", "TRANSFER".equals(later[0].transaction.getType()));
        Transaction back = ledger.convertToExpense("dina", later[0].transaction.getId());
        WebLedger.Imported[] after = ledger.importEach("dina", "Maybank: You have transferred RM20.00 to DINA BINTI ALI",
                "2026-12-11", PaymentApp.MAE);
        check("counting it as spending forgets the name", back != null && "EXPENSE".equals(after[0].transaction.getType()));
        WebLedger.Imported[] friend = ledger.importEach("dina", "Maybank: You have transferred RM70.00 to ALI BIN ABU",
                "2026-12-11", PaymentApp.MAE);
        check("money to a friend stays spending", "EXPENSE".equals(friend[0].transaction.getType()));

        // history saved before: the pair is suggested, one button fixes both
        Transaction a = ledger.addExpense("dina", "SITI", 9000, "2026-12-01", PaymentApp.MAE, Category.TRANSFER_OUT);
        Transaction b = ledger.addIncome("dina", "SITI", 9000, "2026-12-01", PaymentApp.GRABPAY, Category.TRANSFER_IN);
        Finding[] f = new TransferCheckDetector().detect(new UserData("dina", ledger.transactions().forUser("dina"),
                LocalDate.parse("2026-12-11"), 0, null, null, null), "en");
        boolean found = false;
        for (int i = 0; i < f.length; i++) {
            found |= "own-pair".equals(f[i].kind) && f[i].txIds[0] == a.getId() && f[i].txIds[1] == b.getId();
        }
        check("a saved pair is suggested as one own transfer", found);
    }

    // ----- PWA -----

    private static void pwaFiles() {
        byte[] png = Pwa.icon192();
        check("icon is a PNG", png.length > 100 && (png[0] & 0xff) == 0x89 && png[1] == 'P' && png[2] == 'N' && png[3] == 'G');
        check("icon is 192 wide", readInt(png, 16) == 192 && readInt(png, 20) == 192);
        byte[] big = Pwa.icon512();
        check("big icon is 512 wide", readInt(big, 16) == 512);
        int[] one = {0xff0000ff};
        byte[] tiny = Pwa.png(1, 1, one);
        check("png ends with IEND", new String(tiny, tiny.length - 8, 4, StandardCharsets.US_ASCII).equals("IEND"));

        String manifest = Pwa.manifest(I18n.ZH);
        check("manifest has the start url", manifest.contains("\"start_url\":\"/home?source=pwa\""));
        check("manifest is a share target", manifest.contains("\"share_target\"") && manifest.contains("\"action\":\"/share\""));
        check("manifest is translated", manifest.contains("所有付款应用"));
        check("manifest has a maskable icon", manifest.contains("\"purpose\":\"maskable\""));
        check("service worker only handles page loads", Pwa.serviceWorker().contains("navigate")
                && Pwa.serviceWorker().contains("/offline"));
    }

    // ----- translations -----

    private static void translations() {
        int missing = 0;
        int placeholders = 0;
        int duplicates = 0;
        for (int i = 0; i < I18n.size(); i++) {
            String[] row = I18n.row(i);
            if (row[1] == null || row[1].isEmpty() || row[2] == null || row[2].isEmpty()) {
                missing++;
            }
            for (int p = 0; p < 6; p++) {
                String mark = "{" + p + "}";
                if (row[0].contains(mark) != row[1].contains(mark) || row[0].contains(mark) != row[2].contains(mark)) {
                    placeholders++;
                }
            }
            for (int j = i + 1; j < I18n.size(); j++) {
                if (I18n.row(j)[0].equals(row[0])) {
                    duplicates++;
                }
            }
        }
        check("every text has Chinese and Malay", missing == 0);
        check("translations keep every {n}", placeholders == 0);
        check("no text twice in the table", duplicates == 0);
        for (int i = 0; i < Category.EXPENSE.length; i++) {
            check("category translated: " + Category.EXPENSE[i],
                    !I18n.category(I18n.ZH, Category.EXPENSE[i]).equals(Category.label(Category.EXPENSE[i])));
        }

        check("fills values", "已保存支出：X".equals(I18n.t(I18n.ZH, "Expense saved: {0}", "X")));
        check("unknown text stays English", "Brand new".equals(I18n.t(I18n.MS, "Brand new")));
        check("English is unchanged", "Expense saved: X".equals(I18n.t(I18n.EN, "Expense saved: {0}", "X")));
        check("invalid amount is translated",
                I18n.t(I18n.MS, "\"abc\" is not a valid amount. Use a positive number with at most 2 decimals, for example 12.50")
                        .startsWith("\"abc\" bukan jumlah"));
        check("income problem is translated",
                "每月收入：金额必须大于 RM0.00".equals(I18n.t(I18n.ZH, "Monthly income: The amount must be more than RM0.00")));

        check("month in Chinese", "2026年12月".equals(I18n.monthName(I18n.ZH, "2026-12")));
        check("month in Malay", "Disember 2026".equals(I18n.monthName(I18n.MS, "2026-12")));
        check("month in English", "August 2026".equals(I18n.monthName(I18n.EN, "2026-08")));
        check("short day", "7 Dec".equals(I18n.dayMonth(I18n.EN, 12, 7)) && "12月7日".equals(I18n.dayMonth(I18n.ZH, 12, 7)));

        check("cookie wins", I18n.MS.equals(I18n.pick("ms", "zh-CN,zh;q=0.9")));
        check("browser language", I18n.ZH.equals(I18n.pick(null, "zh-CN,zh;q=0.9,en;q=0.8")));
        check("Malay browser", I18n.MS.equals(I18n.pick(null, "ms-MY")));
        check("first known language", I18n.EN.equals(I18n.pick(null, "fr-FR, en;q=0.5, zh;q=0.3")));
        check("bad cookie, no header", I18n.EN.equals(I18n.pick("xx", null)));
    }

    // ----- helpers -----

    private static void helpers() {
        check("back to a page", "/transactions?month=2026-11".equals(WebServer.safeBack("/transactions?month=2026-11")));
        check("never to another site", "/".equals(WebServer.safeBack("//evil.example"))
                && "/".equals(WebServer.safeBack("https://evil.example")) && "/".equals(WebServer.safeBack("/\\evil"))
                && "/".equals(WebServer.safeBack(null)));
        check("shared text joins title and text",
                "Receipt\nYou have paid RM5.00 to Kedai".equals(WebServer.sharedText(new Form(
                        "title=Receipt&text=You+have+paid+RM5.00+to+Kedai"))));
        check("shared text without repeats", "Paid RM5.00".equals(WebServer.sharedText(new Form(
                "title=Paid+RM5.00&text=Paid+RM5.00"))));
        check("nothing shared", "".equals(WebServer.sharedText(new Form(""))));
    }

    // ----- the Android app's endpoint, over real HTTP on localhost -----

    private static void phoneApi(File dir) throws Exception {
        File data = new File(dir, "api");
        data.mkdirs();
        WebLedger ledger = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        ledger.register("dina", "secret4", "");
        ledger.setBudget("dina", Category.FOOD, 1000);
        WebServer server = new WebServer(ledger);
        server.start(0);
        String base = "http://127.0.0.1:" + server.port();
        try {
            String[] noLogin = post(base + "/api/notifications", "text=You+have+paid+RM5.00+to+Kedai", null);
            check("api needs a login", "401".equals(noLogin[0]) && noLogin[1].contains("login"));

            String[] login = post(base + "/login", "username=dina&password=secret4", null);
            String cookie = login[2];
            check("login gives a cookie", cookie != null && cookie.startsWith("bw_session="));

            String[] saved = post(base + "/api/notifications",
                    "text=Touch+%27n+Go+eWallet%0AYou+have+paid+RM9.00+to+Restoran+Ali&date=2026-12-08&app=TNG", cookie);
            check("api saves the payment", "200".equals(saved[0]) && saved[1].contains("\"imported\":1")
                    && saved[1].contains("\"skipped\":0"));
            check("api answer has a title", saved[1].contains("\"title\":\"-RM9.00 "));
            check("api answer has the budget alert", saved[1].contains("RM9.00 of RM10.00"));
            Transaction[] mine = ledger.transactions().forUser("dina");
            check("saved with the app and date from the phone", mine.length == 1 && "TNG".equals(mine[0].getSource())
                    && "2026-12-08".equals(mine[0].getDate()) && mine[0].getAmountSen() == 900);

            String[] bankPayment = post(base + "/api/notifications",
                    "text=Your+card+was+charged+MYR12.50+at+Kedai+Ali&date=2026-12-08&app=GXBANK", cookie);
            check("bank app hint accepts a completed debit without the bank name",
                    "200".equals(bankPayment[0]) && bankPayment[1].contains("\"imported\":1")
                    && bankPayment[1].contains("\"title\":\"-RM12.50 ") && bankPayment[1].contains("GXBank"));

            String[] bankCredit = post(base + "/api/notifications",
                    "text=MYR+20.00+diterima+daripada+Fatimah&date=2026-12-08&app=BANK_ISLAM", cookie);
            check("Malay bank credit is recorded as income",
                    bankCredit[1].contains("\"imported\":1") && bankCredit[1].contains("\"title\":\"+RM20.00 ")
                    && bankCredit[1].contains("Fatimah") && bankCredit[1].contains("Bank Islam"));

            String[] bankTransfer = post(base + "/api/notifications",
                    "text=Your+payment+of+RM42.00+to+Kedai+was+successful&app=AMBANK", cookie);
            check("a bank payment with confirmation after the amount is recorded",
                    bankTransfer[1].contains("\"imported\":1") && bankTransfer[1].contains("AmBank"));

            String[] approval = post(base + "/api/notifications",
                    "text=Your+payment+of+RM42.00+will+be+completed+when+you+approve+it&app=AMBANK", cookie);
            check("bank approval requests do not become transactions", approval[1].contains("\"imported\":0"));

            String[][] banks = {{"RHB", "RHB"}, {"HLB", "Hong Leong Bank"}, {"BANK_RAKYAT", "Bank Rakyat"}};
            for (String[] bank : banks) {
                String[] debit = post(base + "/api/notifications",
                        "text=Akaun+anda+didebitkan+RM15.00&app=" + bank[0], cookie);
                check(bank[0] + " debit is recorded with its bank source",
                        debit[1].contains("\"imported\":1") && debit[1].contains("\"title\":\"-RM15.00 ")
                        && debit[1].contains(bank[1]));
            }

            String[] promo = post(base + "/api/notifications", "text=Get+50%25+cashback+this+weekend%21", cookie);
            check("a promotion is skipped", "200".equals(promo[0]) && promo[1].contains("\"imported\":0"));
            String[] empty = post(base + "/api/notifications", "text=", cookie);
            check("empty text is refused", "400".equals(empty[0]));
            check("only POST", "405".equals(get(base + "/api/notifications", cookie)));

            // the app keeps its look on every page, also for requests sent without its user agent
            String[] appFirst = page(base + "/transactions", cookie, "Mozilla/5.0 BelanjaWiseApp/1.0");
            check("app request gets the app cookie", appFirst[2] != null && appFirst[2].startsWith("bw_app=1"));
            check("app page has the app look", appFirst[1].contains("<body class=\"app\">"));
            check("app page removes the service worker", appFirst[1].contains("unregister")
                    && !appFirst[1].contains("register('/sw.js')"));
            String[] viaWorker = page(base + "/transactions", cookie + "; bw_app=1", "Mozilla/5.0");
            check("app cookie alone keeps the app look", viaWorker[1].contains("<body class=\"app\">"));
            String[] browser = page(base + "/transactions", cookie, "Mozilla/5.0");
            check("browser keeps the website look", !browser[1].contains("<body class=\"app\">")
                    && browser[1].contains("register('/sw.js')") && browser[2] == null);
        } finally {
            server.stop();
        }
    }

    /** POSTs a form; returns {status, body, the bw_session cookie set (or null)}. */
    private static String[] post(String url, String form, String cookie) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        if (cookie != null) {
            c.setRequestProperty("Cookie", cookie);
        }
        c.getOutputStream().write(form.getBytes(StandardCharsets.UTF_8));
        int status = c.getResponseCode();
        java.io.InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
        String body = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        String set = c.getHeaderField("Set-Cookie");
        String session = set == null ? null : set.substring(0, set.indexOf(';'));
        return new String[] {"" + status, body, session};
    }

    /** GETs a page with a user agent; returns {status, body, the cookie set (or null)}. */
    private static String[] page(String url, String cookie, String agent) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Cookie", cookie);
        c.setRequestProperty("User-Agent", agent);
        int status = c.getResponseCode();
        String body = new String(c.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String set = c.getHeaderField("Set-Cookie");
        return new String[] {"" + status, body, set == null ? null : set.substring(0, set.indexOf(';'))};
    }

    private static String get(String url, String cookie) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setRequestProperty("Cookie", cookie);
        return "" + c.getResponseCode();
    }

    private static int readInt(byte[] b, int at) {
        return ((b[at] & 0xff) << 24) | ((b[at + 1] & 0xff) << 16) | ((b[at + 2] & 0xff) << 8) | (b[at + 3] & 0xff);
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
