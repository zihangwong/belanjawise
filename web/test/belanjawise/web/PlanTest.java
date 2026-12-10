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
            subscriptionWatch();
            weeklyAndMemory();
            grounding();
            uploadKeys();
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
        check("goal needs RM200 a month for 6 months", laptop.monthlyNeeded(TODAY) == 20000 && s.goalsMonth == 20000
                && s.goalNames.length == 1);
        check("no target set: 20% of the income is kept", s.target == 60000 && s.saving == 60000
                && SafeToSpend.SAVE_DEFAULT.equals(s.savingBasis));
        check("bills due come from the forecast", s.billsDue == f.fixedDue && s.billNames.length == 1);
        check("safe = income - savings - spent - bills", s.safe == 300000 - 60000 - 110000 - f.fixedDue);
        check("per day over 22 days, today included", s.daysLeft == 22 && s.perDay == s.safe / 22);
        check("plenty per day: ok", "ok".equals(s.status()));

        SafeToSpend own = new UserData("amir", mine, TODAY, 300000, 100000, null, new Goal[] {laptop}, null).safeToSpend();
        check("the user's own target", own.saving == 100000 && SafeToSpend.SAVE_TARGET.equals(own.savingBasis)
                && own.safe == 300000 - 100000 - 110000 - f.fixedDue);
        SafeToSpend goalsMore = new UserData("amir", mine, TODAY, 300000, 10000, null, new Goal[] {laptop}, null).safeToSpend();
        check("goals need more than the target", goalsMore.saving == 20000 && SafeToSpend.SAVE_GOALS.equals(goalsMore.savingBasis));
        SafeToSpend limit = new UserData("amir", mine, TODAY, 0, -1, 80000, null, null, null).safeToSpend();
        check("student limit: no income needed, nothing kept as savings", limit.known()
                && SafeToSpend.FROM_LIMIT.equals(limit.incomeBasis) && limit.saving == 0
                && limit.safe == 80000 - 110000 - f.fixedDue);
        check("the limit wins over the income", new UserData("amir", mine, TODAY, 300000, -1, 200000, null, null, null)
                .safeToSpend().income == 200000);
        check("a target of 0 keeps nothing", new UserData("amir", mine, TODAY, 300000, 0, null, null, null).safeToSpend().saving == 0);
        laptop.addSaved(20000, "2026-12");
        check("putting money into a goal does not free money to spend",
                data(mine, 300000, null, new Goal[] {laptop}).safeToSpend().goalsMonth == 20000);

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

    private static Expense sub(String date, long sen, String shop) {
        return new Expense(nextId++, "amir", date, sen, Category.ENTERTAINMENT, shop, "MAE");
    }

    private static void subscriptionWatch() {
        nextId = 500;
        Transaction[] mine = {
            sub("2026-09-03", 1590, "Spotify"), sub("2026-10-03", 1590, "Spotify"), sub("2026-11-03", 1590, "Spotify"),
            sub("2026-12-03", 1790, "Spotify"),
            sub("2026-09-15", 5500, "Netflix"), sub("2026-10-15", 5500, "Netflix"),
            sub("2026-10-12", 12900, "Unifi"), sub("2026-11-12", 12900, "Unifi"),
        };
        UserData d = data(mine, 0, null, null);
        Finding[] found = new SubscriptionWatch().detect(d, I18n.EN);
        Finding rise = find(found, "sub-price:spotify-2026-12");
        check("price rise found", rise != null && rise.level == Finding.WARN && rise.impactSen == 200 * 12);
        check("price rise says both prices", rise != null && rise.evidence.contains("RM17.90") && rise.evidence.contains("RM15.90"));
        check("missed charge found", has(found, "sub-missed:netflix-2026-11"));
        check("a charge not yet due is not missed", !has(found, "sub-missed:unifi-2026-12") && found.length == 3);
        Insights.Subscription[] soon = SubscriptionWatch.upcoming(d, 7);
        check("Unifi is coming up on 12 Dec", soon.length == 1 && "2026-12-12".equals(soon[0].nextExpected));
        Finding due = find(found, "sub-due:2026-12-12");
        check("coming-up alert", due != null && due.level == Finding.INFO && due.title.contains("Unifi")
                && due.impact.contains("RM129.00"));
        check("nothing due in the next 1 day", SubscriptionWatch.upcoming(d, 1).length == 0);
        check("keys are valid", WebServer.isFindingKey("sub-price:spotify-2026-12") && WebServer.isFindingKey(
                "sub-missed:netflix-2026-11"));
        check("in the alerts", has(Findings.alerts(d, I18n.EN), "sub-price:spotify-2026-12"));
    }

    private static void weeklyAndMemory() {
        nextId = 600;
        Transaction[] mine = {
            e("2026-11-27", 2000, Category.FOOD, "Kopitiam"), e("2026-11-29", 2000, Category.FOOD, "Kopitiam"),
            e("2026-12-01", 2000, Category.FOOD, "Kopitiam"), e("2026-12-03", 2000, Category.FOOD, "Kopitiam"),
            e("2026-12-04", 2000, Category.FOOD, "Kopitiam"), e("2026-12-06", 2000, Category.FOOD, "Kopitiam"),
            e("2026-12-10", 2000, Category.FOOD, "Kopitiam"), e("2026-12-08", 5000, Category.SHOPPING, "Watsons"),
            new Income(650, "amir", "2026-12-05", 10000, Category.TRANSFER_IN, "Ali", "TNG"),
        };
        WeeklyReview w = WeeklyReview.of(data(mine, 0, null, null));
        check("this week 4-10 Dec", w.from.toString().equals("2026-12-04") && w.spent == 11000 && w.payments == 4);
        check("week before", w.lastWeek == 8000 && w.lastPayments == 4);
        check("change", w.changePercent() == 37 && w.verdict(I18n.EN).contains("37% more"));
        int[] moves = w.movers();
        check("shopping moved most, then food", moves.length == 2 && Category.EXPENSE[moves[0]].equals(Category.SHOPPING)
                && Category.EXPENSE[moves[1]].equals(Category.FOOD));
        check("biggest and quiet days", w.biggest.getAmountSen() == 5000 && w.noSpendDays == 3 && w.received == 10000);
        String text = w.text(I18n.EN);
        check("text report", text.contains("Weekly review 2026-12-04 - 2026-12-10") && text.contains("Shopping")
                && text.contains("RM50.00 / RM0.00"));

        Memory m = Memory.of(data(month(), 0, null, null));
        check("months remembered", m.monthsKnown == 3 && "2026-10".equals(m.highestMonth) && m.highestTotal == 74900);
        check("cheapest month", m.lowestTotal == 72900);
        check("usual month", m.averageMonths == 3 && m.averageMonth == (72900 + 74900 + 72900) / 3);
        check("biggest payment ever", m.biggest != null && m.biggest.getAmountSen() == 80000);
        check("shop paid most often", "Nasi Lemak".equals(m.topShop) && m.topShopCount >= 30);
        check("no data for last year", m.sameDayLastYear == -1);
        check("spending every day: no break", m.longestNoSpend == 0);
        Memory quiet = Memory.of(data(mine, 0, null, null));
        check("longest break", quiet.longestNoSpend == 1 && quiet.topShop.equals("Kopitiam"));
        check("memory card", InsightsView.memory(I18n.EN, m).contains("Most expensive month"));
    }

    private static void grounding() {
        long[] found = Grounding.amounts("Food RM1,234.50, rm 12 and RM5. Not FARM7 or RM.");
        check("amounts read", found.length == 3 && found[0] == 123450 && found[1] == 1200 && found[2] == 500);
        int[] dropped = new int[1];
        String kept = Grounding.keepGrounded("1. Spend less than RM100 on food.\n2. Food was RM812 this month.\nSavings",
                "Total spending RM1,500.00. Food RM812.40;", dropped);
        check("made-up amount left out", dropped[0] == 1 && kept.startsWith("2. Food was RM812") && kept.endsWith("Savings"));
        check("rounded amount accepted", Grounding.grounded("about RM1,500", Grounding.amounts("RM1,500.40")));
        check("no amounts is fine", Grounding.grounded("Cook at home more often.", new long[0]));
    }

    private static void uploadKeys() {
        UploadGuard guard = new UploadGuard();
        guard.remember("amir", "k1");
        guard.remember("bob", "k2");
        guard.forget("amir");
        check("upload keys forgotten for one user only", !guard.seen("amir", "k1") && guard.seen("bob", "k2"));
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
            check("home links to money", home.contains("href=\"/money\"") && !home.contains("mm-home"));
            check("home nav has the new pages", home.contains("href=\"/insights\"") && home.contains("href=\"/planning\"")
                    && home.contains("href=\"/money\""));
            String insights = send(base + "/insights", null, cookie)[1];
            check("insights page", insights.contains("id=\"c-spots\"") && insights.contains("id=\"c-days\"")
                    && insights.contains("data-lazy=\"/advice/card\""));
            String card = send(base + "/advice/card", null, cookie)[1];
            check("advice card is a fragment with tips", card.contains("class=\"tips\"") && !card.contains("<html"));
            check("planning lists the subscriptions", send(base + "/planning", null, cookie)[1].contains("id=\"c-subs\""));
            String part = send(base + "/planning?wi=FOOD&cut=20&part=1", null, cookie)[1];
            check("what-if answer alone for the live form", part.contains("pl-result") && !part.contains("<html"));
            check("bad what-if part is empty", send(base + "/planning?wi=NOPE&cut=20&part=1", null, cookie)[1].isEmpty());
            check("theme switch in the account menu", home.contains("data-theme-set=\"dark\"")
                    && home.contains("data-theme-set=\"system\""));
            check("insights has the weekly review and memory", insights.contains("id=\"c-week\"")
                    && insights.contains("id=\"c-memory\""));
            String[] week = send(base + "/insights/week.txt", null, cookie);
            check("weekly review download", "200".equals(week[0]) && week[1].contains("Weekly review"));
            check("subscriptions page", "200".equals(send(base + "/subscriptions", null, cookie)[0]));
            String[] target = send(base + "/savings/target", "target=450", cookie);
            check("savings target saved", "/planning#savings".equals(target[3]) && ledger.profiles().getSavingsTarget("amir") == 45000);
            check("planning shows the target", send(base + "/planning", null, cookie)[1].contains("value=\"450.00\""));
            send(base + "/savings/target", "target=", cookie);
            check("blank target clears it", ledger.profiles().getSavingsTarget("amir") == -1);
            String[] lim = send(base + "/spending/limit", "limit=800&back=%2Fhome%23safe", cookie);
            check("spending limit saved from home", "/home#safe".equals(lim[3]) && ledger.profiles().getSpendingLimit("amir") == 80000);
            check("home starts from the limit", send(base + "/home", null, cookie)[1].contains("Your monthly spending limit"));
            send(base + "/spending/limit", "limit=", cookie);
            check("blank limit clears it", ledger.profiles().getSpendingLimit("amir") == 0);
            String planning = send(base + "/planning", null, cookie)[1];
            check("planning page", planning.contains("id=\"savings\"") && planning.contains("id=\"budgets\"")
                    && planning.contains("id=\"goals\"")
                    && planning.contains("id=\"whatif\""));

            String add = send(base + "/add", null, cookie)[1];
            check("add page: paste first, hand-typed form folded, no budgets", add.indexOf("id=\"paste\"") >= 0
                    && add.indexOf("id=\"paste\"") < add.indexOf("id=\"manual\"") && add.contains("<details class=\"card manual\"")
                    && !add.contains("action=\"/budget\""));
            check("no Add in the main nav", !home.contains("<a href=\"/add\""));
            String[] badExpense = send(base + "/expense", "description=&amount=abc", cookie);
            check("a bad hand-typed payment comes back to the open form", "/add#manual".equals(badExpense[3]));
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

            // privacy: what the AI gets, the download, and deleting
            String month = today.substring(0, 7);
            check("the AI summary has no username", !ledger.reports().monthSummaryForAi("amir", month).contains("amir"));
            ledger.files().appendAiLog("amir", "advice", "1. Cook at home.");
            ledger.files().appendAiLog("bob", "advice", "1. Walk more.");
            String settings = send(base + "/settings", null, cookie)[1];
            check("settings has the privacy card", settings.contains("id=\"privacy\"") && settings.contains("/settings/export.txt")
                    && settings.contains("value=\"account\""));
            String[] export = send(base + "/settings/export.txt", null, cookie);
            check("data download", "200".equals(export[0]) && export[1].contains("Nasi Lemak") && export[1].contains("Payments (1)")
                    && export[1].contains("Budgets (1)") && export[1].contains("over-income:2026-12")
                    && export[1].contains("Cook at home") && !export[1].contains("Walk more"));
            check("download has no password hash", !export[1].contains(ledger.find("amir").getPasswordHash()));
            String[] wrong = send(base + "/settings/delete", "what=records&password=nope", cookie);
            check("wrong password deletes nothing", "/settings#privacy".equals(wrong[3])
                    && ledger.transactions().forUser("amir").length == 1);
            String[] records = send(base + "/settings/delete", "what=records&password=secret4", cookie);
            check("records deleted, login kept", "/home".equals(records[3]) && ledger.transactions().forUser("amir").length == 0
                    && ledger.budgets().forUser("amir").length == 0 && ledger.reviews().keysFor("amir").length == 0
                    && ledger.find("amir") != null);
            check("only this user's AI replies deleted", ledger.files().aiLogFor("amir").length == 0
                    && ledger.files().aiLogFor("bob").length == 1);
            String[] gone = send(base + "/settings/delete", "what=account&password=secret4", cookie);
            check("account deleted", "/".equals(gone[3]) && ledger.find("amir") == null);
            check("logged out after deleting the account", !send(base + "/home", null, cookie)[1].contains("id=\"c-alerts\""));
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
