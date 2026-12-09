package belanjawise.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import belanjawise.AIServiceException;
import belanjawise.AdminUser;
import belanjawise.AdviceRules;
import belanjawise.Budget;
import belanjawise.Category;
import belanjawise.InvalidInputException;
import belanjawise.Money;
import belanjawise.ParsedNotification;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import belanjawise.User;

/**
 * The BelanjaWise web app: a small HTTP server (built into the JDK, no libraries) whose pages call
 * the same classes as the console menus. Pages are plain HTML forms, so it works in any phone or
 * computer browser. Requests are handled one at a time, so the stores are never used by two
 * requests at once.
 */
public class WebServer implements HttpHandler {

    private static final String COOKIE = "bw_session";
    private static final int MAX_BODY = 200_000;

    private final WebLedger ledger;
    private final Sessions sessions = new Sessions();
    private HttpServer server;

    /** @param ledger the data and services the pages use */
    public WebServer(WebLedger ledger) {
        this.ledger = ledger;
    }

    /** Starts listening on every network interface at this port. */
    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this);
        server.start();
    }

    /** Stops the server. */
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** One request: finds the page for its path and method; any error becomes a friendly page. */
    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            route(ex);
        } catch (RuntimeException e) {
            send(ex, 500, Html.page("Error", null, false, null,
                    "<div class=\"card\"><h1>Something went wrong</h1><p>" + Html.esc(String.valueOf(e.getMessage()))
                            + "</p><a class=\"button\" href=\"/\">Back</a></div>"));
        } finally {
            ex.close();
        }
    }

    private void route(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        boolean post = "POST".equalsIgnoreCase(ex.getRequestMethod());
        Form query = new Form(ex.getRequestURI().getRawQuery());
        Form form = post ? new Form(readBody(ex)) : new Form("");
        String token = cookie(ex);
        String username = sessions.user(token);
        User user = username == null ? null : ledger.find(username);
        if (username != null && user == null) {
            sessions.end(token); // the account was deleted
        }

        if (path.equals("/login") && post) {
            login(ex, form);
        } else if (path.equals("/register") && post) {
            register(ex, form);
        } else if (user == null) {
            if (path.equals("/") || !post) {
                send(ex, 200, loginPage(null));
            } else {
                redirect(ex, "/");
            }
        } else if (path.equals("/logout") && post) {
            sessions.end(token);
            ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax" + secure(ex));
            redirect(ex, "/");
        } else if (user instanceof AdminUser) {
            send(ex, 200, adminPage(user, token, query));
        } else if (path.equals("/") || path.equals("/home")) {
            send(ex, 200, dashboardPage(user, token));
        } else if (path.equals("/add")) {
            send(ex, 200, addPage(user, token));
        } else if (path.equals("/subscriptions")) {
            send(ex, 200, subscriptionsPage(user, token));
        } else if (path.equals("/transactions/transfer") && post) {
            markAsTransfer(ex, user, token, form);
        } else if (path.equals("/settings/demo") && post) {
            loadDemo(ex, user, token);
        } else if (path.equals("/expense") && post) {
            addExpense(ex, user, token, form);
        } else if (path.equals("/expense/confirm") && post) {
            confirmExpense(ex, user, token, form);
        } else if (path.equals("/income") && post) {
            addIncome(ex, user, token, form);
        } else if (path.equals("/paste/preview") && post) {
            send(ex, 200, pastePreview(user, form.get("text")));
        } else if (path.equals("/paste") && post) {
            paste(ex, user, token, form);
        } else if (path.equals("/transactions")) {
            send(ex, 200, transactionsPage(user, token, query.get("month")));
        } else if (path.equals("/transactions/category") && post) {
            changeCategory(ex, user, token, form);
        } else if (path.equals("/transactions/delete") && post) {
            deleteTransaction(ex, user, token, form);
        } else if (path.equals("/report")) {
            send(ex, 200, reportPage(user, token, query.get("month")));
        } else if (path.equals("/advice")) {
            send(ex, 200, advicePage(user, token, query.get("month")));
        } else if (path.equals("/budget") && post) {
            setBudget(ex, user, token, form);
        } else if (path.equals("/settings")) {
            send(ex, 200, settingsPage(user, token));
        } else if (path.equals("/settings/income") && post) {
            setIncome(ex, user, token, form);
        } else {
            send(ex, 404, Html.page("Not found", user.getUsername(), false, null,
                    "<div class=\"card\"><h1>Page not found</h1><a class=\"button\" href=\"/home\">Home</a></div>"));
        }
    }

    // ----- login -----

    /** True on a public demo server (PUBLIC_DEMO=true): the login page warns not to enter real data. */
    private static final boolean PUBLIC_DEMO = "true".equalsIgnoreCase(System.getenv("PUBLIC_DEMO"));

    /** "; Secure" when the page was reached over HTTPS through a proxy (cloud hosts), else "". */
    private static String secure(HttpExchange ex) {
        return "https".equalsIgnoreCase(ex.getRequestHeaders().getFirst("X-Forwarded-Proto")) ? "; Secure" : "";
    }

    /** The six apps on the login page, with the note ink each one is printed in. */
    private static final String[][] NOTE_APPS = {
        {"Touch 'n Go", "--ink-tng"}, {"ShopeePay", "--ink-shopee"}, {"GrabPay", "--ink-grab"},
        {"Boost", "--ink-boost"}, {"Maybank MAE", "--ink-mae"}, {"CIMB", "--ink-cimb"}
    };

    private String loginPage(String problem) {
        StringBuilder b = new StringBuilder();
        b.append("<div class=\"note\">").append(Html.MICRO)
                .append("<div class=\"note-head\"><a class=\"brand\" href=\"/\">").append(Note.mark())
                .append("<span>BelanjaWise</span></a><span class=\"tag-line\">Hold the note to the light: ")
                .append("<b>move your pointer over it</b></span></div>")
                .append("<section class=\"face\" aria-labelledby=\"hero-title\">")
                // the hidden watermark and microprint, shown only where the pointer "shines" on the note
                .append("<div class=\"watermark\" aria-hidden=\"true\"><div class=\"wm-lines\">")
                .append("SATU LEJAR BELANJAWISE ONE LEDGER ".repeat(60)).append("</div><div class=\"wm-big\">BW</div></div>")
                .append("<div class=\"thread\" aria-hidden=\"true\"></div>");

        // the value numeral, headline and promise
        b.append("<div class=\"value\"><div class=\"rm\" aria-label=\"RM1,284, a sample month\"><small>RM</small>")
                .append("<span data-count=\"128400\" data-dec=\"0\">1,284</span></div>")
                .append("<span class=\"denom\">A sample month: six apps, one total</span>")
                .append("<h1 id=\"hero-title\">Every payment app in one ledger.</h1>")
                .append("<p>Paste the payment notifications from Touch 'n Go, ShopeePay, GrabPay, Boost and your bank. ")
                .append("BelanjaWise sorts every payment into a category and shows where the month went.</p></div>");

        // the rosette: one strand per app
        b.append("<div class=\"art\">").append(Note.rosette(true))
                .append("<span class=\"serial serial-no\" aria-hidden=\"true\">BW ")
                .append(LocalDate.now().toString().replace("-", "")).append("</span></div>");

        // the clear window: log in, or open the register form
        b.append("<div class=\"window\"><h2>Log in</h2>")
                .append(problem == null ? "" : "<div class=\"warn\" role=\"alert\">" + Html.esc(problem) + "</div>")
                .append("<form method=\"post\" action=\"/login\">")
                .append("<label for=\"u\">Username</label><input id=\"u\" name=\"username\" autocomplete=\"username\" required>")
                .append("<label for=\"p\">Password</label><input id=\"p\" name=\"password\" type=\"password\" ")
                .append("autocomplete=\"current-password\" required>")
                .append("<button>Log in</button></form>")
                .append("<details id=\"join\"><summary>New here? Create an account</summary><form method=\"post\" action=\"/register\">")
                .append("<label for=\"ru\">Username (no spaces)</label><input id=\"ru\" name=\"username\" autocomplete=\"username\" required>")
                .append("<label for=\"rp\">Password</label><input id=\"rp\" name=\"password\" type=\"password\" ")
                .append("autocomplete=\"new-password\" required>")
                .append("<label for=\"ri\">Monthly income in RM (optional)</label>")
                .append("<input id=\"ri\" name=\"income\" inputmode=\"decimal\" placeholder=\"e.g. 3000\">")
                .append("<p class=\"hint\">With your income you also get your savings rate and savings tips.</p>")
                .append("<button class=\"secondary\">Create account</button></form></details></div>");
        b.append("</section>");

        // the billing block: the six apps and the one rule that matters
        b.append("<div class=\"billing\">");
        for (int i = 0; i < NOTE_APPS.length; i++) {
            b.append("<div data-s=\"").append(i).append("\"><i style=\"background:var(").append(NOTE_APPS[i][1])
                    .append(")\"></i>").append(Html.esc(NOTE_APPS[i][0])).append("</div>");
        }
        b.append("<div>Reloads between your own accounts are not counted as spending</div></div>");
        if (PUBLIC_DEMO) {
            b.append("<p class=\"notice\"><strong>Public demo.</strong> Don't reuse a password from another site and don't ")
                    .append("enter bank card or account numbers.")
                    .append(ledger.usesCloud() ? "" : " Everything is deleted when the server restarts.")
                    .append(" After you register, open Settings and press <strong>Load demo data</strong>.</p>");
        }
        b.append(Html.MICRO).append("</div>");

        // how it works, told as a scroll story
        b.append(Story.html());
        return Html.landing("Log in", b.toString());
    }

    private void login(HttpExchange ex, Form form) throws IOException {
        User user = ledger.login(form.get("username"), form.get("password"));
        if (user == null) {
            send(ex, 200, loginPage("Wrong username or password."));
            return;
        }
        String token = sessions.start(user.getUsername());
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax" + secure(ex));
        redirect(ex, user instanceof AdminUser ? "/admin" : "/home");
    }

    private void register(HttpExchange ex, Form form) throws IOException {
        String problem = ledger.register(form.get("username"), form.get("password"), form.get("income"));
        if (problem != null) {
            send(ex, 200, loginPage(problem));
            return;
        }
        login(ex, form);
    }

    // ----- home -----

    private String addPage(User user, String token) {
        String name = user.getUsername();
        Budget[] budgets = ledger.budgets().forUser(name);
        StringBuilder b = new StringBuilder();
        b.append("<h1>Add</h1>");

        // paste notifications: the main way in, so it comes first; the preview parses as you type
        b.append("<div class=\"card\" id=\"paste\"><h2>Paste payment notifications</h2><form method=\"post\" action=\"/paste\">")
                .append("<label for=\"n\">One or more notifications from any app (blank line between them)</label>")
                .append("<textarea id=\"n\" name=\"text\" required data-preview=\"paste-preview\" placeholder=\"You have paid RM12.50 to Restoran ABC")
                .append("&#10;&#10;ShopeePay: Payment of RM30.00 to 99 Speedmart successful\"></textarea>")
                .append("<div class=\"paste-tools\"><button>Import</button>")
                .append("<button type=\"button\" class=\"secondary\" data-sample=\"").append(Html.esc(SAMPLE_PASTE))
                .append("\">Try three sample notifications</button></div></form>")
                .append("<div class=\"preview\" id=\"paste-preview\" aria-live=\"polite\"></div></div>");

        // add expense
        b.append("<div class=\"card\"><h2>Add an expense</h2><form method=\"post\" action=\"/expense\">")
                .append("<label for=\"d\">Merchant or description</label>")
                .append("<input id=\"d\" name=\"description\" required placeholder=\"e.g. Restoran Ali Maju\">")
                .append("<div class=\"row\"><div><label for=\"a\">Amount (RM)</label>")
                .append("<input id=\"a\" name=\"amount\" inputmode=\"decimal\" required placeholder=\"12.50\"></div>")
                .append("<div><label for=\"dt\">Date</label><input id=\"dt\" name=\"date\" type=\"date\" value=\"")
                .append(today()).append("\"></div></div><label for=\"s\">Paid with</label>")
                .append(Html.appSelect("source").replace("<select ", "<select id=\"s\" "))
                .append("<button>Add expense</button></form>")
                .append("<p class=\"muted\">The category is chosen automatically: your own earlier choices first, then ")
                .append("Malaysian keywords, then AI. If none of them knows the shop, you pick it.</p></div>");

        // add income
        b.append("<div class=\"card\"><h2>Add income</h2><form method=\"post\" action=\"/income\">")
                .append("<label for=\"id\">Description</label><input id=\"id\" name=\"description\" required placeholder=\"e.g. Part-time job\">")
                .append("<div class=\"row\"><div><label for=\"ia\">Amount (RM)</label>")
                .append("<input id=\"ia\" name=\"amount\" inputmode=\"decimal\" required></div>")
                .append("<div><label for=\"ic\">Category</label>")
                .append(Html.categorySelect("category", Category.INCOME, Category.OTHER_INCOME).replace("<select ", "<select id=\"ic\" "))
                .append("</div></div><input type=\"hidden\" name=\"date\" value=\"").append(today()).append("\">")
                .append("<button class=\"secondary\">Add income</button></form></div>");

        // budgets
        b.append("<div class=\"card\"><h2>Monthly budgets</h2>");
        if (budgets.length == 0) {
            b.append("<p class=\"muted\">No budgets yet. You get a warning when a category reaches 80%.</p>");
        }
        for (int i = 0; i < budgets.length; i++) {
            b.append("<div>").append(Html.esc(Category.label(budgets[i].getCategory()))).append(": ")
                    .append(Money.format(budgets[i].getLimitSen())).append(" a month</div>");
        }
        b.append("<form method=\"post\" action=\"/budget\"><div class=\"row\"><div><label for=\"bc\">Category</label>")
                .append(Html.categorySelect("category", Category.EXPENSE, null).replace("<select ", "<select id=\"bc\" "))
                .append("</div><div><label for=\"bl\">Limit (RM)</label><input id=\"bl\" name=\"limit\" inputmode=\"decimal\" required></div></div>")
                .append("<button class=\"secondary\">Save budget</button></form></div>");

        return Html.page("Add", name, false, sessions.takeFlash(token), b.toString());
    }

    // ----- dashboard -----

    private String dashboardPage(User user, String token) {
        String name = user.getUsername();
        LocalDate now = LocalDate.now();
        Insights in = new Insights(ledger.transactions().forUser(name), now);
        long income = ledger.profiles().getIncome(name);
        long mtd = in.monthToDate();
        long forecast = in.forecastMonth();
        String month = thisMonth();
        StringBuilder b = new StringBuilder();

        // the month printed as a note: the total, a rosette whose strands are as thick as each app's share
        String[] noteApps = {PaymentApp.TNG, PaymentApp.SHOPEEPAY, PaymentApp.GRABPAY, PaymentApp.BOOST,
            PaymentApp.MAE, PaymentApp.CIMB};
        double[] weights = new double[noteApps.length];
        for (int i = 0; i < noteApps.length; i++) {
            weights[i] = mtd > 0 ? (double) in.appSpent(noteApps[i]) / mtd : 0;
        }
        int appsUsed = 0;
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            long spent = in.appSpent(PaymentApp.ALL[i]);
            if (spent <= 0) {
                continue;
            }
            appsUsed++;
            int strand = -1;
            for (int k = 0; k < noteApps.length; k++) {
                if (noteApps[k].equals(PaymentApp.ALL[i])) {
                    strand = k;
                }
            }
            key.append("<div").append(strand >= 0 ? " data-s=\"" + strand + "\"" : "").append("><i style=\"background:")
                    .append(Html.appInk(PaymentApp.ALL[i])).append("\"></i><span>").append(Html.esc(PaymentApp.label(PaymentApp.ALL[i])))
                    .append("</span><b>").append(Money.format(spent)).append(" \u00b7 ").append(Charts.percent(spent, mtd))
                    .append("%</b></div>");
        }
        b.append("<section class=\"dash-note\" id=\"c-month\" aria-labelledby=\"m-title\"><div><h1 id=\"m-title\">Spent in ")
                .append(Html.esc(monthName(month))).append("</h1><div class=\"rm\"><small>RM</small><span data-count=\"")
                .append(mtd).append("\">").append(Money.format(mtd).replaceFirst("^RM", "")).append("</span></div>")
                .append(delta(mtd, in.lastMonthSameDay(), "last month by this day"))
                .append("<span class=\"d\">").append(appsUsed == 0 ? "No payments yet this month"
                        : "across " + appsUsed + (appsUsed == 1 ? " app" : " apps")).append("</span>")
                .append("<div class=\"actions\"><a class=\"button\" href=\"/add#paste\">Paste notifications</a>")
                .append("<a class=\"button secondary\" href=\"/add\">Add expense</a></div></div>")
                .append("<div class=\"art-mini\">").append(Note.rosette(false, weights)).append("</div>")
                .append("<div class=\"apps-key\">")
                .append(appsUsed == 0 ? "<p class=\"muted\">Each app you pay with becomes one strand of this rosette.</p>" : key)
                .append("</div></section>");

        // the dashboard reads as chapters, each opened by one sentence from the user's own numbers
        String monthWord = monthName(month).split(" ")[0];
        String shortMonth = monthName(month).substring(0, 3);
        long[] daily = in.dailyThisMonth();
        long[] categories = in.categoryMonthToDate();
        String topAmount = in.topAppByAmount();
        String topCount = in.topAppByCount();

        // 02 pace: headline numbers
        String paceLine;
        boolean overIncome = income > 0 && forecast > income;
        if (mtd == 0) {
            paceLine = "Nothing spent yet this month. Paste a notification to begin.";
        } else {
            paceLine = "At this pace, " + Html.esc(monthWord) + " ends at <b>" + Money.format(forecast) + "</b>.";
            if (overIncome) {
                paceLine += " That is <b>" + Money.format(forecast - income) + " over</b> your income.";
            } else if (income > 0) {
                paceLine += " You keep about " + Charts.percent(income - forecast, income) + "% of your income.";
            }
        }
        b.append("<section class=\"chap\" id=\"c-pace\"").append(overIncome ? " data-tone=\"warn\"" : "").append(">")
                .append(Chapters.head(2, 6, paceLine));
        b.append("<div class=\"tiles\">");
        b.append(tile("Forecast for " + monthName(month).split(" ")[0], Money.format(forecast),
                in.lastMonthTotal() > 0 ? delta(forecast, in.lastMonthTotal(), "all of last month")
                        : "<span class=\"d\">at your current pace</span>"));
        b.append(tile("Today", Money.format(in.spentToday()), delta(in.spentToday(), in.spentYesterday(), "yesterday")));
        b.append(tile("This week", Money.format(in.thisWeekToDate()),
                delta(in.thisWeekToDate(), in.lastWeekSamePeriod(), "last week by this day")));
        if (income > 0) {
            long saved = income - forecast;
            b.append(tile("Expected savings", Money.format(Math.max(0, saved)),
                    "<span class=\"d " + (saved < 0 ? "up\">Forecast is " + Money.format(-saved) + " over your income"
                            : "\">" + Charts.percent(saved, income) + "% of your " + Money.format(income) + " income")
                            + "</span>"));
        } else {
            b.append(tile("Received", Money.format(in.receivedMonthToDate()),
                    "<span class=\"d\"><a href=\"/settings\">Set your income</a> to see savings</span>"));
        }
        b.append("</div></section>");

        if (mtd == 0 && in.lastMonthTotal() == 0) {
            boolean hasAny = ledger.transactions().forUser(name).length > 0;
            b.append("<div class=\"card\"><h2>Get started in three steps</h2><ol class=\"steps\">")
                    .append("<li").append(hasAny ? " class=\"done\"" : "").append("><div><b>See it with demo data</b>")
                    .append("<span>Four months of sample payments from six apps, so every chart fills in.</span></div>")
                    .append(hasAny ? "<span>Done</span>" : "<form method=\"post\" action=\"/settings/demo\"><button>Load demo data</button></form>")
                    .append("</li><li><div><b>Paste your own notifications</b><span>From Touch 'n Go, ShopeePay, GrabPay, ")
                    .append("Boost or your bank. You see what will be saved before you import.</span></div>")
                    .append("<a class=\"button secondary\" href=\"/add#paste\">Paste</a></li>")
                    .append("<li").append(income > 0 ? " class=\"done\"" : "").append("><div><b>Set your monthly income</b>")
                    .append("<span>Unlocks your savings rate and savings tips.</span></div>")
                    .append(income > 0 ? "<span>Done</span>" : "<a class=\"button secondary\" href=\"/settings\">Set income</a>")
                    .append("</li></ol></div>");
        }

        // 03 days: daily chart
        int biggest = -1;
        for (int i = 0; i < daily.length && i < now.getDayOfMonth(); i++) {
            if (daily[i] > 0 && (biggest < 0 || daily[i] > daily[biggest])) {
                biggest = i;
            }
        }
        b.append("<section class=\"chap\" id=\"c-days\">").append(Chapters.head(3, 6, biggest < 0
                ? "No spending recorded yet this month."
                : "Your biggest day so far: <b>" + (biggest + 1) + " " + Html.esc(shortMonth) + ", "
                        + Money.format(daily[biggest]) + "</b>."));
        b.append("<div class=\"card section\"><h2>Spending per day <span class=\"muted\">- ")
                .append(Money.format(in.averagePerDay())).append(" a day on average</span></h2>")
                .append("<div class=\"chart-scroll\">").append(Charts.dailyBars(daily, now.getDayOfMonth() - 1, in.averagePerDay(), shortMonth)).append("</div>")
                .append("</div></section>");

        // 04 where: categories and apps
        int topCategory = -1;
        for (int i = 0; i < categories.length; i++) {
            if (categories[i] > 0 && (topCategory < 0 || categories[i] > categories[topCategory])) {
                topCategory = i;
            }
        }
        String whereLine = topCategory < 0 ? "Nothing to sort yet."
                : "<b>" + Html.esc(Category.label(Category.EXPENSE[topCategory])) + "</b> took "
                        + Charts.percent(categories[topCategory], mtd) + "% of it"
                        + (topAmount == null ? "." : ", and most of it went through <b>"
                        + Html.esc(PaymentApp.label(topAmount)) + "</b>.");
        b.append("<section class=\"chap\" id=\"c-where\">").append(Chapters.head(4, 6, whereLine));
        b.append("<div class=\"grid2 section\"><div class=\"card\"><h2>Where the money went</h2>");
        if (mtd == 0) {
            b.append("<p class=\"muted\">No spending this month yet.</p>");
        } else {
            b.append(Charts.categoryDonut(categories));
        }
        b.append("</div><div class=\"card\"><h2>Payment apps</h2>");
        if (topAmount == null) {
            b.append("<p class=\"muted\">No payments this month yet.</p>");
        } else {
            b.append("<p>Most money goes through <strong>").append(Html.esc(PaymentApp.label(topAmount)))
                    .append("</strong>");
            if (!topAmount.equals(topCount)) {
                b.append("; you pay most often with <strong>").append(Html.esc(PaymentApp.label(topCount))).append("</strong>");
            }
            b.append(".</p>");
            long maxApp = in.appSpent(topAmount);
            for (int i = 0; i < PaymentApp.ALL.length; i++) {
                String app = PaymentApp.ALL[i];
                long spent = in.appSpent(app);
                if (spent > 0) {
                    int count = in.appCount(app);
                    b.append(Charts.barRow(PaymentApp.label(app), count + (count == 1 ? " payment" : " payments")
                            + " - " + Charts.percent(spent, mtd) + "% of spending", spent, maxApp));
                }
            }
        }
        if (in.internalMonthToDate() > 0) {
            b.append("<p class=\"muted small\">").append(Money.format(in.internalMonthToDate()))
                    .append(" moved between your own accounts (reloads, bank to e-wallet) is not counted as spending.</p>");
        }
        b.append("</div></div></section>");

        // 05 weeks: weekly comparison
        int weeks = 8;
        long thisWeek = in.thisWeekToDate();
        long lastWeekSoFar = in.lastWeekSamePeriod();
        String weekLine = "This week so far: <b>" + Money.format(thisWeek) + "</b>";
        if (lastWeekSoFar > 0 && thisWeek != lastWeekSoFar) {
            long pct = Math.abs((thisWeek - lastWeekSoFar) * 100 / lastWeekSoFar);
            weekLine += ", " + pct + "% " + (thisWeek > lastWeekSoFar ? "more" : "less") + " than last week by this day.";
        } else {
            weekLine += ".";
        }
        b.append("<section class=\"chap\" id=\"c-weeks\">").append(Chapters.head(5, 6, weekLine));
        b.append("<div class=\"card section\"><h2>Week by week <span class=\"muted\">- last week ")
                .append(Money.format(in.lastWeekTotal())).append("</span></h2>")
                .append("<div class=\"chart-scroll\">").append(Charts.weeklyBars(in.weeklyTotals(weeks), in.weekLabels(weeks))).append("</div>").append("</div></section>");

        // 06 look: watch-outs and subscriptions (built first, so the headline can count them)
        StringBuilder look = new StringBuilder();
        StringBuilder all = b;
        b = look;
        b.append("<div class=\"grid2 section\"><div class=\"card\"><h2>Worth a look</h2>");
        int notes = 0;
        if (income > 0 && forecast > income) {
            b.append(insight("bad", "Over income", "At this pace you will spend " + Money.format(forecast)
                    + " this month, " + Money.format(forecast - income) + " more than your income."));
            notes++;
        }
        Insights.Habit[] habits = in.risingHabits();
        for (int i = 0; i < habits.length; i++) {
            b.append(insight("bad", "+" + habits[i].percentMore + "%", Category.label(habits[i].category)
                    + " is getting expensive: " + Money.format(habits[i].thisMonth) + " so far, you usually spend about "
                    + Money.format(habits[i].usual) + " by this day."));
            notes++;
        }
        Budget[] budgets = ledger.budgets().forUser(name);
        for (int i = 0; i < budgets.length; i++) {
            String warning = ledger.reports().budgetWarning(name, budgets[i].getCategory(), month);
            if (warning != null) {
                b.append(insight("bad", "Budget", warning));
                notes++;
            }
        }
        if (notes == 0) {
            b.append("<p class=\"muted\">Nothing unusual: no category is clearly above your usual spending.</p>");
        }
        b.append("</div><div class=\"card\"><h2>Subscriptions <span class=\"muted\">- ")
                .append(Money.format(in.activeSubscriptionsMonthly())).append(" a month</span></h2>");
        Insights.Subscription[] subs = in.subscriptions();
        int shown = 0;
        for (int i = 0; i < subs.length && shown < 5; i++) {
            if (subs[i].active) {
                b.append(insight("ok", Money.format(subs[i].monthlyCost), subs[i].displayName + " - next charge around "
                        + subs[i].nextExpected));
                shown++;
            }
        }
        if (shown == 0) {
            b.append("<p class=\"muted\">No subscriptions found yet. Netflix, Spotify, iCloud and anything that charges ")
                    .append("the same amount every month will show up here.</p>");
        }
        b.append("<a class=\"button secondary\" href=\"/subscriptions\">All subscriptions</a></div></div>");
        b = all;
        String lookLine = (notes == 0 ? "Nothing unusual this month." : "<b>" + notes + (notes == 1 ? " thing" : " things")
                + "</b> worth a look.") + " Subscriptions cost <b>" + Money.format(in.activeSubscriptionsMonthly()) + "</b> a month.";
        b.append("<section class=\"chap\" id=\"c-look\"").append(notes > 0 ? " data-tone=\"warn\"" : "").append(">")
                .append(Chapters.head(6, 6, lookLine)).append(look).append("</section>");
        b.append(Chapters.rail(new String[][] {{"c-month", "The month"}, {"c-pace", "Pace"}, {"c-days", "Day by day"},
            {"c-where", "Where it went"}, {"c-weeks", "Week by week"}, {"c-look", "Worth a look"}}));

        return Html.page("Dashboard", name, false, sessions.takeFlash(token), b.toString());
    }

    /** A headline number tile. */
    private static String tile(String label, String value, String detail) {
        return "<div class=\"tile\"><div class=\"k\">" + Html.esc(label) + "</div><div class=\"v\">" + value
                + "</div>" + detail + "</div>";
    }

    /** "up 23% vs yesterday" (spending up is shown as bad), or a neutral note when there is nothing to compare. */
    private static String delta(long now, long before, String compared) {
        if (before <= 0) {
            return "<span class=\"d\">" + (now > 0 ? "nothing to compare with " + Html.esc(compared) : "no spending yet")
                    + "</span>";
        }
        long pct = (now - before) * 100 / before;
        if (pct == 0) {
            return "<span class=\"d\">same as " + Html.esc(compared) + "</span>";
        }
        return "<span class=\"d " + (pct > 0 ? "up\">&#9650; " + pct + "% more" : "down\">&#9660; " + (-pct) + "% less")
                + " than " + Html.esc(compared) + "</span>";
    }

    /** One line in the "worth a look" and subscription lists. */
    private static String insight(String kind, String tag, String text) {
        return "<div class=\"insight\"><span class=\"tag " + kind + "\">" + Html.esc(tag) + "</span><span>"
                + Html.esc(text) + "</span></div>";
    }

    // ----- subscriptions -----

    private String subscriptionsPage(User user, String token) {
        Insights in = new Insights(ledger.transactions().forUser(user.getUsername()), LocalDate.now());
        Insights.Subscription[] subs = in.subscriptions();
        long monthly = in.activeSubscriptionsMonthly();
        StringBuilder b = new StringBuilder();
        b.append("<h1>Subscriptions</h1><div class=\"tiles\">")
                .append(tile("Still charging, per month", Money.format(monthly), ""))
                .append(tile("Per year", Money.format(monthly * 12), "<span class=\"d\">if nothing changes</span>"))
                .append("</div><div class=\"card scroll\">");
        if (subs.length == 0) {
            b.append("<p class=\"muted\">No subscriptions found yet. BelanjaWise lists well-known services (Netflix, ")
                    .append("Spotify, iCloud, ChatGPT, gyms...) and anything that charges about the same amount every month.</p>");
        } else {
            b.append("<table><thead><tr><th>Service</th><th class=\"num\">Monthly</th><th class=\"num\">Yearly</th>")
                    .append("<th>Charged</th><th>Last charge</th><th>Next expected</th><th>Paid with</th><th>Status</th>")
                    .append("</tr></thead><tbody>");
            for (int i = 0; i < subs.length; i++) {
                Insights.Subscription s = subs[i];
                b.append("<tr><td>").append(Html.esc(s.displayName)).append("</td><td class=\"num\">")
                        .append(Money.format(s.monthlyCost)).append("</td><td class=\"num\">")
                        .append(Money.format(s.monthlyCost * 12)).append("</td><td>").append(s.months)
                        .append(s.months == 1 ? " month" : " months").append("</td><td>").append(s.lastDate)
                        .append("</td><td>").append(s.active ? s.nextExpected : "-").append("</td><td>")
                        .append(Html.esc(PaymentApp.label(s.app))).append("</td><td>")
                        .append(s.active ? "<span class=\"tag ok\">Charging</span>" : "<span class=\"tag off\">Stopped</span>")
                        .append("</td></tr>");
            }
            b.append("</tbody></table>");
        }
        b.append("</div><p class=\"muted\">Tip: cancel what you no longer use. Every RM10 a month is RM120 a year.</p>");
        return Html.page("Subscriptions", user.getUsername(), false, sessions.takeFlash(token), b.toString());
    }

    // ----- adding -----

    private void addExpense(HttpExchange ex, User user, String token, Form form) throws IOException {
        String description = form.get("description").trim();
        String problem = null;
        long amount = 0;
        if (description.isEmpty()) {
            problem = "Please enter a description.";
        } else {
            try {
                amount = Money.parseSen(form.get("amount"));
            } catch (InvalidInputException e) {
                problem = e.getMessage();
            }
        }
        String date = dateOrToday(form.get("date"));
        if (problem == null && date == null) {
            problem = "That is not a valid date.";
        }
        String source = PaymentApp.isKnown(form.get("source")) ? form.get("source") : PaymentApp.MANUAL;
        if (problem != null) {
            sessions.flash(token, problem);
            redirect(ex, "/home");
            return;
        }

        String category = ledger.classify(user.getUsername(), description);
        if (category != null) {
            saveExpense(ex, user, token, description, amount, date, source, category, null);
            return;
        }
        // Nobody knows this shop yet: ask the AI, and let the user confirm or choose.
        String suggestion = null;
        String aiNote;
        try {
            suggestion = ledger.advisor().suggestCategory(user.getUsername(), description, amount);
            aiNote = suggestion == null ? "The AI was not sure. Please choose a category."
                    : "AI suggests: " + Category.label(suggestion) + ". Keep it or choose another.";
        } catch (AIServiceException e) {
            aiNote = "AI is unavailable right now (" + e.getMessage() + "). Please choose a category yourself.";
        } catch (RuntimeException e) {
            aiNote = "AI is unavailable right now. Please choose a category yourself.";
        }
        String body = "<div class=\"card\"><h1>Which category?</h1><p><strong>" + Html.esc(description) + "</strong> - "
                + Money.format(amount) + " on " + Html.esc(date) + "</p><p class=\"muted\">" + Html.esc(aiNote) + "</p>"
                + "<form method=\"post\" action=\"/expense/confirm\">" + Html.hidden("description", description)
                + Html.hidden("amount", Money.format(amount)) + Html.hidden("date", date) + Html.hidden("source", source)
                + "<label for=\"c\">Category</label>"
                + Html.categorySelect("category", Category.EXPENSE, suggestion).replace("<select ", "<select id=\"c\" ")
                + "<p class=\"muted\">BelanjaWise remembers your choice for this shop next time.</p>"
                + "<div class=\"actions\"><button>Save expense</button>"
                + "<a class=\"button secondary\" style=\"margin-top:12px\" href=\"/home\">Cancel</a></div></form></div>";
        send(ex, 200, Html.page("Choose category", user.getUsername(), false, null, body));
    }

    private void confirmExpense(HttpExchange ex, User user, String token, Form form) throws IOException {
        String category = form.get("category");
        String date = dateOrToday(form.get("date"));
        long amount;
        try {
            amount = Money.parseSen(form.get("amount"));
        } catch (InvalidInputException e) {
            sessions.flash(token, e.getMessage());
            redirect(ex, "/home");
            return;
        }
        if (!Category.isExpenseCategory(category) || date == null || form.get("description").trim().isEmpty()) {
            sessions.flash(token, "Please choose a category.");
            redirect(ex, "/home");
            return;
        }
        String source = PaymentApp.isKnown(form.get("source")) ? form.get("source") : PaymentApp.MANUAL;
        saveExpense(ex, user, token, form.get("description").trim(), amount, date, source, category, null);
    }

    private void saveExpense(HttpExchange ex, User user, String token, String description, long amount,
                             String date, String source, String category, String extra) throws IOException {
        Transaction t = ledger.addExpense(user.getUsername(), description, amount, date, source, category);
        String message = "Expense saved: " + t.describe();
        String warning = ledger.reports().budgetWarning(user.getUsername(), category, date.substring(0, 7));
        if (warning != null) {
            message += "\n" + warning;
        }
        if (extra != null) {
            message += "\n" + extra;
        }
        sessions.flash(token, message);
        redirect(ex, "/home");
    }

    private void addIncome(HttpExchange ex, User user, String token, Form form) throws IOException {
        String description = form.get("description").trim();
        String category = form.get("category");
        try {
            long amount = Money.parseSen(form.get("amount"));
            if (description.isEmpty() || !Category.isIncomeCategory(category)) {
                sessions.flash(token, "Please enter a description and choose a category.");
            } else {
                Transaction t = ledger.addIncome(user.getUsername(), description, amount,
                        dateOrTodaySafe(form.get("date")), PaymentApp.MANUAL, category);
                sessions.flash(token, "Income saved: " + t.describe());
            }
        } catch (InvalidInputException e) {
            sessions.flash(token, e.getMessage());
        }
        redirect(ex, "/home");
    }

    private void paste(HttpExchange ex, User user, String token, Form form) throws IOException {
        String result = ledger.importNotifications(user.getUsername(), form.get("text"), today());
        String body = "<h1>Import result</h1><div class=\"flash\"><span class=\"stamp\">BELANJAWISE · IMPORTED</span><pre>"
                + Html.esc(result) + "</pre></div><div>"
                + "<div class=\"actions\" style=\"margin-top:12px\"><a class=\"button\" href=\"/home\">Home</a>"
                + "<a class=\"button secondary\" href=\"/transactions\">See transactions</a></div></div>";
        send(ex, 200, Html.page("Import result", user.getUsername(), false, null, body));
    }

    /** Three sample notifications from different apps for the "try" button on the Add page. */
    private static final String SAMPLE_PASTE = "Touch 'n Go eWallet: Payment of RM8.90 at TEALIVE SUNWAY PYRAMID successful.\n\n"
            + "GrabPay: You paid RM23.40 to Grab Food\n\n"
            + "Maybank MAE: You have transferred RM100.00 to Touch 'n Go eWallet";

    /**
     * What an import would do with the pasted text, without saving anything: one row per notification
     * with its app, shop, amount and the category it would get. Used by the live preview on the Add page.
     */
    private String pastePreview(User user, String text) {
        String[] blocks = WebLedger.splitBlocks(text);
        StringBuilder rows = new StringBuilder();
        long spending = 0;
        int found = 0;
        int problems = 0;
        for (int i = 0; i < blocks.length; i++) {
            try {
                ParsedNotification n = WebLedger.parseNotification(blocks[i]);
                String merchant = n.getMerchant() == null || n.getMerchant().isEmpty()
                        ? PaymentApp.label(n.getApp()) : n.getMerchant();
                String what;
                String amountClass = "a";
                String sign = "";
                if ("EXPENSE".equals(n.getType())) {
                    String category = ledger.classify(user.getUsername(), merchant);
                    what = category == null ? "New shop: the AI or you will pick the category" : Category.label(category);
                    spending += n.getAmountSen();
                    sign = "-";
                } else if ("INCOME".equals(n.getType())) {
                    what = "Money in";
                    amountClass = "a in";
                    sign = "+";
                } else {
                    what = "Between your own accounts, not spending";
                    amountClass = "a own";
                }
                rows.append("<div class=\"pv\"><i style=\"background:").append(Html.appInk(n.getApp())).append("\"></i>")
                        .append("<div><div class=\"m\">").append(Html.esc(merchant)).append("</div><div class=\"s\">")
                        .append(Html.esc(PaymentApp.label(n.getApp()))).append(" · ").append(Html.esc(what))
                        .append("</div></div><div class=\"").append(amountClass).append("\">").append(sign)
                        .append(Money.format(n.getAmountSen())).append("</div></div>");
                found++;
            } catch (Exception e) {
                String start = blocks[i].length() > 70 ? blocks[i].substring(0, 70) + "..." : blocks[i];
                rows.append("<div class=\"pv bad\"><i></i><div><div class=\"m\">").append(Html.esc(String.valueOf(e.getMessage())))
                        .append("</div><div class=\"s\">").append(Html.esc(start)).append("</div></div></div>");
                problems++;
            }
        }
        if (found + problems == 0) {
            return "";
        }
        StringBuilder out = new StringBuilder("<div class=\"pv-sum\"><span>").append(found)
                .append(found == 1 ? " payment found" : " payments found").append("</span>");
        if (spending > 0) {
            out.append("<span>").append(Money.format(spending)).append(" spending</span>");
        }
        if (problems > 0) {
            out.append("<span class=\"up\">").append(problems).append(problems == 1 ? " needs a look" : " need a look")
                    .append("</span>");
        }
        return out.append("</div>").append(rows).toString();
    }

    // ----- transactions -----

    private String transactionsPage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        YearMonth ym = YearMonth.parse(month);
        Transaction[] rows = ledger.transactions().forUserInMonth(user.getUsername(), month);
        StringBuilder b = new StringBuilder();
        b.append("<h1>Transactions</h1><div class=\"actions\" style=\"margin-bottom:16px\">")
                .append("<a class=\"button secondary\" href=\"/transactions?month=").append(ym.minusMonths(1))
                .append("\">&lt; ").append(ym.minusMonths(1)).append("</a><span class=\"big\" style=\"font-size:20px;padding:6px\">")
                .append(Html.esc(monthName(month))).append("</span><a class=\"button secondary\" href=\"/transactions?month=")
                .append(ym.plusMonths(1)).append("\">").append(ym.plusMonths(1)).append(" &gt;</a></div>");
        if (rows.length == 0) {
            b.append("<div class=\"card\"><p class=\"muted\">No transactions in this month. <a href=\"/add#paste\">Paste ")
                    .append("notifications</a> or try another month.</p></div>");
            return Html.page("Transactions", user.getUsername(), false, sessions.takeFlash(token), b.toString());
        }

        // filters: search, category and one chip per app used this month (work in the browser, no reload)
        b.append("<div class=\"filters\"><input id=\"tx-q\" type=\"search\" placeholder=\"Search shop or description\" ")
                .append("aria-label=\"Search transactions\"><select id=\"tx-cat\" aria-label=\"Category\">")
                .append("<option value=\"\">All categories</option>");
        String[][] groups = {Category.EXPENSE, Category.INCOME};
        for (int g = 0; g < groups.length; g++) {
            for (int c = 0; c < groups[g].length; c++) {
                b.append("<option value=\"").append(groups[g][c]).append("\">").append(Html.esc(Category.label(groups[g][c])))
                        .append("</option>");
            }
        }
        b.append("</select></div><div class=\"chips\" role=\"group\" aria-label=\"Payment app\">")
                .append("<button type=\"button\" data-app-chip=\"\" aria-pressed=\"true\">All apps</button>");
        for (int a = 0; a < PaymentApp.ALL.length; a++) {
            boolean used = false;
            for (int i = 0; i < rows.length && !used; i++) {
                used = PaymentApp.ALL[a].equals(rows[i].getSource());
            }
            if (used) {
                b.append("<button type=\"button\" data-app-chip=\"").append(PaymentApp.ALL[a]).append("\" aria-pressed=\"false\">")
                        .append("<i style=\"background:").append(Html.appInk(PaymentApp.ALL[a])).append("\"></i>")
                        .append(Html.esc(PaymentApp.label(PaymentApp.ALL[a]))).append("</button>");
            }
        }
        b.append("</div><p class=\"tx-count\" id=\"tx-count\" aria-live=\"polite\">").append(rows.length)
                .append(" transactions</p><div class=\"card\" data-filter-list>");
        for (int i = rows.length - 1; i >= 0; i--) {
            Transaction t = rows[i];
            String type = t.getType();
            String categoryLabel = t.getCategory() == null ? "" : Category.label(t.getCategory());
            String sign = "EXPENSE".equals(type) ? "-" : "INCOME".equals(type) ? "+" : "";
            String amountClass = "EXPENSE".equals(type) ? "tx-amt" : "INCOME".equals(type) ? "tx-amt in" : "tx-amt own";
            String search = (t.getDescription() + " " + PaymentApp.label(t.getSource()) + " " + categoryLabel).toLowerCase();
            b.append("<div class=\"tx\" data-app=\"").append(Html.esc(t.getSource())).append("\" data-cat=\"")
                    .append(Html.esc(t.getCategory())).append("\" data-text=\"").append(Html.esc(search)).append("\">")
                    .append("<i style=\"background:").append(Html.appInk(t.getSource())).append("\"></i>")
                    .append("<div class=\"tx-info\"><div>").append(Html.esc(t.getDescription())).append("</div><div class=\"muted small\">")
                    .append(Html.esc(t.getDate())).append(" \u00b7 ").append(Html.esc(PaymentApp.label(t.getSource())))
                    .append(categoryLabel.isEmpty() ? "" : " \u00b7 " + Html.esc(categoryLabel))
                    .append(" \u00b7 #").append(t.getId()).append("</div></div><div class=\"").append(amountClass).append("\">")
                    .append(sign).append(Money.format(t.getAmountSen())).append("</div><div class=\"tx-actions\">");
            String[] codes = "EXPENSE".equals(type) ? Category.EXPENSE : "INCOME".equals(type) ? Category.INCOME : null;
            if (codes != null) {
                b.append("<form method=\"post\" action=\"/transactions/category\">").append(Html.hidden("id", "" + t.getId()))
                        .append(Html.hidden("month", month))
                        .append(Html.categorySelect("category", codes, t.getCategory()).replace("<select ",
                                "<select aria-label=\"Category for " + Html.esc(t.getDescription()) + "\" "))
                        .append("<button class=\"secondary\">Change</button></form>")
                        .append("<form method=\"post\" action=\"/transactions/transfer\">").append(Html.hidden("id", "" + t.getId()))
                        .append(Html.hidden("month", month))
                        .append("<button class=\"secondary\" title=\"For money moved between your own bank and e-wallet ")
                        .append("accounts: it then counts as neither spending nor income\">Own transfer</button></form>");
            }
            b.append("<form method=\"post\" action=\"/transactions/delete\" ")
                    .append("onsubmit=\"return confirm('Delete this transaction? This cannot be undone.')\">")
                    .append(Html.hidden("id", "" + t.getId())).append(Html.hidden("month", month))
                    .append("<button class=\"linkish\">Delete</button></form></div></div>");
        }
        b.append("<p class=\"empty-filter\">No transactions match. Clear the search or choose All apps.</p></div>");
        return Html.page("Transactions", user.getUsername(), false, sessions.takeFlash(token), b.toString());
    }

    private void changeCategory(HttpExchange ex, User user, String token, Form form) throws IOException {
        Transaction t = ledger.findOwn(user.getUsername(), form.getInt("id", -1));
        String category = form.get("category");
        if (t != null && (("EXPENSE".equals(t.getType()) && Category.isExpenseCategory(category))
                || ("INCOME".equals(t.getType()) && Category.isIncomeCategory(category)))) {
            ledger.changeCategory(t, category);
            sessions.flash(token, "Category changed: " + t.describe());
        }
        redirect(ex, "/transactions?month=" + validMonth(form.get("month")));
    }

    private void markAsTransfer(HttpExchange ex, User user, String token, Form form) throws IOException {
        Transaction t = ledger.convertToTransfer(user.getUsername(), form.getInt("id", -1));
        if (t != null) {
            sessions.flash(token, "Now counted as a transfer between your own accounts (not spending or income): "
                    + t.describe());
        }
        redirect(ex, "/transactions?month=" + validMonth(form.get("month")));
    }

    private void loadDemo(HttpExchange ex, User user, String token) throws IOException {
        int added = ledger.addDemoData(user.getUsername(), LocalDate.now());
        sessions.flash(token, added == 0 ? "Demo data is only added to an account with no transactions yet."
                : "Added " + added + " demo transactions from the last four months.");
        redirect(ex, added == 0 ? "/settings" : "/home");
    }

    private void deleteTransaction(HttpExchange ex, User user, String token, Form form) throws IOException {
        if (ledger.delete(user.getUsername(), form.getInt("id", -1))) {
            sessions.flash(token, "Transaction deleted.");
        }
        redirect(ex, "/transactions?month=" + validMonth(form.get("month")));
    }

    // ----- report and advice -----

    private String reportPage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        String report = ledger.reports().monthlyReport(user.getUsername(), month);
        String file = ledger.files().saveReport(user.getUsername() + "_" + month + ".txt", report);
        String body = monthPicker("/report", month) + "<div class=\"card\"><pre>" + Html.esc(report)
                + "</pre></div><p class=\"muted\">Also saved to " + Html.esc(file) + ".</p>";
        return Html.page("Report " + month, user.getUsername(), false, sessions.takeFlash(token), body);
    }

    private String advicePage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        String name = user.getUsername();
        long income = ledger.profiles().getIncome(name);
        String advice;
        String source;
        try {
            advice = ledger.advisor().monthlyAdvice(name, ledger.reports().monthSummaryForAi(name, month), income);
            source = "Advice from AI, based on your spending in " + monthName(month) + ".";
        } catch (AIServiceException e) {
            advice = AdviceRules.basicAdvice(ledger.transactions().forUserInMonth(name, month), income);
            source = "AI advice is unavailable right now (" + e.getMessage() + "). Here are basic tips instead.";
        } catch (RuntimeException e) {
            advice = AdviceRules.basicAdvice(ledger.transactions().forUserInMonth(name, month), income);
            source = "AI advice is unavailable right now. Here are basic tips instead.";
        }
        String body = monthPicker("/advice", month) + "<div class=\"card\"><p class=\"muted\">" + Html.esc(source)
                + "</p><pre>" + Html.esc(advice) + "</pre></div>"
                + (income > 0 ? "" : "<p class=\"muted\">Tip: set your monthly income in <a href=\"/settings\">Settings</a> "
                + "to see your savings rate and savings tips.</p>");
        return Html.page("Advice " + month, name, false, sessions.takeFlash(token), body);
    }

    /** "Previous / Next month" links for a page that takes ?month=. */
    private String monthPicker(String path, String month) {
        YearMonth ym = YearMonth.parse(month);
        return "<h1>" + Html.esc(monthName(month)) + "</h1><div class=\"actions\" style=\"margin-bottom:16px\">"
                + "<a class=\"button secondary\" href=\"" + path + "?month=" + ym.minusMonths(1) + "\">&lt; "
                + ym.minusMonths(1) + "</a><a class=\"button secondary\" href=\"" + path + "?month=" + ym.plusMonths(1)
                + "\">" + ym.plusMonths(1) + " &gt;</a></div>";
    }

    // ----- budgets and settings -----

    private void setBudget(HttpExchange ex, User user, String token, Form form) throws IOException {
        String category = form.get("category");
        try {
            long limit = Money.parseSen(form.get("limit"));
            if (!Category.isExpenseCategory(category)) {
                sessions.flash(token, "Please choose a category for the budget.");
            } else {
                ledger.setBudget(user.getUsername(), category, limit);
                sessions.flash(token, "Budget saved: " + Category.label(category) + " " + Money.format(limit) + " a month.");
            }
        } catch (InvalidInputException e) {
            sessions.flash(token, "Budget: " + e.getMessage());
        }
        redirect(ex, "/home");
    }

    private String settingsPage(User user, String token) {
        long income = ledger.profiles().getIncome(user.getUsername());
        String current = income > 0 ? Money.format(income).substring(2).replace(",", "") : "";
        String body = "<h1>Settings</h1><div class=\"card\"><h2>Monthly income</h2>"
                + "<form method=\"post\" action=\"/settings/income\"><label for=\"inc\">Monthly income in RM "
                + "(blank = not set)</label><input id=\"inc\" name=\"income\" inputmode=\"decimal\" value=\""
                + Html.esc(current) + "\"><button>Save income</button></form>"
                + "<p class=\"muted\">Used only for your savings rate and savings tips.</p></div>"
                + "<div class=\"card\"><h2>AI</h2><p>" + (ledger.aiConfigured()
                ? "AI is set up (config.txt on the computer running BelanjaWise)."
                : "AI is not set up. BelanjaWise still works: you choose categories yourself and advice uses built-in rules.")
                + "</p><p class=\"muted\">The AI key is kept in config.txt on the computer that runs this page, never in the browser.</p></div>"
                + "<div class=\"card\"><h2>Demo data</h2><p class=\"muted\">Fills an empty account with four months of "
                + "realistic Malaysian payments (TNG, ShopeePay, GrabPay, MAE, CIMB), subscriptions and reloads, so you can "
                + "see the charts. Only works while this account has no transactions.</p>"
                + "<form method=\"post\" action=\"/settings/demo\"><button class=\"secondary\">Load demo data</button></form></div>";
        return Html.page("Settings", user.getUsername(), false, sessions.takeFlash(token), body);
    }

    private void setIncome(HttpExchange ex, User user, String token, Form form) throws IOException {
        String text = form.get("income").trim();
        try {
            long sen = text.isEmpty() ? 0 : Money.parseSen(text);
            ledger.setIncome(user.getUsername(), sen);
            sessions.flash(token, sen == 0 ? "Monthly income cleared." : "Monthly income saved: " + Money.format(sen));
        } catch (InvalidInputException e) {
            sessions.flash(token, "Income: " + e.getMessage());
        }
        redirect(ex, "/settings");
    }

    // ----- admin -----

    private String adminPage(User admin, String token, Form query) {
        String month = validMonth(query.get("month"));
        StringBuilder b = new StringBuilder();
        b.append(monthPicker("/admin", month).replace("<h1>", "<h1>Admin - "));
        String report = ledger.reports().systemReport(month);
        ledger.files().saveReport("system_" + month + ".txt", report);
        b.append("<div class=\"card\"><h2>System report</h2><pre>").append(Html.esc(report)).append("</pre></div>");
        User[] users = ledger.allUsers();
        b.append("<div class=\"card\"><h2>Users</h2>");
        for (int i = 0; i < users.length; i++) {
            b.append("<div>").append(Html.esc(users[i].getUsername())).append(" <span class=\"muted\">")
                    .append(users[i].getRole()).append("</span></div>");
        }
        b.append("<p class=\"muted\">Deleting users and editing keywords: use the console version (scripts/run).</p></div>");
        b.append("<div class=\"card\"><h2>AI log</h2><pre>").append(Html.esc(ledger.files().readAiLog())).append("</pre></div>");
        return Html.page("Admin", admin.getUsername(), true, sessions.takeFlash(token), b.toString());
    }

    // ----- helpers -----

    private static String today() {
        return LocalDate.now().toString();
    }

    private static String thisMonth() {
        return today().substring(0, 7);
    }

    /** A valid yyyy-MM from the text, or this month. */
    private static String validMonth(String text) {
        try {
            return YearMonth.parse(text == null ? "" : text.trim()).toString();
        } catch (DateTimeParseException e) {
            return thisMonth();
        }
    }

    /** "December 2026" from "2026-12". */
    private static String monthName(String month) {
        YearMonth ym = YearMonth.parse(month);
        String m = ym.getMonth().toString();
        return m.charAt(0) + m.substring(1).toLowerCase() + " " + ym.getYear();
    }

    /** Blank means today; otherwise a strict yyyy-MM-dd date, or null when invalid. */
    private static String dateOrToday(String text) {
        String t = text == null ? "" : text.trim();
        if (t.isEmpty()) {
            return today();
        }
        try {
            return LocalDate.parse(t).toString();
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Like dateOrToday, but an invalid date also means today. */
    private static String dateOrTodaySafe(String text) {
        String d = dateOrToday(text);
        return d == null ? today() : d;
    }

    /** The session token from the request's cookie, or null. */
    private static String cookie(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) {
            return null;
        }
        String[] parts = header.split(";");
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.startsWith(COOKIE + "=")) {
                return p.substring(COOKIE.length() + 1);
            }
        }
        return null;
    }

    /** The request body as UTF-8 text (at most MAX_BODY bytes). */
    private static String readBody(HttpExchange ex) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream in = ex.getRequestBody()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) > 0 && bytes.size() < MAX_BODY) {
                bytes.write(buffer, 0, n);
            }
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    /** Sends an HTML page. */
    private static void send(HttpExchange ex, int status, String html) throws IOException {
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.getResponseHeaders().set("X-Frame-Options", "DENY");
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }

    /** Sends the browser to another page (after a form is submitted). */
    private static void redirect(HttpExchange ex, String location) throws IOException {
        ex.getResponseHeaders().set("Location", location);
        ex.sendResponseHeaders(303, -1);
    }
}
