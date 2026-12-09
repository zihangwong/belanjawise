package belanjawise.web;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;

import belanjawise.Budget;
import belanjawise.Category;
import belanjawise.Expense;
import belanjawise.Goal;
import belanjawise.Income;
import belanjawise.Transaction;

/**
 * Tests for BelanjaWise 2.0's planning maths and pages: the month's forecast (fixed, one-off and
 * everyday spending, the blended pace and the range), Safe to Spend (every part of the sum), smart
 * budgets and suggestions, the blind-spot and plan detectors, what-if, and the new pages over real
 * HTTP on localhost. No internet.
 */
public class PlanTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    /** Runs every check. */
    public static void main(String[] args) throws Exception {
        File dir = Files.createTempDirectory("bw-plan-test").toFile();
        try {
            forecast();
            safeToSpend();
            budgets();
            detectors();
            whatIf();
            pages(dir);
        } finally {
            deleteAll(dir);
        }
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static int nextId = 1;

    private static Expense e(String date, long sen, String category, String shop) {
        return new Expense(nextId++, "amir", date, sen, category, shop, "TNG");
    }

    /**
     * Three earlier months of RM20 a day on food and a RM129 internet bill on the 15th; this month
     * RM30 a day on food for 10 days and one RM800 IKEA payment.
     */
    private static Transaction[] month() {
        nextId = 1;
        Transaction[] t = new Transaction[200];
        int n = 0;
        String[] months = {"2026-09", "2026-10", "2026-11"};
        int[] lengths = {30, 31, 30};
        for (int m = 0; m < months.length; m++) {
            for (int day = 1; day <= lengths[m]; day++) {
                t[n++] = e(months[m] + "-" + (day < 10 ? "0" : "") + day, 2000, Category.FOOD, "Nasi Lemak");
            }
            t[n++] = e(months[m] + "-15", 12900, Category.BILLS, "Unifi");
        }
        for (int day = 1; day <= 10; day++) {
            t[n++] = e("2026-12-" + (day < 10 ? "0" : "") + day, 3000, Category.FOOD, "Nasi Lemak");
        }
        t[n++] = e("2026-12-05", 80000, Category.SHOPPING, "IKEA");
        Transaction[] mine = new Transaction[n];
        for (int i = 0; i < n; i++) {
            mine[i] = t[i];
        }
        return mine;
    }

    private static UserData data(Transaction[] mine, long income, Budget[] budgets, Goal[] goals) {
        return new UserData("amir", mine, TODAY, income, budgets, goals, null);
    }

    private static void forecast() {
        Forecast f = Forecast.of(data(month(), 0, null, null));
        check("spent so far", f.spentSoFar == 30000 + 80000);
        check("one-off found: IKEA", f.oneOffSoFar == 80000 && f.oneOffNames.length == 1 && "IKEA".equals(f.oneOffNames[0]));
        check("everyday spending this month", f.variableSoFar == 30000 && f.thisMonthRate == 3000);
        check("history pace leaves the bill out, got " + f.historyRate, f.historyRate == 2000 && f.historyMonths == 3);
        check("blended pace, got " + f.dailyRate, f.dailyRate == Math.round(10 / 17.0 * 3000 + 7 / 17.0 * 2000));
        check("internet bill still due, got " + f.fixedDue, f.fixedDue == 12900 && f.dueNames.length == 1);
        check("days left after today", f.daysLeft == 21);
        check("expected = spent + bills due + pace x days", f.expected == f.spentSoFar + f.fixedDue + f.dailyRate * 21);
        check("range holds the expected total", f.low <= f.expected && f.expected <= f.high && f.high > f.low);
        check("range never below what is certain", f.low >= f.spentSoFar + f.fixedDue);

        Transaction[] fresh = {e("2026-12-02", 1500, Category.FOOD, "KFC"), e("2026-12-04", 2500, Category.FOOD, "KFC")};
        Forecast first = Forecast.of(data(fresh, 0, null, null));
        check("no history: this month's pace", first.historyMonths == 0 && first.dailyRate == 4000 / 10
                && first.expected == 4000 + 400 * 21);
        Forecast none = Forecast.of(data(new Transaction[0], 0, null, null));
        check("nothing at all", none.expected == 0 && none.low == 0 && none.high == 0);
    }

    private static void safeToSpend() {
        Transaction[] mine = month();
        Goal laptop = new Goal(1, "amir", "Laptop", 120000, 0, "2027-05-31", "", 0);
        UserData d = data(mine, 300000, null, new Goal[] {laptop});
        Forecast f = d.forecast();
        SafeToSpend s = d.safeToSpend();
        check("income from settings", SafeToSpend.FROM_SETTINGS.equals(s.incomeBasis) && s.income == 300000);
        check("goal needs RM200 a month for 6 months", laptop.monthlyNeeded(TODAY) == 20000 && s.goalsDue == 20000
                && s.goalNames.length == 1);
        check("bills due come from the forecast", s.billsDue == f.fixedDue && s.billNames.length == 1);
        check("safe = income - spent - bills - goals", s.safe == 300000 - 110000 - f.fixedDue - 20000);
        check("per day over 22 days, today included", s.daysLeft == 22 && s.perDay == s.safe / 22);
        check("plenty per day: ok", "ok".equals(s.status()));

        laptop.addSaved(20000, "2026-12");
        check("goal part already put aside this month", data(mine, 300000, null, new Goal[] {laptop}).safeToSpend().goalsDue == 0);

        SafeToSpend tight = data(mine, 150000, null, null).safeToSpend();
        check("tight when less per day than usual", "tight".equals(tight.status()) || "over".equals(tight.status()));
        SafeToSpend over = data(mine, 100000, null, null).safeToSpend();
        check("over: negative, nothing per day", over.safe < 0 && over.perDay == 0 && "over".equals(over.status()));

        Transaction[] withPay = new Transaction[mine.length + 3];
        for (int i = 0; i < mine.length; i++) {
            withPay[i] = mine[i];
        }
        withPay[mine.length] = new Income(900, "amir", "2026-11-25", 250000, Category.OTHER_INCOME, "Salary", "MAE");
        withPay[mine.length + 1] = new Income(901, "amir", "2026-10-25", 250000, Category.OTHER_INCOME, "Salary", "MAE");
        withPay[mine.length + 2] = new Income(902, "amir", "2026-11-26", 5000, Category.REFUND, "Refund", "MAE");
        SafeToSpend received = data(withPay, 0, null, null).safeToSpend();
        check("no income set: average received, refunds left out",
                SafeToSpend.FROM_RECEIVED.equals(received.incomeBasis) && received.income == 250000);
        check("no income and nothing received: unknown", !data(mine, 0, null, null).safeToSpend().known());
    }

    private static void budgets() {
        Budget[] b = {new Budget("amir", Category.FOOD, 60000), new Budget("amir", Category.SHOPPING, 50000)};
        UserData d = data(month(), 300000, b, null);
        SmartBudgets.Line[] lines = SmartBudgets.forBudgets(d);
        SmartBudgets.Line food = lines[0].category.equals(Category.FOOD) ? lines[0] : lines[1];
        SmartBudgets.Line shop = lines[0].category.equals(Category.SHOPPING) ? lines[0] : lines[1];
        check("food used and left", food.used == 30000 && food.left == 30000);
        check("food pace RM30 a day runs out on 20 Dec", food.pace == 3000 && "2026-12-20".equals(food.runOut));
        check("food per day to last", food.perDay == 30000 / 22);
        check("food usual month and suggestion", food.usual == (60000 + 62000 + 60000) / 3 && food.suggested == 61000);
        check("shopping over", shop.left == -30000 && shop.runOut == null);
        SmartBudgets.Line[] ideas = SmartBudgets.suggestions(d);
        check("suggests a bills budget only (no history for shopping)", ideas.length == 1
                && Category.BILLS.equals(ideas[0].category) && ideas[0].suggested == 13000);
        check("one category for what-if", SmartBudgets.forCategory(d, Category.FOOD).usual == food.usual);
    }

    private static void detectors() {
        Budget[] b = {new Budget("amir", Category.FOOD, 60000), new Budget("amir", Category.SHOPPING, 50000)};
        Transaction[] mine = month();
        Finding[] plan = new PlanDetectors.Budgets().detect(data(mine, 300000, b, null), I18n.EN);
        check("budget over is an alert", has(plan, "budget-over:shopping-2026-12") && level(plan, "budget-over:shopping-2026-12")
                == Finding.ALERT);
        check("budget running out is a warning", has(plan, "budget-out:food-2026-12"));
        check("finding keys are valid for Got it", WebServer.isFindingKey("budget-over:shopping-2026-12")
                && WebServer.isFindingKey("over-income:2026-12"));
        Finding[] income = new PlanDetectors.Income().detect(data(mine, 150000, null, null), I18n.EN);
        check("over income", has(income, "over-income:2026-12") && income[0].evidence.contains("RM1,500.00"));
        check("no income alert without income", new PlanDetectors.Income().detect(data(mine, 0, null, null), I18n.EN).length == 0);

        // small payments that add up, and one unusual payment
        Transaction[] t = new Transaction[mine.length + 9];
        for (int i = 0; i < mine.length; i++) {
            t[i] = mine[i];
        }
        for (int k = 0; k < 8; k++) {
            t[mine.length + k] = e("2026-12-0" + (k + 1), 1500, Category.FOOD, "GrabFood");
        }
        Expense spike = e("2026-12-09", 9000, Category.FOOD, "Restoran Mewah");
        t[mine.length + 8] = spike;
        Finding[] leaks = new SmallLeaksDetector().detect(data(t, 0, null, null), I18n.EN);
        check("small payments add up at GrabFood", has(leaks, "leak:grabfood-2026-12"));
        Finding leak = find(leaks, "leak:grabfood-2026-12");
        check("leak evidence counts 8 payments", leak != null && leak.evidence.startsWith("8 payments"));
        Finding[] spikes = new SpikeDetector().detect(data(t, 0, null, null), I18n.EN);
        check("unusual payment found", has(spikes, "spike:" + spike.getId()));
        check("normal payments are not unusual", spikes.length == 1);

        ReviewStore reviews = new ReviewStore();
        reviews.dismiss("amir", "spike:" + spike.getId());
        UserData answered = new UserData("amir", t, TODAY, 0, null, null, reviews);
        check("Got it hides the finding", !has(Findings.blindSpots(answered, I18n.EN), "spike:" + spike.getId()));
        check("translated", new SpikeDetector().detect(data(t, 0, null, null), I18n.ZH)[0].title.startsWith("异常付款"));
    }

    private static void whatIf() {
        Goal laptop = new Goal(1, "amir", "Laptop", 120000, 0, "2027-05-31", "", 0);
        UserData d = data(month(), 300000, null, new Goal[] {laptop});
        String html = PlanningView.whatIfResult(I18n.EN, d, Category.FOOD, 20);
        long usual = (60000 + 62000 + 60000) / 3;
        check("what-if saving a month", html.contains("About " + belanjawise.Money.format(usual * 20 / 100) + " a month"));
        check("what-if a year", html.contains(belanjawise.Money.format(usual * 20 / 100 * 12) + " a year"));
        check("what-if against goals", html.contains("your goals need"));
        check("nothing to cut", PlanningView.whatIfResult(I18n.EN, d, Category.TRANSPORT, 20).contains("nothing to cut"));
        check("only offered cuts", PlanningView.isCut(20) && !PlanningView.isCut(25));
    }

    // ----- the pages, over real HTTP on localhost -----

    private static void pages(File dir) throws Exception {
        File data = new File(dir, "pages");
        data.mkdirs();
        WebLedger ledger = new WebLedger(data.getPath(), new File(dir, "no-config.txt").getPath());
        ledger.register("amir", "secret4", "");
        String today = LocalDate.now().toString();
        ledger.addExpense("amir", "Nasi Lemak", 1200, today, "TNG", Category.FOOD);
        WebServer server = new WebServer(ledger);
        server.start(0);
        String base = "http://127.0.0.1:" + server.port();
        try {
            String cookie = send(base + "/login", "username=amir&password=secret4", null)[2];
            String home = send(base + "/home", null, cookie)[1];
            check("home has the alerts", home.contains("id=\"c-alerts\"") && home.contains("Smart alerts"));
            check("home has safe to spend and the forecast", home.contains("id=\"safe\"") && home.contains("id=\"forecast\""));
            check("home has the money card", home.contains("mm-home") && home.contains("Add your accounts"));
            check("home nav has the new pages", home.contains("href=\"/insights\"") && home.contains("href=\"/planning\"")
                    && home.contains("href=\"/money\""));
            String insights = send(base + "/insights", null, cookie)[1];
            check("insights page", insights.contains("id=\"c-spots\"") && insights.contains("id=\"c-days\"")
                    && insights.contains("id=\"c-subs\""));
            String planning = send(base + "/planning", null, cookie)[1];
            check("planning page", planning.contains("id=\"budgets\"") && planning.contains("id=\"goals\"")
                    && planning.contains("id=\"whatif\""));

            String[] budget = send(base + "/budget", "category=FOOD&limit=100&back=%2Fplanning", cookie);
            check("budget from Planning comes back to Planning", "/planning#budgets".equals(budget[3]));
            check("budget saved", send(base + "/planning", null, cookie)[1].contains("of the budget"));

            String[] goal = send(base + "/goals/add", "name=Laptop&target=3000&deadline=2027-06-30", cookie);
            check("goal added", "/planning#goals".equals(goal[3]) && ledger.goals().forUser("amir").length == 1);
            int goalId = ledger.goals().forUser("amir")[0].getId();
            send(base + "/goals/save", "id=" + goalId + "&amount=250&do=add", cookie);
            check("money put aside", ledger.goals().forUser("amir")[0].getSavedSen() == 25000);
            send(base + "/goals/save", "id=" + goalId + "&amount=50&do=out", cookie);
            check("money taken out", ledger.goals().forUser("amir")[0].getSavedSen() == 20000);
            check("goal on the page", send(base + "/planning", null, cookie)[1].contains("Laptop"));
            check("what-if answer", send(base + "/planning?wi=FOOD&cut=20", null, cookie)[1].contains("pl-result"));
            send(base + "/goals/delete", "id=" + goalId, cookie);
            check("goal deleted", ledger.goals().forUser("amir").length == 0);

            String[] added = send(base + "/money/add", "where=TNG&name=&balance=100", cookie);
            check("account added", "/money".equals(added[3]) && ledger.accounts().forUser("amir").length == 1);
            String money = send(base + "/money", null, cookie)[1];
            check("money page shows it", money.contains("mm-acc") && money.contains("RM100.00") && money.contains("Confirmed"));
            check("money page says it is not a live balance", money.contains("can&#39;t read your bank")
                    || money.contains("can't read your bank"));
            send(base + "/money/add", "where=NOPE&balance=1", cookie);
            check("unknown place refused", ledger.accounts().forUser("amir").length == 1);
            int accountId = ledger.accounts().forUser("amir")[0].getId();
            send(base + "/money/update", "id=" + accountId + "&balance=90.50&name=My+TNG", cookie);
            String after = send(base + "/money", null, cookie)[1];
            check("balance corrected and kept in the history", after.contains("RM90.50") && after.contains("Balance corrected")
                    && after.contains("My TNG"));
            send(base + "/money/delete", "id=" + accountId, cookie);
            check("account removed", ledger.accounts().forUser("amir").length == 0);

            String[] gotIt = send(base + "/review/keep", "key=over-income%3A2026-12&back=%2Fhome", cookie);
            check("Got it goes back home", "/home".equals(gotIt[3]) && ledger.reviews().isDismissed("amir", "over-income:2026-12"));
            check("bad key ignored", "/home".equals(send(base + "/review/keep", "key=..%2Fx&back=%2Fhome", cookie)[3]));
        } finally {
            server.stop();
        }
    }

    /** GET (form null) or POST; returns {status, body, the session cookie set or null, the Location header or null}. */
    private static String[] send(String url, String form, String cookie) throws Exception {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setInstanceFollowRedirects(false);
        if (cookie != null) {
            c.setRequestProperty("Cookie", cookie);
        }
        if (form != null) {
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            c.getOutputStream().write(form.getBytes(StandardCharsets.UTF_8));
        }
        int status = c.getResponseCode();
        java.io.InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
        String body = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        String set = c.getHeaderField("Set-Cookie");
        String session = set == null || !set.startsWith("bw_session=") ? null : set.substring(0, set.indexOf(';'));
        return new String[] {"" + status, body, session, c.getHeaderField("Location")};
    }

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

    private static int level(Finding[] list, String key) {
        Finding f = find(list, key);
        return f == null ? -1 : f.level;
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
