package belanjawise.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.File;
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
import belanjawise.BalanceChange;
import belanjawise.AdviceRules;
import belanjawise.Budget;
import belanjawise.Category;
import belanjawise.InvalidInputException;
import belanjawise.Money;
import belanjawise.MoneyAccount;
import belanjawise.ParsedNotification;
import belanjawise.PaymentApp;
import belanjawise.Transaction;
import belanjawise.User;

/**
 * The BelanjaWise web app: a small HTTP server (built into the JDK, no libraries) whose pages call
 * the same classes as the console menus. Pages are plain HTML forms, so it works in any phone or
 * computer browser, and it can be installed on a phone's home screen (see Pwa). Every page is in
 * English, Chinese or Malay (see I18n). Requests are handled one at a time, so the stores are never
 * used by two requests at once (and the per-request fields below are safe).
 */
public class WebServer implements HttpHandler {

    private static final String COOKIE = "bw_session";
    private static final String LANG_COOKIE = "bw_lang";
    /** Set on the first request from the Android app, so its later requests count as in the app even without its user agent. */
    static final String APP_COOKIE = "bw_app";
    private static final int MAX_BODY = 200_000;

    private final WebLedger ledger;
    private final Sessions sessions;
    /** Slows down password guessing (in memory). */
    private final LoginGuard loginGuard = new LoginGuard();
    /** Notifications the phone already uploaded, so a retry is not saved twice. */
    private final UploadGuard uploadGuard;
    private HttpServer server;

    /** The language of the request being handled (one request at a time). */
    private String lang = I18n.EN;
    /** The path and query of the request being handled, for the language switcher. */
    private String here = "/";
    /** True when the request comes from the BelanjaWise Android app (its WebView adds APP_AGENT to the user agent). */
    private boolean inApp = false;
    private static final boolean APP_PREVIEW = "1".equals(System.getenv("BELANJAWISE_APP_PREVIEW"));

    /** What the Android app adds to its user agent. */
    static final String APP_AGENT = "BelanjaWiseApp/";

    /** @param ledger the data and services the pages use; logins are kept in its data folder */
    public WebServer(WebLedger ledger) {
        this.ledger = ledger;
        this.sessions = new Sessions(new File(ledger.dataDir(), "sessions.txt"), ledger::pushToCloud);
        this.uploadGuard = new UploadGuard(new File(ledger.dataDir(), "upload_keys.txt"), ledger::pushToCloud);
    }

    /** Starts listening on every network interface at this port. */
    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this);
        server.start();
    }

    /** The port the server listens on (useful after start(0), which picks a free one). */
    public int port() {
        return server.getAddress().getPort();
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
            lang = I18n.pick(cookie(ex, LANG_COOKIE), ex.getRequestHeaders().getFirst("Accept-Language"));
            String raw = ex.getRequestURI().getRawQuery();
            here = ex.getRequestURI().getPath() + (raw == null ? "" : "?" + raw);
            String agent = ex.getRequestHeaders().getFirst("User-Agent");
            // BELANJAWISE_APP_PREVIEW=1 shows the app pages in a desktop browser, for local design checks
            boolean appAgent = agent != null && agent.contains(APP_AGENT);
            boolean appCookie = "1".equals(cookie(ex, APP_COOKIE));
            if (appAgent && !appCookie) {
                ex.getResponseHeaders().add("Set-Cookie", APP_COOKIE + "=1; Path=/; Max-Age=31536000; HttpOnly; SameSite=Lax"
                        + secure(ex));
            }
            inApp = appAgent || appCookie || APP_PREVIEW;
            route(ex);
        } catch (RuntimeException e) {
            send(ex, 500, page(t("Something went wrong"), null, false, null,
                    "<div class=\"card\"><h1>" + esc(t("Something went wrong")) + "</h1><p>"
                            + esc(String.valueOf(e.getMessage())) + "</p><a class=\"button\" href=\"/\">"
                            + esc(t("Back")) + "</a></div>"));
        } finally {
            ex.close();
        }
    }

    private void route(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        boolean post = "POST".equalsIgnoreCase(ex.getRequestMethod());
        Form query = new Form(ex.getRequestURI().getRawQuery());

        // Files every visitor may load: the installable-app parts and the language switch.
        if (path.equals("/manifest.webmanifest")) {
            sendBytes(ex, "application/manifest+json; charset=utf-8", Pwa.manifest(lang).getBytes(StandardCharsets.UTF_8),
                    "no-cache");
            return;
        } else if (path.equals("/sw.js")) {
            sendBytes(ex, "text/javascript; charset=utf-8", Pwa.serviceWorker().getBytes(StandardCharsets.UTF_8), "no-cache");
            return;
        } else if (path.equals("/icon-192.png") || path.equals("/favicon.ico") || path.equals("/apple-touch-icon.png")) {
            sendBytes(ex, "image/png", Pwa.icon192(), "public, max-age=604800");
            return;
        } else if (path.equals("/icon-512.png")) {
            sendBytes(ex, "image/png", Pwa.icon512(), "public, max-age=604800");
            return;
        } else if (path.equals("/offline")) {
            send(ex, 200, page(t("Offline"), null, false, null, "<div class=\"card\"><h1>" + esc(t("You are offline"))
                    + "</h1><p>" + esc(t("BelanjaWise needs the internet to load your data. Try again when you are connected."))
                    + "</p><a class=\"button\" href=\"/home\">" + esc(t("Try again")) + "</a></div>"));
            return;
        } else if (path.equals("/lang")) {
            switchLanguage(ex, query);
            return;
        }

        Form form = post ? new Form(readBody(ex)) : new Form("");
        String token = cookie(ex, COOKIE);
        String username = sessions.user(token);
        User user = username == null ? null : ledger.find(username);
        if (username != null && user == null) {
            sessions.end(token); // the account was deleted
        }

        if (path.equals("/api/notifications")) {
            apiNotifications(ex, user, post, form);
        } else if (path.equals("/login") && post) {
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
            send(ex, 200, addPage(user, token, null));
        } else if (path.equals("/share")) {
            send(ex, 200, addPage(user, token, sharedText(query)));
        } else if (path.equals("/subscriptions")) {
            send(ex, 200, subscriptionsPage(user, token));
        } else if (path.equals("/transactions/transfer") && post) {
            markAsTransfer(ex, user, token, form);
        } else if (path.equals("/transactions/expense") && post) {
            markAsExpense(ex, user, token, form);
        } else if (path.equals("/review/keep") && post) {
            keepAsItIs(ex, user, token, form);
        } else if (path.equals("/transactions/edit") && post) {
            saveEdit(ex, user, token, form);
        } else if (path.equals("/transactions/edit")) {
            editPage(ex, user, query);
        } else if (path.equals("/expense") && post) {
            addExpense(ex, user, token, form);
        } else if (path.equals("/expense/confirm") && post) {
            confirmExpense(ex, user, token, form);
        } else if (path.equals("/income") && post) {
            addIncome(ex, user, token, form);
        } else if (path.equals("/paste/preview") && post) {
            send(ex, 200, pastePreview(user, form.get("text")));
        } else if (path.equals("/paste") && post) {
            paste(ex, user, form);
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
        } else if (path.equals("/money")) {
            send(ex, 200, moneyPage(user, token));
        } else if (path.equals("/money/add") && post) {
            addMoneyAccount(ex, user, token, form);
        } else if (path.equals("/money/update") && post) {
            updateMoneyAccount(ex, user, token, form);
        } else if (path.equals("/money/delete") && post) {
            deleteMoneyAccount(ex, user, token, form);
        } else if (path.equals("/insights")) {
            send(ex, 200, insightsPage(user, token));
        } else if (path.equals("/insights/week.txt")) {
            WeeklyReview week = WeeklyReview.of(ledger.userData(user.getUsername()));
            ex.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"belanjawise-week-" + week.to + ".txt\"");
            sendBytes(ex, "text/plain; charset=utf-8", week.text(lang).getBytes(StandardCharsets.UTF_8), "no-store");
        } else if (path.equals("/planning")) {
            send(ex, 200, planningPage(user, token, query));
        } else if (path.equals("/goals/add") && post) {
            addGoal(ex, user, token, form);
        } else if (path.equals("/goals/save") && post) {
            saveToGoal(ex, user, token, form);
        } else if (path.equals("/goals/delete") && post) {
            deleteGoal(ex, user, token, form);
        } else if (path.equals("/settings")) {
            send(ex, 200, settingsPage(user, token));
        } else if (path.equals("/settings/export.txt")) {
            ex.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"belanjawise-my-data-" + LocalDate.now()
                    + ".txt\"");
            sendBytes(ex, "text/plain; charset=utf-8", ledger.exportText(user.getUsername(), lang).getBytes(StandardCharsets.UTF_8),
                    "no-store");
        } else if (path.equals("/settings/income") && post) {
            setIncome(ex, user, token, form);
        } else if (path.equals("/settings/delete") && post) {
            deleteMyData(ex, user, token, form);
        } else {
            send(ex, 404, page(t("Page not found"), user.getUsername(), false, null,
                    "<div class=\"card\"><h1>" + esc(t("Page not found")) + "</h1><a class=\"button\" href=\"/home\">"
                            + esc(t("Home")) + "</a></div>"));
        }
    }

    // ----- language -----

    private void switchLanguage(HttpExchange ex, Form query) throws IOException {
        String to = query.get("to");
        if (I18n.isKnown(to)) {
            ex.getResponseHeaders().add("Set-Cookie", LANG_COOKIE + "=" + to + "; Path=/; Max-Age=31536000; SameSite=Lax"
                    + secure(ex));
        }
        redirect(ex, safeBack(query.get("back")));
    }

    /** A path on this site to go back to (never another site), or "/". */
    static String safeBack(String back) {
        if (back == null || !back.startsWith("/") || back.startsWith("//") || back.contains("\\")
                || back.contains("\r") || back.contains("\n")) {
            return "/";
        }
        return back;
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
        if (inApp) {
            return appLoginPage(problem);
        }
        StringBuilder b = new StringBuilder();
        b.append("<div class=\"note\">").append(Html.MICRO)
                .append("<div class=\"note-head\"><a class=\"brand\" href=\"/\">").append(Note.mark())
                .append("<span>BelanjaWise</span></a><span class=\"tag-line\">").append(esc(t("Hold the note to the light:")))
                .append(" <b>").append(esc(t("move your pointer over it"))).append("</b></span></div>")
                .append("<section class=\"face\" aria-labelledby=\"hero-title\">")
                // the hidden watermark and microprint, shown only where the pointer "shines" on the note
                .append("<div class=\"watermark\" aria-hidden=\"true\"><div class=\"wm-lines\">")
                .append("SATU LEJAR BELANJAWISE ONE LEDGER ".repeat(60)).append("</div><div class=\"wm-big\">BW</div></div>")
                .append("<div class=\"thread\" aria-hidden=\"true\"></div>");

        // the value numeral, headline and promise
        b.append("<div class=\"value\"><div class=\"rm\" aria-label=\"").append(esc(t("RM1,284, a sample month")))
                .append("\"><small>RM</small><span data-count=\"128400\" data-dec=\"0\">1,284</span></div>")
                .append("<span class=\"denom\">").append(esc(t("A sample month: six apps, one total"))).append("</span>")
                .append("<h1 id=\"hero-title\">").append(esc(t("Every payment app in one ledger."))).append("</h1>")
                .append("<p>").append(esc(t("Paste the payment notifications from Touch 'n Go, ShopeePay, GrabPay, Boost and "
                        + "your bank. BelanjaWise sorts every payment into a category and shows where the month went.")))
                .append("</p></div>");

        // the rosette: one strand per app
        b.append("<div class=\"art\">").append(Note.rosette(true))
                .append("<span class=\"serial serial-no\" aria-hidden=\"true\">BW ")
                .append(LocalDate.now().toString().replace("-", "")).append("</span></div>");

        // the clear window: log in, or open the register form
        b.append("<div class=\"window\"><h2>").append(esc(t("Log in"))).append("</h2>")
                .append(problem == null ? "" : "<div class=\"warn\" role=\"alert\">" + esc(t(problem)) + "</div>")
                .append("<form method=\"post\" action=\"/login\">")
                .append("<label for=\"u\">").append(esc(t("Username"))).append("</label>")
                .append("<input id=\"u\" name=\"username\" autocomplete=\"username\" autocapitalize=\"none\" required>")
                .append("<label for=\"p\">").append(esc(t("Password"))).append("</label>")
                .append("<input id=\"p\" name=\"password\" type=\"password\" autocomplete=\"current-password\" required>")
                .append("<button>").append(esc(t("Log in"))).append("</button></form>")
                .append("<details id=\"join\"").append(problem != null && !"Wrong username or password.".equals(problem) ? " open" : "")
                .append("><summary>").append(esc(t("New here? Create an account"))).append("</summary>")
                .append("<form method=\"post\" action=\"/register\">")
                .append("<label for=\"ru\">").append(esc(t("Username (no spaces)"))).append("</label>")
                .append("<input id=\"ru\" name=\"username\" autocomplete=\"username\" autocapitalize=\"none\" required>")
                .append("<label for=\"rp\">").append(esc(t("Password"))).append("</label>")
                .append("<input id=\"rp\" name=\"password\" type=\"password\" autocomplete=\"new-password\" required>")
                .append("<label for=\"ri\">").append(esc(t("Monthly income in RM (optional)"))).append("</label>")
                .append("<input id=\"ri\" name=\"income\" inputmode=\"decimal\" placeholder=\"").append(esc(t("e.g. 3000")))
                .append("\"><p class=\"hint\">").append(esc(t("With your income you also get your savings rate and savings tips.")))
                .append("</p><button class=\"secondary\">").append(esc(t("Create account"))).append("</button></form></details></div>");
        b.append("</section>");

        // the billing block: the six apps and the one rule that matters
        b.append("<div class=\"billing\">");
        for (int i = 0; i < NOTE_APPS.length; i++) {
            b.append("<div data-s=\"").append(i).append("\"><i style=\"background:var(").append(NOTE_APPS[i][1])
                    .append(")\"></i>").append(esc(NOTE_APPS[i][0])).append("</div>");
        }
        b.append("<div>").append(esc(t("Reloads between your own accounts are not counted as spending"))).append("</div></div>");
        if (PUBLIC_DEMO) {
            b.append("<p class=\"notice\"><strong>").append(esc(t("Public demo."))).append("</strong> ")
                    .append(esc(t("Don't reuse a password from another site and don't enter bank card or account numbers.")))
                    .append(ledger.usesCloud() ? "" : " " + esc(t("Everything is deleted when the server restarts.")))
                    .append("</p>");
        }
        b.append(Html.MICRO).append("</div>");

        // how it works, told as a scroll story
        b.append(Story.html(lang));
        return Html.landing(lang, here, t("Log in"), b.toString());
    }

    private void login(HttpExchange ex, Form form) throws IOException {
        String username = form.get("username");
        if (loginGuard.isLocked(username)) {
            send(ex, 200, loginPage("Too many wrong passwords. Please wait 5 minutes and try again."));
            return;
        }
        User user = ledger.login(username, form.get("password"));
        if (user == null) {
            loginGuard.failed(username);
            send(ex, 200, loginPage("Wrong username or password."));
            return;
        }
        loginGuard.succeeded(username);
        String token = sessions.start(user.getUsername());
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + token + "; Path=/; Max-Age=" + Sessions.LIFETIME_SECONDS
                + "; HttpOnly; SameSite=Lax" + secure(ex));
        redirect(ex, user instanceof AdminUser ? "/admin" : "/home");
    }

    private void register(HttpExchange ex, Form form) throws IOException {
        String problem = ledger.register(form.get("username"), form.get("password"), form.get("income"));
        if (problem != null) {
            send(ex, 200, loginPage(problem));
            return;
        }
        loginGuard.succeeded(form.get("username")); // a new account starts with no failed logins
        login(ex, form);
    }

    // ----- add -----

    /**
     * The Add page: expense, paste notifications, income and budgets.
     *
     * @param shared text shared from another app (opens the import form with it), or null
     */
    private String addPage(User user, String token, String shared) {
        String name = user.getUsername();
        StringBuilder b = new StringBuilder();
        b.append("<h1>").append(esc(t("Add"))).append("</h1>");

        if (inApp && shared == null) {
            b.append(phoneAppCard());
        }
        b.append(pasteCard(shared));

        // add expense
        b.append("<div class=\"card\"><h2>").append(esc(t("Add an expense"))).append("</h2>")
                .append("<form method=\"post\" action=\"/expense\">")
                .append("<label for=\"d\">").append(esc(t("Merchant or description"))).append("</label>")
                .append("<input id=\"d\" name=\"description\" required placeholder=\"")
                .append(esc(t("e.g. Restoran Ali Maju"))).append("\">")
                .append("<div class=\"row\"><div><label for=\"a\">").append(esc(t("Amount (RM)"))).append("</label>")
                .append("<input id=\"a\" name=\"amount\" inputmode=\"decimal\" required placeholder=\"12.50\"></div>")
                .append("<div><label for=\"dt\">").append(esc(t("Date"))).append("</label>")
                .append("<input id=\"dt\" name=\"date\" type=\"date\" value=\"").append(today()).append("\"></div></div>")
                .append("<label for=\"s\">").append(esc(t("Paid with"))).append("</label>")
                .append(Html.appSelect("source", null).replace("<select ", "<select id=\"s\" "))
                .append("<button>").append(esc(t("Add expense"))).append("</button></form>")
                .append("<p class=\"muted\">").append(esc(t("The category is chosen automatically: your own earlier "
                        + "choices first, then Malaysian keywords, then AI. If none of them knows the shop, you pick it.")))
                .append("</p></div>");

        // add income
        b.append("<div class=\"card\"><h2>").append(esc(t("Add income"))).append("</h2>")
                .append("<form method=\"post\" action=\"/income\">")
                .append("<label for=\"id\">").append(esc(t("Description"))).append("</label>")
                .append("<input id=\"id\" name=\"description\" required placeholder=\"").append(esc(t("e.g. Part-time job")))
                .append("\"><div class=\"row\"><div><label for=\"ia\">").append(esc(t("Amount (RM)"))).append("</label>")
                .append("<input id=\"ia\" name=\"amount\" inputmode=\"decimal\" required></div>")
                .append("<div><label for=\"ic\">").append(esc(t("Category"))).append("</label>")
                .append(Html.categorySelect(lang, "category", Category.INCOME, Category.OTHER_INCOME)
                        .replace("<select ", "<select id=\"ic\" "))
                .append("</div></div><input type=\"hidden\" name=\"date\" value=\"").append(today()).append("\">")
                .append("<button class=\"secondary\">").append(esc(t("Add income"))).append("</button></form></div>");

        // budgets
        BudgetAlerts.Status[] budgets = BudgetAlerts.forMonth(ledger.budgets().forUser(name),
                ledger.transactions().forUser(name), thisMonth());
        b.append("<div class=\"card\" id=\"budgets\"><h2>").append(esc(t("Monthly budgets"))).append("</h2>");
        int shown = 0;
        for (int i = 0; i < budgets.length; i++) {
            if (budgets[i].limit > 0) {
                b.append(budgetBar(budgets[i]));
                shown++;
            }
        }
        if (shown == 0) {
            b.append("<p class=\"muted\">").append(esc(t("No budgets yet. You get a warning when a category spends faster "
                    + "than the month goes, when it reaches 80%, and when it goes over."))).append("</p>");
        }
        b.append("<form method=\"post\" action=\"/budget\"><div class=\"row\"><div><label for=\"bc\">")
                .append(esc(t("Category"))).append("</label>")
                .append(Html.categorySelect(lang, "category", Category.EXPENSE, null).replace("<select ", "<select id=\"bc\" "))
                .append("</div><div><label for=\"bl\">").append(esc(t("Limit (RM)"))).append("</label>")
                .append("<input id=\"bl\" name=\"limit\" inputmode=\"decimal\" required></div></div>")
                .append("<p class=\"muted small\">").append(esc(t("Enter 0 to remove a budget."))).append("</p>")
                .append("<button class=\"secondary\">").append(esc(t("Save budget"))).append("</button></form></div>");

        return page(t("Add"), name, false, sessions.takeFlash(token), b.toString());
    }

    private String pasteCard(String shared) {
        return "<div class=\"card\" id=\"paste\"><h2>" + esc(t("Paste payment notifications")) + "</h2>"
                + (shared == null ? "" : "<p class=\"muted\">" + esc(t("Shared from another app. Check it, then press Import.")) + "</p>")
                + "<form method=\"post\" action=\"/paste\">"
                + "<label for=\"n\">" + esc(t("One or more notifications from any app (blank line between them)")) + "</label>"
                + "<textarea id=\"n\" name=\"text\" required data-preview=\"paste-preview\" "
                + "placeholder=\"You have paid RM12.50 to Restoran ABC"
                + "&#10;&#10;ShopeePay: Payment of RM30.00 to 99 Speedmart successful\">"
                + (shared == null ? "" : esc(shared)) + "</textarea>"
                + "<div class=\"paste-tools\"><button>" + esc(t("Import")) + "</button>"
                + "<button type=\"button\" class=\"secondary\" data-sample=\"" + esc(SAMPLE_PASTE) + "\">"
                + esc(t("Try three sample notifications")) + "</button></div></form>"
                + "<div class=\"preview\" id=\"paste-preview\" aria-live=\"polite\"></div></div>";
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
                    what = category == null ? t("New shop: the AI or you will pick the category") : I18n.category(lang, category);
                    spending += n.getAmountSen();
                    sign = "-";
                } else if ("INCOME".equals(n.getType())) {
                    what = t("Money in");
                    amountClass = "a in";
                    sign = "+";
                } else {
                    what = t("Between your own accounts, not spending");
                    amountClass = "a own";
                }
                rows.append("<div class=\"pv\"><i style=\"background:").append(Html.appInk(n.getApp())).append("\"></i>")
                        .append("<div><div class=\"m\">").append(esc(merchant)).append("</div><div class=\"s\">")
                        .append(esc(PaymentApp.label(n.getApp()))).append(" · ").append(esc(what))
                        .append("</div></div><div class=\"").append(amountClass).append("\">").append(sign)
                        .append(Money.format(n.getAmountSen())).append("</div></div>");
                found++;
            } catch (Exception e) {
                String start = blocks[i].length() > 70 ? blocks[i].substring(0, 70) + "..." : blocks[i];
                rows.append("<div class=\"pv bad\"><i></i><div><div class=\"m\">").append(esc(t(String.valueOf(e.getMessage()))))
                        .append("</div><div class=\"s\">").append(esc(start)).append("</div></div></div>");
                problems++;
            }
        }
        if (found + problems == 0) {
            return "";
        }
        StringBuilder out = new StringBuilder("<div class=\"pv-sum\"><span>")
                .append(esc(found == 1 ? t("1 payment found") : t("{0} payments found", found))).append("</span>");
        if (spending > 0) {
            out.append("<span>").append(esc(t("{0} spending", Money.format(spending)))).append("</span>");
        }
        if (problems > 0) {
            out.append("<span class=\"up\">").append(esc(problems == 1 ? t("1 needs a look") : t("{0} need a look", problems)))
                    .append("</span>");
        }
        return out.append("</div>").append(rows).toString();
    }

    /** The text another app shared to /share (title, text and link, without repeats), or "". */
    static String sharedText(Form query) {
        String[] parts = {query.get("title"), query.get("text"), query.get("url")};
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i] == null ? "" : parts[i].trim();
            if (!p.isEmpty() && s.indexOf(p) < 0) {
                if (s.length() > 0) {
                    s.append('\n');
                }
                s.append(p);
            }
        }
        return s.toString();
    }

    // ----- dashboard -----

    private String dashboardPage(User user, String token) {
        String name = user.getUsername();
        LocalDate now = LocalDate.now();
        Transaction[] mine = ledger.transactions().forUser(name);
        Insights in = new Insights(mine, now);
        long income = ledger.profiles().getIncome(name);
        long mtd = in.monthToDate();
        UserData data = ledger.userData(name);
        Forecast fc = data.forecast();
        SafeToSpend safe = data.safeToSpend();
        Finding[] alerts = Findings.alerts(data, lang);
        long forecast = fc.expected;
        String month = thisMonth();
        long[] daily = in.dailyThisMonth();
        StringBuilder b = new StringBuilder();

        // 01 the month printed as a note: the total, a rosette whose strands are as thick as each app's share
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
                    .append(Html.appInk(PaymentApp.ALL[i])).append("\"></i><span>").append(esc(PaymentApp.label(PaymentApp.ALL[i])))
                    .append("</span><b>").append(Money.format(spent)).append(" \u00b7 ").append(Charts.percent(spent, mtd))
                    .append("%</b></div>");
        }
        if (inApp) {
            b.append(appHome(name, in, mine, now, income, mtd, forecast, daily, month, safe,
                    alerts.length > 0 ? alerts[0] : null));
        } else {
            b.append("<section class=\"dash-note\" id=\"c-month\" aria-labelledby=\"m-title\"><div><h1 id=\"m-title\">")
                    .append(esc(t("Spent in {0}", I18n.monthName(lang, month)))).append("</h1><div class=\"rm\"><small>RM</small>")
                    .append("<span data-count=\"").append(mtd).append("\">").append(Money.format(mtd).replaceFirst("^RM", ""))
                    .append("</span></div>").append(delta(mtd, in.lastMonthSameDay(), "last month by this day"))
                    .append("<span class=\"d\">").append(esc(appsUsed == 0 ? t("No payments yet this month")
                            : appsUsed == 1 ? t("across 1 app") : t("across {0} apps", appsUsed))).append("</span>")
                    .append(inApp ? "" : "<div class=\"actions\"><a class=\"button\" href=\"/add#paste\">"
                            + esc(t("Paste notifications")) + "</a><a class=\"button secondary\" href=\"/add\">"
                            + esc(t("Add expense")) + "</a></div>")
                    .append("</div>")
                    .append("<div class=\"art-mini\">").append(Note.rosette(false, weights)).append("</div>")
                    .append("<div class=\"apps-key\">")
                    .append(appsUsed == 0 ? "<p class=\"muted\">" + esc(t("Each app you pay with becomes one strand of this rosette."))
                            + "</p>" : key.toString())
                    .append("</div></section>");
        }

        // 02 smart alerts: what needs attention, most important first
        String alertLine = alerts.length == 0 ? esc(t("Nothing needs your attention right now."))
                : alerts.length == 1 ? t("{0} needs your attention.", "<b>" + esc(t("1 thing")) + "</b>")
                : t("{0} need your attention.", "<b>" + esc(t("{0} things", alerts.length)) + "</b>");
        b.append("<section class=\"chap\" id=\"c-alerts\"")
                .append(alerts.length > 0 && alerts[0].level >= Finding.WARN ? " data-tone=\"warn\"" : "").append(">")
                .append(Chapters.head(2, 3, alertLine)).append(HomeCards.alerts(lang, alerts, 3, inApp)).append("</section>");

        // 03 the month: safe to spend, the forecast, all the money, and the month at a glance
        String paceLine;
        if (!safe.known()) {
            paceLine = mtd == 0 ? esc(t("Nothing spent yet this month. Paste a notification to begin."))
                    : t("At this pace, the month ends at {0}.", "<b>" + Money.format(forecast) + "</b>");
        } else if (safe.safe < 0) {
            paceLine = t("You are {0} past your income this month.", "<b>" + Money.format(-safe.safe) + "</b>");
        } else {
            paceLine = t("You can still spend {0} this month, about {1} a day.", "<b>" + Money.format(safe.safe) + "</b>",
                    Money.format(safe.perDay));
        }
        b.append("<section class=\"chap\" id=\"c-pace\"").append(safe.known() && safe.safe < 0 ? " data-tone=\"warn\"" : "")
                .append(">").append(Chapters.head(3, 3, paceLine)).append("<div class=\"home-grid\">");
        if (!inApp) {
            b.append(HomeCards.safe(lang, safe, false));
        }
        b.append(HomeCards.forecast(lang, fc, safe.known() ? safe.income : 0, inApp))
                .append(MoneyView.homeCard(lang, ledger.money(name))).append("</div>");
        b.append("<div class=\"tiles\">");
        b.append(tile(t("Today"), Money.format(in.spentToday()), delta(in.spentToday(), in.spentYesterday(), "yesterday")));
        b.append(tile(t("This week"), Money.format(in.thisWeekToDate()),
                delta(in.thisWeekToDate(), in.lastWeekSamePeriod(), "last week by this day")));
        b.append(tile(t("Received"), Money.format(in.receivedMonthToDate()),
                "<span class=\"d\">" + esc(t("this month, refunds included")) + "</span>"));
        if (safe.known()) {
            long saved = safe.income - forecast;
            b.append(tile(t("Expected savings"), Money.format(Math.max(0, saved)),
                    "<span class=\"d" + (saved < 0 ? " up\">" + esc(t("Forecast is {0} over your income", Money.format(-saved)))
                            : "\">" + esc(t("{0}% of your {1} income", Charts.percent(saved, safe.income),
                            Money.format(safe.income)))) + "</span>"));
        }
        b.append("</div><p class=\"more-links\"><a href=\"/insights\">").append(esc(t("Spending analytics and blind spots")))
                .append(" \u2192</a> <a href=\"/planning\">").append(esc(t("Budgets and goals"))).append(" \u2192</a></p>")
                .append("</section>");

        if (inApp) {
            b.append(phoneAppCard());
        }
        if (mtd == 0 && in.lastMonthTotal() == 0) {
            b.append("<div class=\"card\"><h2>").append(esc(t("Get started"))).append("</h2><ol class=\"steps\">");
            if (!inApp) {
                b.append("<li><div><b>").append(esc(t("Paste your own notifications"))).append("</b><span>")
                    .append(esc(t("From Touch 'n Go, ShopeePay, GrabPay, Boost or your bank. You see what will be saved before you "
                            + "import."))).append("</span></div><a class=\"button secondary\" href=\"/add#paste\">")
                    .append(esc(t("Paste"))).append("</a></li>");
            }
            b.append("<li").append(income > 0 ? " class=\"done\"" : "").append("><div><b>")
                    .append(esc(t("Set your monthly income"))).append("</b><span>")
                    .append(esc(t("Unlocks your savings rate and savings tips."))).append("</span></div>")
                    .append(income > 0 ? "<span>" + esc(t("Done")) + "</span>" : "<a class=\"button secondary\" href=\"/settings\">"
                            + esc(t("Set income")) + "</a>")
                    .append("</li></ol></div>");
        }

        b.append(Chapters.rail(lang, new String[][] {{"c-month", t("The month")}, {"c-alerts", t("Smart alerts")},
            {"c-pace", t("Safe to spend")}}));

        return page(t("Home"), name, false, sessions.takeFlash(token), b.toString());
    }

    // ----- insights -----

    /** Insights: blind spots first, then the month's spending by day, category, app and week, and subscriptions. */
    private String insightsPage(User user, String token) {
        String name = user.getUsername();
        LocalDate now = LocalDate.now();
        Insights in = new Insights(ledger.transactions().forUser(name), now);
        UserData data = ledger.userData(name);
        Finding[] spots = Findings.blindSpots(data, lang);
        StringBuilder b = new StringBuilder("<h1>").append(esc(t("Insights"))).append("</h1>");
        String spotLine = spots.length == 0 ? esc(t("No blind spots found in your recent spending."))
                : spots.length == 1 ? t("{0} you may not have noticed.", "<b>" + esc(t("1 thing")) + "</b>")
                : t("{0} you may not have noticed.", "<b>" + esc(t("{0} things", spots.length)) + "</b>");
        b.append("<section class=\"chap\" id=\"c-spots\"").append(spots.length > 0 ? " data-tone=\"warn\"" : "").append(">")
                .append(Chapters.head(1, 7, spotLine));
        if (spots.length == 0) {
            b.append("<p class=\"card muted\">").append(esc(t("BelanjaWise looks for small payments that add up, payments far "
                    + "above your usual, and categories that keep growing. Nothing stands out right now."))).append("</p>");
        } else {
            b.append("<p class=\"muted small\">").append(esc(t("Blind spots: patterns in your own payments that are easy to "
                    + "miss. Each one shows the payments behind it."))).append("</p>")
                    .append(Cards.list(lang, spots, 0, spots.length, "/insights"));
        }
        b.append("</section>");
        WeeklyReview week = WeeklyReview.of(data);
        b.append("<section class=\"chap\" id=\"c-week\">").append(Chapters.head(2, 7, esc(week.verdict(lang))))
                .append(InsightsView.weekly(lang, week)).append("</section>");
        Memory memory = Memory.of(data);
        String memoryLine = memory.averageMonths == 0 ? esc(t("Your records so far."))
                : t("Your usual month: {0}.", "<b>" + Money.format(memory.averageMonth) + "</b>");
        b.append("<section class=\"chap\" id=\"c-memory\">").append(Chapters.head(3, 7, memoryLine))
                .append(InsightsView.memory(lang, memory)).append("</section>");
        b.append(analytics(in, now, 4, 7));
        b.append("<div class=\"card\"><h2>").append(esc(t("More"))).append("</h2><div class=\"actions\">")
                .append("<a class=\"button secondary\" href=\"/report\">").append(esc(t("Monthly report"))).append("</a>")
                .append("<a class=\"button secondary\" href=\"/advice\">").append(esc(t("Advice"))).append("</a>")
                .append("<a class=\"button secondary\" href=\"/subscriptions\">").append(esc(t("Subscriptions"))).append("</a>")
                .append("</div></div>");
        b.append(Chapters.rail(lang, new String[][] {{"c-spots", t("Blind spots")}, {"c-week", t("Weekly review")},
            {"c-memory", t("Financial memory")}, {"c-days", t("Day by day")}, {"c-where", t("Where it went")},
            {"c-weeks", t("Week by week")}, {"c-subs", t("Subscriptions")}}));
        return page(t("Insights"), name, false, sessions.takeFlash(token), b.toString());
    }

    /** The spending analytics chapters (days, where, weeks, subscriptions), numbered from first of of. */
    private String analytics(Insights in, LocalDate now, int first, int of) {
        StringBuilder b = new StringBuilder();
        long mtd = in.monthToDate();
        long[] daily = in.dailyThisMonth();
        long[] categories = in.categoryMonthToDate();
        String topAmount = in.topAppByAmount();
        String topCount = in.topAppByCount();

        // 03 days: daily chart
        int biggest = -1;
        for (int i = 0; i < daily.length && i < now.getDayOfMonth(); i++) {
            if (daily[i] > 0 && (biggest < 0 || daily[i] > daily[biggest])) {
                biggest = i;
            }
        }
        b.append("<section class=\"chap\" id=\"c-days\">").append(Chapters.head(first, of, biggest < 0
                ? esc(t("No spending recorded yet this month."))
                : t("Your biggest day so far: {0}.", "<b>" + esc(I18n.dayMonth(lang, now.getMonthValue(), biggest + 1)) + ", "
                        + Money.format(daily[biggest]) + "</b>")));
        b.append("<div class=\"card section\"><h2>").append(esc(t("Spending per day"))).append(" <span class=\"muted\">- ")
                .append(esc(t("{0} a day on average", Money.format(in.averagePerDay())))).append("</span></h2>")
                .append("<div class=\"chart-scroll\">")
                .append(Charts.dailyBars(lang, daily, now.getDayOfMonth() - 1, in.averagePerDay(), now.getMonthValue()))
                .append("</div></div></section>");

        // 04 where: categories and apps
        int topCategory = -1;
        for (int i = 0; i < categories.length; i++) {
            if (categories[i] > 0 && (topCategory < 0 || categories[i] > categories[topCategory])) {
                topCategory = i;
            }
        }
        String whereLine = topCategory < 0 ? esc(t("Nothing to sort yet."))
                : topAmount == null ? t("{0} took {1}% of it.", "<b>" + esc(I18n.category(lang, Category.EXPENSE[topCategory])) + "</b>",
                        Charts.percent(categories[topCategory], mtd))
                : t("{0} took {1}% of it, and most of it went through {2}.",
                        "<b>" + esc(I18n.category(lang, Category.EXPENSE[topCategory])) + "</b>",
                        Charts.percent(categories[topCategory], mtd), "<b>" + esc(PaymentApp.label(topAmount)) + "</b>");
        b.append("<section class=\"chap\" id=\"c-where\">").append(Chapters.head(first + 1, of, whereLine));
        b.append("<div class=\"grid2 section\"><div class=\"card\"><h2>").append(esc(t("Where the money went"))).append("</h2>");
        if (mtd == 0) {
            b.append("<p class=\"muted\">").append(esc(t("No spending this month yet."))).append("</p>");
        } else {
            b.append(Charts.categoryDonut(lang, categories));
        }
        b.append("</div><div class=\"card\"><h2>").append(esc(t("Payment apps"))).append("</h2>");
        if (topAmount == null) {
            b.append("<p class=\"muted\">").append(esc(t("No payments this month yet."))).append("</p>");
        } else {
            b.append("<p>").append(esc(t("Most money goes through {0}.", PaymentApp.label(topAmount))));
            if (!topAmount.equals(topCount)) {
                b.append(' ').append(esc(t("You pay most often with {0}.", PaymentApp.label(topCount))));
            }
            b.append("</p>");
            long maxApp = in.appSpent(topAmount);
            for (int i = 0; i < PaymentApp.ALL.length; i++) {
                String app = PaymentApp.ALL[i];
                long spent = in.appSpent(app);
                if (spent > 0) {
                    int count = in.appCount(app);
                    b.append(Charts.barRow(PaymentApp.label(app), t("{0} payments - {1}% of spending", count,
                            Charts.percent(spent, mtd)), spent, maxApp));
                }
            }
        }
        if (in.internalMonthToDate() > 0) {
            b.append("<p class=\"muted small\">").append(esc(t("{0} moved between your own accounts (reloads, bank to "
                    + "e-wallet) is not counted as spending.", Money.format(in.internalMonthToDate())))).append("</p>");
        }
        b.append("</div></div></section>");

        // 05 weeks: weekly comparison
        int weeks = 8;
        long thisWeek = in.thisWeekToDate();
        long lastWeekSoFar = in.lastWeekSamePeriod();
        String weekLine;
        if (lastWeekSoFar > 0 && thisWeek != lastWeekSoFar) {
            long pct = Math.abs((thisWeek - lastWeekSoFar) * 100 / lastWeekSoFar);
            weekLine = t(thisWeek > lastWeekSoFar ? "This week so far: {0}, {1}% more than last week by this day."
                    : "This week so far: {0}, {1}% less than last week by this day.", "<b>" + Money.format(thisWeek) + "</b>", pct);
        } else {
            weekLine = t("This week so far: {0}.", "<b>" + Money.format(thisWeek) + "</b>");
        }
        b.append("<section class=\"chap\" id=\"c-weeks\">").append(Chapters.head(first + 2, of, weekLine));
        b.append("<div class=\"card section\"><h2>").append(esc(t("Week by week"))).append(" <span class=\"muted\">- ")
                .append(esc(t("last week {0}", Money.format(in.lastWeekTotal())))).append("</span></h2>")
                .append("<div class=\"chart-scroll\">").append(Charts.weeklyBars(lang, in.weeklyTotals(weeks),
                        weekLabels(now, weeks))).append("</div></div></section>");

        // subscriptions
        StringBuilder subsCard = new StringBuilder("<div class=\"card section\"><h2>").append(esc(t("Subscriptions")))
                .append(" <span class=\"muted\">- ").append(esc(t("{0} a month", Money.format(in.activeSubscriptionsMonthly()))))
                .append("</span></h2>");
        Insights.Subscription[] subs = in.subscriptions();
        int shown = 0;
        for (int i = 0; i < subs.length && shown < 5; i++) {
            if (subs[i].active) {
                subsCard.append(insight("ok", Money.format(subs[i].monthlyCost), t("{0} - next charge around {1}",
                        subs[i].displayName, subs[i].nextExpected)));
                shown++;
            }
        }
        if (shown == 0) {
            subsCard.append("<p class=\"muted\">").append(esc(t("No subscriptions found yet. Netflix, Spotify, iCloud and "
                    + "anything that charges the same amount every month will show up here."))).append("</p>");
        }
        subsCard.append("<a class=\"button secondary\" href=\"/subscriptions\">").append(esc(t("All subscriptions")))
                .append("</a></div>");
        b.append("<section class=\"chap\" id=\"c-subs\">").append(Chapters.head(first + 3, of,
                t("Subscriptions cost {0} a month.", "<b>" + Money.format(in.activeSubscriptionsMonthly()) + "</b>")))
                .append(subsCard).append("</section>");
        return b.toString();
    }

    // ----- planning -----

    /** Planning: smart budgets, savings goals and what-if. */
    private String planningPage(User user, String token, Form query) {
        String name = user.getUsername();
        String wi = query.get("wi");
        return page(t("Planning"), name, false, sessions.takeFlash(token), PlanningView.page(lang, ledger.userData(name),
                wi.isEmpty() ? null : wi, query.getInt("cut", 20)));
    }

    private void addGoal(HttpExchange ex, User user, String token, Form form) throws IOException {
        String name = form.get("name").trim();
        String problem = ledger.createGoal(user.getUsername(), name, form.get("target"), form.get("deadline"));
        sessions.flash(token, problem == null ? t("Goal added: {0}", name) : t(problem));
        redirect(ex, "/planning#goals");
    }

    private void saveToGoal(HttpExchange ex, User user, String token, Form form) throws IOException {
        boolean out = "out".equals(form.get("do"));
        String problem = ledger.addToGoal(user.getUsername(), form.getInt("id", -1), form.get("amount"), out);
        sessions.flash(token, problem != null ? t(problem) : out ? t("Taken out of the goal.") : t("Put aside for the goal."));
        redirect(ex, "/planning#goals");
    }

    private void deleteGoal(HttpExchange ex, User user, String token, Form form) throws IOException {
        if (ledger.deleteGoal(user.getUsername(), form.getInt("id", -1))) {
            sessions.flash(token, t("Goal deleted."));
        }
        redirect(ex, "/planning#goals");
    }

    // ----- unified money -----

    /** Unified Money: the total of every account, each balance, where it is, the trend and the history. */
    private String moneyPage(User user, String token) {
        String name = user.getUsername();
        UnifiedMoney m = ledger.money(name);
        return page(t("Money"), name, false, sessions.takeFlash(token), MoneyView.page(lang, m,
                ledger.balanceLog().forUser(name), MoneyView.suggestedApps(ledger.transactions().forUser(name),
                        ledger.accounts().forUser(name))));
    }

    private void addMoneyAccount(HttpExchange ex, User user, String token, Form form) throws IOException {
        String where = form.get("where");
        String kind = MoneyView.kindOf(where);
        if (kind == null) {
            sessions.flash(token, t("Please choose where the money is."));
        } else {
            String app = MoneyView.appOf(where);
            String name = form.get("name").trim();
            if (name.isEmpty()) {
                name = MoneyAccount.CASH.equals(kind) ? t("Cash") : !app.isEmpty() ? PaymentApp.label(app)
                        : MoneyView.kindLabel(lang, kind);
            }
            String problem = ledger.addAccount(user.getUsername(), kind, app, name, form.get("balance"));
            sessions.flash(token, problem == null ? t("Account added: {0}", name) : t(problem));
        }
        redirect(ex, "/money");
    }

    private void updateMoneyAccount(HttpExchange ex, User user, String token, Form form) throws IOException {
        String[] problem = new String[1];
        BalanceChange c = ledger.reconcile(user.getUsername(), form.getInt("id", -1), form.get("balance"), form.get("name"),
                problem);
        if (c == null) {
            sessions.flash(token, t(problem[0]));
        } else if (c.difference() == 0) {
            sessions.flash(token, t("Balance confirmed: {0}. The estimate was right.", MoneyView.signed(c.getActualSen())));
        } else {
            sessions.flash(token, t("Balance set to {0}. The estimate was {1} off; the difference is kept in the history.",
                    MoneyView.signed(c.getActualSen()), Money.format(Math.abs(c.difference()))));
        }
        redirect(ex, "/money");
    }

    private void deleteMoneyAccount(HttpExchange ex, User user, String token, Form form) throws IOException {
        if (ledger.deleteAccount(user.getUsername(), form.getInt("id", -1))) {
            sessions.flash(token, t("Account removed. Your transactions are unchanged."));
        }
        redirect(ex, "/money");
    }

    /**
     * The home page top inside the Android app (liquid glass): greeting, the month's total on a dark
     * glass card, quick actions, one suggestion from the user's own numbers, and the latest payments.
     */
    private String appHome(String name, Insights in, Transaction[] mine, LocalDate now, long income, long mtd, long forecast,
                           long[] daily, String month, SafeToSpend safe, Finding top) {
        int hour = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kuala_Lumpur")).getHour();
        String hello = hour < 12 ? "Good morning, {0}" : hour < 18 ? "Good afternoon, {0}" : "Good evening, {0}";
        StringBuilder b = new StringBuilder("<section class=\"g-home\" id=\"c-month\">");
        b.append("<div class=\"g-head\"><div><div class=\"g-brand\">BELANJAWISE<i></i><em>ledger</em></div><h1 class=\"g-hello\">")
                .append(esc(t(hello, name))).append("</h1><p class=\"muted small\" style=\"margin:0\">")
                .append(esc(t("Every payment app, one calm ledger."))).append("</p></div>")
                .append("<a class=\"g-round glass liquid\" href=\"/settings\" aria-label=\"").append(esc(t("Settings"))).append("\">")
                .append(Glass.icon("settings")).append("</a></div>");

        // the month on dark glass, with the running total as a small line
        String money = Money.format(mtd).replaceFirst("^RM", "");
        int dot = money.lastIndexOf('.');
        StringBuilder spark = new StringBuilder();
        int days = Math.min(now.getDayOfMonth(), daily.length);
        if (days >= 2 && mtd > 0) {
            long run = 0;
            spark.append("<svg width=\"60\" height=\"26\" viewBox=\"0 0 60 26\" aria-hidden=\"true\"><path d=\"");
            double x = 0;
            double y = 0;
            for (int d = 0; d < days; d++) {
                run += daily[d];
                x = 2 + 52.0 * d / (days - 1);
                y = 23 - 20.0 * run / mtd;
                spark.append(d == 0 ? "M" : " L").append(String.format(java.util.Locale.ROOT, "%.1f %.1f", x, y));
            }
            spark.append("\" fill=\"none\" stroke=\"#7cc3a3\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>")
                    .append(String.format(java.util.Locale.ROOT, "<circle cx=\"%.1f\" cy=\"%.1f\" r=\"3\" fill=\"#2fa77a\" stroke=\"#101917\" "
                            + "stroke-width=\"2\"/></svg>", x, y));
        }
        b.append("<div class=\"g-hero\">").append(Glass.OBJECTS).append("<div class=\"g-spend glass dark\"><div class=\"k\">")
                .append(esc(t("Spent in {0}", I18n.monthName(lang, month)))).append("</div><div class=\"rm\"><small>RM</small>")
                .append("<span data-count=\"").append(mtd).append("\">").append(money).append("</span></div>")
                .append("<div class=\"trend\">").append(delta(mtd, in.lastMonthSameDay(), "last month by this day")).append(spark)
                .append("</div></div>");
        b.append("<div class=\"g-fore\"><span>").append(esc(t("Month ends near"))).append("</span><b>")
                .append(Money.format(forecast)).append("</b></div></div>");

        b.append(HomeCards.safe(lang, safe, true));

        // quick actions
        String[][] quick = {{"/add", "Add", "plus"}, {"/money", "Money", "wallet"}, {"/planning#goals", "Goals", "gauge"},
            {"/subscriptions", "Subs", "repeat"}, {"/advice", "Advice", "sparkle"}};
        b.append("<nav class=\"g-qa glass\" aria-label=\"").append(esc(t("Quick actions"))).append("\">");
        for (int i = 0; i < quick.length; i++) {
            b.append("<a href=\"").append(quick[i][0]).append("\">").append(Glass.icon(quick[i][2])).append(esc(t(quick[i][1])))
                    .append("</a>");
        }
        b.append("</nav>");

        // one suggestion, always from the user's own numbers
        String title;
        String line;
        String figure;
        String href = "/advice";
        Insights.Habit[] habits = in.risingHabits();
        if (top != null) {
            title = top.title;
            line = top.action;
            figure = "";
            href = "#alerts";
        } else if (income > 0 && forecast > income) {
            title = t("Slow down to stay within your income");
            line = t("At this pace the month ends at");
            figure = Money.format(forecast);
        } else if (habits.length > 0) {
            title = t("{0} is above your usual", I18n.category(lang, habits[0].category));
            line = t("So far this month, usually {0} by now", Money.format(habits[0].usual));
            figure = Money.format(habits[0].thisMonth);
        } else if (income > 0 && mtd > 0) {
            title = t("You are on track this month");
            line = t("Expected savings by month end");
            figure = Money.format(Math.max(0, income - forecast));
        } else {
            title = t("Set your income to see what is safe to spend");
            line = t("Takes a few seconds in Settings");
            figure = "";
            href = "/settings";
        }
        b.append("<a class=\"g-ai glass\" href=\"").append(href).append("\"><span class=\"g-orb\" aria-hidden=\"true\"></span>")
                .append("<span class=\"txt\"><span class=\"lab\">").append(Glass.icon("sparkle")).append(esc(t("BelanjaWise suggests")))
                .append("</span><span class=\"ttl\">").append(esc(title)).append("</span><span class=\"ln\">").append(esc(line))
                .append("</span>").append(figure.isEmpty() ? "" : "<span class=\"fig\">" + figure + "</span>").append("</span></a>");

        // the latest payments, newest first
        b.append("<div class=\"g-sec\"><h2>").append(esc(t("Just captured"))).append("<span class=\"g-live\">")
                .append(esc(t("auto"))).append("</span></h2><a href=\"/transactions\">").append(esc(t("See all"))).append("</a></div>");
        StringBuilder cards = new StringBuilder();
        int shown = 0;
        for (int i = mine.length - 1; i >= 0 && shown < 8; i--) {
            Transaction tx = mine[i];
            if (!"EXPENSE".equals(tx.getType())) {
                continue;
            }
            shown++;
            String when;
            LocalDate d;
            try {
                d = LocalDate.parse(tx.getDate());
                when = d.equals(now) ? t("Today") : d.equals(now.minusDays(1)) ? t("Yesterday")
                        : I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
            } catch (DateTimeParseException e) {
                when = tx.getDate();
            }
            cards.append("<a class=\"g-cap glass\" href=\"/transactions\" style=\"--app:").append(Html.appInk(tx.getSource()))
                    .append("\"><span class=\"g-app\"><i></i>").append(esc(PaymentApp.label(tx.getSource()))).append("</span>")
                    .append("<span class=\"m\">").append(esc(tx.getDescription())).append("</span><span><span class=\"a\">")
                    .append(Money.format(tx.getAmountSen())).append("</span><br><span class=\"w\">").append(esc(when))
                    .append(" \u00b7 ").append(esc(I18n.category(lang, tx.getCategory()))).append("</span></span></a>");
        }
        if (shown == 0) {
            b.append("<p class=\"muted\">").append(esc(t("No payments captured yet. New payment notifications appear here.")))
                    .append("</p>");
        } else {
            b.append("<div class=\"g-cards\">").append(cards).append("</div>");
        }
        return b.append("</section>").toString();
    }

    /**
     * The login page inside the Android app: the same forms as the website's, on the app's glass
     * look, without the website's scroll story.
     */
    private String appLoginPage(String problem) {
        StringBuilder b = new StringBuilder("<section class=\"g-login\" aria-labelledby=\"hero-title\">");
        b.append("<div class=\"g-login-hero\">").append(Glass.OBJECTS)
                .append("<div class=\"g-brand\">BELANJAWISE<i></i><em>ledger</em></div>")
                .append("<h1 id=\"hero-title\" class=\"g-hello\">").append(esc(t("Every payment app in one ledger."))).append("</h1>")
                .append("<p class=\"muted\">").append(esc(t("Every payment app, one calm ledger."))).append("</p></div>");
        b.append("<div class=\"g-login-card glass\"><h2>").append(esc(t("Log in"))).append("</h2>")
                .append(problem == null ? "" : "<div class=\"warn\" role=\"alert\">" + esc(t(problem)) + "</div>")
                .append("<form method=\"post\" action=\"/login\">")
                .append("<label for=\"u\">").append(esc(t("Username"))).append("</label>")
                .append("<input id=\"u\" name=\"username\" autocomplete=\"username\" autocapitalize=\"none\" required>")
                .append("<label for=\"p\">").append(esc(t("Password"))).append("</label>")
                .append("<input id=\"p\" name=\"password\" type=\"password\" autocomplete=\"current-password\" required>")
                .append("<button>").append(esc(t("Log in"))).append("</button></form>")
                .append("<details id=\"join\"").append(problem != null && !"Wrong username or password.".equals(problem) ? " open" : "")
                .append("><summary>").append(esc(t("New here? Create an account"))).append("</summary>")
                .append("<form method=\"post\" action=\"/register\">")
                .append("<label for=\"ru\">").append(esc(t("Username (no spaces)"))).append("</label>")
                .append("<input id=\"ru\" name=\"username\" autocomplete=\"username\" autocapitalize=\"none\" required>")
                .append("<label for=\"rp\">").append(esc(t("Password"))).append("</label>")
                .append("<input id=\"rp\" name=\"password\" type=\"password\" autocomplete=\"new-password\" required>")
                .append("<label for=\"ri\">").append(esc(t("Monthly income in RM (optional)"))).append("</label>")
                .append("<input id=\"ri\" name=\"income\" inputmode=\"decimal\" placeholder=\"").append(esc(t("e.g. 3000")))
                .append("\"><p class=\"hint\">").append(esc(t("With your income you also get your savings rate and savings tips.")))
                .append("</p><button class=\"secondary\">").append(esc(t("Create account"))).append("</button></form></details></div>");
        b.append("<ul class=\"g-apps\">");
        for (int i = 0; i < NOTE_APPS.length; i++) {
            b.append("<li class=\"glass\"><i style=\"background:var(").append(NOTE_APPS[i][1]).append(")\"></i>")
                    .append(esc(NOTE_APPS[i][0])).append("</li>");
        }
        b.append("</ul><p class=\"muted small g-login-note\">")
                .append(esc(t("Reloads between your own accounts are not counted as spending"))).append("</p>");
        if (PUBLIC_DEMO) {
            b.append("<p class=\"notice\"><strong>").append(esc(t("Public demo."))).append("</strong> ")
                    .append(esc(t("Don't reuse a password from another site and don't enter bank card or account numbers.")))
                    .append(ledger.usesCloud() ? "" : " " + esc(t("Everything is deleted when the server restarts.")))
                    .append("</p>");
        }
        return Html.appLanding(lang, "/", t("Log in"), b.append("</section>").toString());
    }

    /** "7 Dec" style labels for the Mondays of the last n weeks, oldest first. */
    private String[] weekLabels(LocalDate today, int n) {
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1);
        String[] labels = new String[n];
        for (int w = 0; w < n; w++) {
            LocalDate d = monday.minusWeeks(n - 1 - w);
            labels[w] = I18n.dayMonth(lang, d.getMonthValue(), d.getDayOfMonth());
        }
        return labels;
    }

    /** A headline number tile. */
    private static String tile(String label, String value, String detail) {
        return "<div class=\"tile\"><div class=\"k\">" + esc(label) + "</div><div class=\"v\">" + value
                + "</div>" + detail + "</div>";
    }

    /** "▲ 23% more than yesterday" (spending up is shown as bad), or a neutral note when there is nothing to compare. */
    private String delta(long now, long before, String compared) {
        String with = t(compared);
        if (before <= 0) {
            return "<span class=\"d\">" + esc(now > 0 ? t("nothing to compare with {0}", with) : t("no spending yet"))
                    + "</span>";
        }
        long pct = (now - before) * 100 / before;
        if (pct == 0) {
            return "<span class=\"d\">" + esc(t("same as {0}", with)) + "</span>";
        }
        return pct > 0 ? "<span class=\"d up\">&#9650; " + esc(t("{0}% more than {1}", pct, with)) + "</span>"
                : "<span class=\"d down\">&#9660; " + esc(t("{0}% less than {1}", -pct, with)) + "</span>";
    }

    /** One line in the "worth a look" and subscription lists. */
    private static String insight(String kind, String tag, String text) {
        return "<div class=\"insight\"><span class=\"tag " + kind + "\">" + esc(tag) + "</span><span>"
                + esc(text) + "</span></div>";
    }

    // ----- budgets -----

    /** A budget as a labelled progress bar; near and over also say so in words, not only in color. */
    private String budgetBar(BudgetAlerts.Status s) {
        // same meter as the report: amber at 80%, red past the limit, and the words say so too
        return Viz.meter(lang, I18n.category(lang, s.category), s.used, s.limit, t("of the budget"), s.monthPercent,
                s.forecast, BudgetAlerts.PACE.equals(s.level));
    }

    /** The warning text for a category on pace to go over, at 80% or past its budget. */
    private String budgetAlertText(BudgetAlerts.Status s) {
        String category = I18n.category(lang, s.category);
        if (BudgetAlerts.OVER.equals(s.level)) {
            return t("Over budget: {0} is at {1} of {2} ({3}%) this month, {4} more than planned.", category,
                    Money.format(s.used), Money.format(s.limit), s.percent, Money.format(s.used - s.limit));
        }
        if (BudgetAlerts.PACE.equals(s.level)) {
            return t("Spending too fast: {0} has used {1}% of its {2} budget with {3}% of the month gone. "
                    + "At this pace it ends near {4}.", category, s.percent, Money.format(s.limit), s.monthPercent,
                    Money.format(s.forecast));
        }
        String near = t("Almost at your budget: {0} is at {1} of {2} ({3}%) this month, {4} left.", category,
                Money.format(s.used), Money.format(s.limit), s.percent, Money.format(s.limit - s.used));
        if (s.monthPercent > 0 && s.monthPercent < 100) {
            near += " " + (s.forecast > s.limit ? t("At this pace it ends near {0}.", Money.format(s.forecast))
                    : t("At this pace you stay within it."));
        }
        return near;
    }

    /** The budget alert after an expense in this category and month changed, or null. */
    private String budgetAlertAfter(String username, String category, String date) {
        BudgetAlerts.Status s = BudgetAlerts.check(ledger.budgets().forUser(username),
                ledger.transactions().forUser(username), category, date.substring(0, 7));
        return s == null ? null : budgetAlertText(s);
    }

    // ----- subscriptions -----

    private String subscriptionsPage(User user, String token) {
        Insights in = new Insights(ledger.transactions().forUser(user.getUsername()), LocalDate.now());
        Insights.Subscription[] subs = in.subscriptions();
        long monthly = in.activeSubscriptionsMonthly();
        StringBuilder b = new StringBuilder();
        b.append("<h1>").append(esc(t("Subscriptions"))).append("</h1><div class=\"tiles\">")
                .append(tile(t("Still charging, per month"), Money.format(monthly), ""))
                .append(tile(t("Per year"), Money.format(monthly * 12), "<span class=\"d\">" + esc(t("if nothing changes"))
                        + "</span>"))
                .append("</div>");
        UserData subData = ledger.userData(user.getUsername());
        Finding[] watch = Findings.run(new Detector[] {new SubscriptionWatch()}, subData, lang);
        if (watch.length > 0) {
            b.append("<section class=\"alerts\" aria-label=\"").append(esc(t("Subscription watch"))).append("\">")
                    .append(Cards.list(lang, watch, 0, watch.length, "/subscriptions")).append("</section>");
        }
        if (subs.length > 0) {
            int active = 0;
            for (int i = 0; i < subs.length; i++) {
                if (subs[i].active) {
                    active++;
                }
            }
            String[] names = new String[active];
            String[] dates = new String[active];
            long[] costs = new long[active];
            long[] yearly = new long[active];
            String[] inks = new String[active];
            String[] figs = new String[active];
            for (int i = 0, k = 0; i < subs.length; i++) {
                if (subs[i].active) {
                    names[k] = subs[i].displayName;
                    dates[k] = subs[i].nextExpected;
                    costs[k] = subs[i].monthlyCost;
                    yearly[k] = subs[i].monthlyCost * 12;
                    inks[k] = Html.appInk(subs[i].app);
                    figs[k] = t("{0} a year", Money.format(yearly[k]));
                    k++;
                }
            }
            b.append("<div class=\"grid2 section\"><div class=\"card\"><h2>").append(esc(t("Next 30 days"))).append("</h2>")
                    .append(Viz.timeline(lang, names, dates, costs, LocalDate.now())).append("</div><div class=\"card\"><h2>")
                    .append(esc(t("What each costs a year"))).append("</h2>")
                    .append(active == 0 ? "<p class=\"muted\">" + esc(t("Nothing is still charging.")) + "</p>"
                            : Viz.ranked(names, inks, yearly, figs)).append("</div></div>");
        }
        b.append("<div class=\"card scroll\">");
        if (subs.length == 0) {
            b.append("<p class=\"muted\">").append(esc(t("No subscriptions found yet. BelanjaWise lists well-known services "
                    + "(Netflix, Spotify, iCloud, ChatGPT, gyms...) and anything that charges about the same amount every month.")))
                    .append("</p>");
        } else {
            b.append("<table><thead><tr><th>").append(esc(t("Service"))).append("</th><th class=\"num\">")
                    .append(esc(t("Monthly"))).append("</th><th class=\"num\">").append(esc(t("Yearly"))).append("</th><th>")
                    .append(esc(t("Charged"))).append("</th><th>").append(esc(t("Last charge"))).append("</th><th>")
                    .append(esc(t("Next expected"))).append("</th><th>").append(esc(t("Paid with"))).append("</th><th>")
                    .append(esc(t("Status"))).append("</th></tr></thead><tbody>");
            for (int i = 0; i < subs.length; i++) {
                Insights.Subscription s = subs[i];
                b.append("<tr><td>").append(esc(s.displayName)).append("</td><td class=\"num\">")
                        .append(Money.format(s.monthlyCost)).append("</td><td class=\"num\">")
                        .append(Money.format(s.monthlyCost * 12)).append("</td><td>")
                        .append(esc(t("{0} months", s.months))).append("</td><td>").append(s.lastDate)
                        .append("</td><td>").append(s.active ? s.nextExpected : "-").append("</td><td>")
                        .append(esc(PaymentApp.label(s.app))).append("</td><td>")
                        .append(s.active ? "<span class=\"tag ok\">" + esc(t("Charging")) + "</span>"
                                : "<span class=\"tag off\">" + esc(t("Stopped")) + "</span>")
                        .append("</td></tr>");
            }
            b.append("</tbody></table>");
        }
        b.append("</div><p class=\"muted\">").append(esc(t("Tip: cancel what you no longer use. Every RM10 a month is RM120 a year.")))
                .append("</p>");
        return page(t("Subscriptions"), user.getUsername(), false, sessions.takeFlash(token), b.toString());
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
            sessions.flash(token, t(problem));
            redirect(ex, "/add");
            return;
        }

        String category = ledger.classify(user.getUsername(), description);
        if (category != null) {
            saveExpense(ex, user, token, description, amount, date, source, category);
            return;
        }
        // Nobody knows this shop yet: ask the AI, and let the user confirm or choose.
        String suggestion = null;
        String aiNote;
        try {
            suggestion = ledger.advisor().suggestCategory(user.getUsername(), description, amount);
            aiNote = suggestion == null ? t("The AI was not sure. Please choose a category.")
                    : t("AI suggests: {0}. Keep it or choose another.", I18n.category(lang, suggestion));
        } catch (AIServiceException e) {
            aiNote = t("AI is unavailable right now. Please choose a category yourself.");
        } catch (RuntimeException e) {
            aiNote = t("AI is unavailable right now. Please choose a category yourself.");
        }
        String body = "<div class=\"card\"><h1>" + esc(t("Which category?")) + "</h1><p><strong>" + esc(description)
                + "</strong> - " + Money.format(amount) + " - " + esc(date) + "</p><p class=\"muted\">" + esc(aiNote) + "</p>"
                + "<form method=\"post\" action=\"/expense/confirm\">" + Html.hidden("description", description)
                + Html.hidden("amount", Money.format(amount)) + Html.hidden("date", date) + Html.hidden("source", source)
                + "<label for=\"c\">" + esc(t("Category")) + "</label>"
                + Html.categorySelect(lang, "category", Category.EXPENSE, suggestion).replace("<select ", "<select id=\"c\" ")
                + "<p class=\"muted\">" + esc(t("BelanjaWise remembers your choice for this shop next time.")) + "</p>"
                + "<div class=\"actions\"><button>" + esc(t("Save expense")) + "</button>"
                + "<a class=\"button secondary\" style=\"margin-top:12px\" href=\"/add\">" + esc(t("Cancel"))
                + "</a></div></form></div>";
        send(ex, 200, page(t("Which category?"), user.getUsername(), false, null, body));
    }

    private void confirmExpense(HttpExchange ex, User user, String token, Form form) throws IOException {
        String category = form.get("category");
        String date = dateOrToday(form.get("date"));
        long amount;
        try {
            amount = Money.parseSen(form.get("amount"));
        } catch (InvalidInputException e) {
            sessions.flash(token, t(e.getMessage()));
            redirect(ex, "/add");
            return;
        }
        if (!Category.isExpenseCategory(category) || date == null || form.get("description").trim().isEmpty()) {
            sessions.flash(token, t("Please choose a category."));
            redirect(ex, "/add");
            return;
        }
        String source = PaymentApp.isKnown(form.get("source")) ? form.get("source") : PaymentApp.MANUAL;
        saveExpense(ex, user, token, form.get("description").trim(), amount, date, source, category);
    }

    private void saveExpense(HttpExchange ex, User user, String token, String description, long amount,
                             String date, String source, String category) throws IOException {
        Transaction t = ledger.addExpense(user.getUsername(), description, amount, date, source, category);
        String message = t("Expense saved: {0}", describe(t));
        String alert = budgetAlertAfter(user.getUsername(), category, date);
        if (alert != null) {
            message += "\n" + alert;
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
                sessions.flash(token, t("Please enter a description and choose a category."));
            } else {
                Transaction t = ledger.addIncome(user.getUsername(), description, amount,
                        dateOrTodaySafe(form.get("date")), PaymentApp.MANUAL, category);
                sessions.flash(token, t("Income saved: {0}", describe(t)));
            }
        } catch (InvalidInputException e) {
            sessions.flash(token, t(e.getMessage()));
        }
        redirect(ex, "/home");
    }

    private void paste(HttpExchange ex, User user, Form form) throws IOException {
        String name = user.getUsername();
        WebLedger.Imported[] results = ledger.importEach(name, form.get("text"), today());
        StringBuilder b = new StringBuilder("<h1>" + esc(t("Import result")) + "</h1><div class=\"card\">"
                + "<span class=\"stamp\">BELANJAWISE · IMPORTED</span>");
        int imported = 0;
        String[] categories = new String[results.length];
        int categoryCount = 0;
        for (int i = 0; i < results.length; i++) {
            WebLedger.Imported r = results[i];
            b.append("<div class=\"tx\">");
            if (r.transaction == null) {
                b.append("<div><span class=\"tag off\">").append(esc(t("Skipped"))).append("</span> ")
                        .append(esc(t(r.error))).append("</div>");
            } else {
                imported++;
                Transaction t = r.transaction;
                b.append("<div>").append(esc(describe(t))).append("</div><div class=\"muted\">")
                        .append(esc(PaymentApp.label(t.getSource())));
                if (r.checkCategory) {
                    b.append(" <span class=\"tag near\">").append(esc(t("check the category"))).append("</span>");
                } else if (r.categoryFromAi) {
                    b.append(" <span class=\"tag ok\">").append(esc(t("category from AI"))).append("</span>");
                }
                b.append("</div>");
                if ("EXPENSE".equals(t.getType()) && !contains(categories, categoryCount, t.getCategory())) {
                    categories[categoryCount++] = t.getCategory();
                }
            }
            b.append("</div>");
        }
        b.append("<p><strong>").append(esc(t("Imported {0}, skipped {1}", imported, results.length - imported)))
                .append("</strong></p>");
        for (int i = 0; i < categoryCount; i++) {
            String alert = budgetAlertAfter(name, categories[i], today());
            if (alert != null) {
                b.append("<div class=\"warn\">").append(esc(alert)).append("</div>");
            }
        }
        b.append("<div class=\"actions\" style=\"margin-top:12px\"><a class=\"button\" href=\"/home\">")
                .append(esc(t("Dashboard"))).append("</a><a class=\"button secondary\" href=\"/transactions\">")
                .append(esc(t("See transactions"))).append("</a></div></div>");
        send(ex, 200, page(t("Import result"), name, false, null, b.toString()));
    }

    // ----- the Android app -----

    /**
     * POST /api/notifications: the Android app sends each payment notification it reads, with the
     * login cookie of its built-in browser. Form fields: text (the notification's title and text),
     * date (yyyy-MM-dd, the day it was shown; default today) and app (a PaymentApp code, optional).
     * Answers JSON: {"imported":1,"skipped":0,"title":"...","message":"..."}; the app shows title and
     * message as a phone notification when something was saved. 401 when not logged in.
     */
    private void apiNotifications(HttpExchange ex, User user, boolean post, Form form) throws IOException {
        if (!post) {
            sendJson(ex, 405, "{\"error\":\"POST only\"}");
            return;
        }
        if (user == null || user instanceof AdminUser) {
            sendJson(ex, 401, "{\"error\":\"login\"}");
            return;
        }
        String text = form.get("text").trim();
        if (text.isEmpty()) {
            sendJson(ex, 400, "{\"error\":\"text\"}");
            return;
        }
        String date = dateOrToday(form.get("date"));
        if (date == null || date.compareTo(LocalDate.now().plusDays(1).toString()) > 0) {
            date = today();
        }
        String name = user.getUsername();
        String key = form.get("key");
        if (uploadGuard.seen(name, key)) {
            // the phone sent this notification again (it stopped waiting before our answer came): saved already
            sendJson(ex, 200, "{\"imported\":0,\"skipped\":0,\"duplicate\":true,\"title\":\"\",\"message\":\"\"}");
            return;
        }
        WebLedger.Imported[] results = ledger.importEach(name, text, date, form.get("app"));
        uploadGuard.remember(name, key);
        int imported = 0;
        StringBuilder title = new StringBuilder();
        StringBuilder message = new StringBuilder();
        for (int i = 0; i < results.length; i++) {
            Transaction t = results[i].transaction;
            if (t == null) {
                continue;
            }
            imported++;
            String sign = "EXPENSE".equals(t.getType()) ? "-" : "INCOME".equals(t.getType()) ? "+" : "~";
            if (title.length() > 0) {
                title.append(", ");
            }
            title.append(sign).append(Money.format(t.getAmountSen())).append(' ').append(I18n.category(lang, t.getCategory()));
            if (message.length() > 0) {
                message.append('\n');
            }
            message.append(t.getDescription()).append(" · ").append(PaymentApp.label(t.getSource()));
            if (results[i].checkCategory) {
                message.append(" (").append(t("check the category")).append(')');
            }
            if ("EXPENSE".equals(t.getType())) {
                String alert = budgetAlertAfter(name, t.getCategory(), t.getDate());
                if (alert != null) {
                    message.append('\n').append(alert);
                }
            }
        }
        sendJson(ex, 200, "{\"imported\":" + imported + ",\"skipped\":" + (results.length - imported)
                + ",\"title\":\"" + belanjawise.AIHelper.escapeJson(title.toString()) + "\",\"message\":\""
                + belanjawise.AIHelper.escapeJson(message.toString()) + "\"}");
    }

    // ----- transactions -----

    private String transactionsPage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        YearMonth ym = YearMonth.parse(month);
        Transaction[] rows = newestFirst(ledger.transactions().forUserInMonth(user.getUsername(), month));
        StringBuilder b = new StringBuilder();
        b.append("<h1>").append(esc(t("Transactions"))).append("</h1><div class=\"actions\" style=\"margin-bottom:16px\">")
                .append("<a class=\"button secondary\" href=\"/transactions?month=").append(ym.minusMonths(1))
                .append("\">&lt; ").append(esc(I18n.monthName(lang, ym.minusMonths(1).toString())))
                .append("</a><span class=\"big\" style=\"font-size:20px;padding:6px\">")
                .append(esc(I18n.monthName(lang, month))).append("</span><a class=\"button secondary\" href=\"/transactions?month=")
                .append(ym.plusMonths(1)).append("\">").append(esc(I18n.monthName(lang, ym.plusMonths(1).toString())))
                .append(" &gt;</a></div>");
        if (inApp) {
            b.append("<div class=\"actions\"><a class=\"button secondary\" href=\"/add\">")
                    .append(esc(t("Add manually"))).append("</a></div>");
        }
        b.append(Cards.review(lang, Findings.review(ledger.userData(user.getUsername()), lang), month, ""));
        if (rows.length == 0) {
            b.append("<div class=\"card\"><p class=\"muted\">").append(esc(t("No transactions in this month.")));
            if (!inApp) {
                b.append(" <a href=\"/add#paste\">").append(esc(t("Paste notifications"))).append("</a>");
            }
            b.append("</p></div>");
            return page(t("Transactions"), user.getUsername(), false, sessions.takeFlash(token), b.toString());
        }

        // the month at a glance: one bar split by category
        LocalDate today = LocalDate.now();
        LocalDate asOf = ym.equals(YearMonth.from(today)) ? today : ym.atEndOfMonth();
        long[] cats = new Insights(ledger.transactions().forUser(user.getUsername()), asOf).categoryMonthToDate();
        long spent = 0;
        for (int i = 0; i < cats.length; i++) {
            spent += cats[i];
        }
        if (spent > 0 && !ym.isAfter(YearMonth.from(today))) {
            b.append("<div class=\"card tx-glance\"><h2>").append(esc(t("Where the money went"))).append(" <span class=\"muted\">")
                    .append(Money.format(spent)).append("</span></h2>").append(Viz.split(lang, cats)).append("</div>");
        }

        // filters: search, category and one chip per app used this month (work in the browser, no reload)
        b.append("<div class=\"filters\"><input id=\"tx-q\" type=\"search\" placeholder=\"")
                .append(esc(t("Search shop or description"))).append("\" aria-label=\"").append(esc(t("Search transactions")))
                .append("\"><select id=\"tx-cat\" aria-label=\"").append(esc(t("Category"))).append("\">")
                .append("<option value=\"\">").append(esc(t("All categories"))).append("</option>");
        String[][] groups = {Category.EXPENSE, Category.INCOME};
        for (int g = 0; g < groups.length; g++) {
            for (int c = 0; c < groups[g].length; c++) {
                b.append("<option value=\"").append(groups[g][c]).append("\">").append(esc(I18n.category(lang, groups[g][c])))
                        .append("</option>");
            }
        }
        b.append("</select></div><div class=\"chips\" role=\"group\" aria-label=\"").append(esc(t("Paid with"))).append("\">")
                .append("<button type=\"button\" data-app-chip=\"\" aria-pressed=\"true\">").append(esc(t("All apps")))
                .append("</button>");
        for (int a = 0; a < PaymentApp.ALL.length; a++) {
            boolean used = false;
            for (int i = 0; i < rows.length && !used; i++) {
                used = PaymentApp.ALL[a].equals(rows[i].getSource());
            }
            if (used) {
                b.append("<button type=\"button\" data-app-chip=\"").append(PaymentApp.ALL[a]).append("\" aria-pressed=\"false\">")
                        .append("<i style=\"background:").append(Html.appInk(PaymentApp.ALL[a])).append("\"></i>")
                        .append(esc(PaymentApp.label(PaymentApp.ALL[a]))).append("</button>");
            }
        }
        b.append("</div><p class=\"tx-count\" id=\"tx-count\" aria-live=\"polite\" data-all=\"")
                .append(esc(t("{0} transactions").replace("{0}", "{1}"))).append("\" data-some=\"")
                .append(esc(t("{0} of {1} shown"))).append("\">").append(esc(t("{0} transactions", rows.length)))
                .append("</p><div class=\"card\" data-filter-list>");
        for (int i = 0; i < rows.length; i++) {
            Transaction t = rows[i];
            String type = t.getType();
            String categoryLabel = t.getCategory() == null ? "" : I18n.category(lang, t.getCategory());
            String sign = "EXPENSE".equals(type) ? "-" : "INCOME".equals(type) ? "+" : "";
            String amountClass = "EXPENSE".equals(type) ? "tx-amt" : "INCOME".equals(type) ? "tx-amt in" : "tx-amt own";
            String search = (t.getDescription() + " " + PaymentApp.label(t.getSource()) + " " + categoryLabel).toLowerCase();
            b.append("<div class=\"tx tx-row\" data-app=\"").append(esc(t.getSource())).append("\" data-cat=\"")
                    .append(esc(t.getCategory() == null ? "" : t.getCategory())).append("\" data-text=\"").append(esc(search)).append("\">")
                    .append("<i style=\"background:").append(Html.appInk(t.getSource())).append("\"></i>")
                    .append("<div class=\"tx-info\"><div>").append(esc(t.getDescription())).append("</div><div class=\"muted small\">")
                    .append(esc(t.getDate())).append(" \u00b7 ").append(esc(PaymentApp.label(t.getSource())))
                    .append(categoryLabel.isEmpty() ? "" : " \u00b7 " + esc(categoryLabel))
                    .append("</div></div><div class=\"").append(amountClass).append("\">")
                    .append(sign).append(Money.format(t.getAmountSen())).append("</div><div class=\"tx-actions\">")
                    .append("<a class=\"button secondary\" href=\"/transactions/edit?id=").append(t.getId()).append("\">")
                    .append(esc(t("Edit"))).append("</a>");
            String[] codes = "EXPENSE".equals(type) ? Category.EXPENSE : "INCOME".equals(type) ? Category.INCOME : null;
            if (codes != null) {
                b.append("<form method=\"post\" action=\"/transactions/category\">").append(Html.hidden("id", "" + t.getId()))
                        .append(Html.hidden("month", month))
                        .append(Html.categorySelect(lang, "category", codes, t.getCategory()).replace("<select ",
                                "<select aria-label=\"" + esc(t("Category for {0}", t.getDescription())) + "\" "))
                        .append("<button class=\"secondary\">").append(esc(t("Change"))).append("</button></form>")
                        .append("<form method=\"post\" action=\"/transactions/transfer\">").append(Html.hidden("id", "" + t.getId()))
                        .append(Html.hidden("month", month)).append("<button class=\"secondary\" title=\"")
                        .append(esc(t("For money moved between your own bank and e-wallet accounts: it then counts as "
                                + "neither spending nor income"))).append("\">").append(esc(t("Own transfer")))
                        .append("</button></form>");
            }
            b.append("<form method=\"post\" action=\"/transactions/delete\" onsubmit=\"return confirm(this.dataset.q)\" ")
                    .append("data-q=\"").append(esc(t("Delete this transaction? This cannot be undone."))).append("\">")
                    .append(Html.hidden("id", "" + t.getId())).append(Html.hidden("month", month))
                    .append("<button class=\"linkish\">").append(esc(t("Delete"))).append("</button></form></div></div>");
        }
        b.append("<p class=\"empty-filter\">").append(esc(t("No transactions match. Clear the search or choose All apps.")))
                .append("</p></div>");
        return page(t("Transactions"), user.getUsername(), false, sessions.takeFlash(token), b.toString());
    }

    /** A copy sorted by date, newest first (and the most recently added first on the same day). */
    static Transaction[] newestFirst(Transaction[] rows) {
        Transaction[] sorted = new Transaction[rows.length];
        for (int i = 0; i < rows.length; i++) {
            sorted[i] = rows[i];
        }
        for (int i = 1; i < sorted.length; i++) {
            Transaction key = sorted[i];
            int j = i - 1;
            while (j >= 0 && comesBefore(key, sorted[j])) {
                sorted[j + 1] = sorted[j];
                j--;
            }
            sorted[j + 1] = key;
        }
        return sorted;
    }

    private static boolean comesBefore(Transaction a, Transaction b) {
        int byDate = a.getDate().compareTo(b.getDate());
        return byDate > 0 || (byDate == 0 && a.getId() > b.getId());
    }

    private void editPage(HttpExchange ex, User user, Form query) throws IOException {
        Transaction t = ledger.findOwn(user.getUsername(), query.getInt("id", -1));
        if (t == null) {
            redirect(ex, "/transactions");
            return;
        }
        send(ex, 200, page(t("Edit transaction"), user.getUsername(), false, null, editForm(t, null,
                t.getDate(), Money.format(t.getAmountSen()).substring(2).replace(",", ""), t.getDescription(),
                t.getCategory(), t.getSource())));
    }

    private String editForm(Transaction t, String problem, String date, String amount, String description,
                            String category, String source) {
        String[] codes = "EXPENSE".equals(t.getType()) ? Category.EXPENSE
                : "INCOME".equals(t.getType()) ? Category.INCOME : null;
        String kind = "EXPENSE".equals(t.getType()) ? t("Expense") : "INCOME".equals(t.getType()) ? t("Income")
                : t("Transfer between my own accounts");
        return "<div class=\"card\"><h1>" + esc(t("Edit transaction")) + "</h1><p class=\"muted\">" + esc(kind) + "</p>"
                + (problem == null ? "" : "<div class=\"warn\">" + esc(t(problem)) + "</div>")
                + "<form method=\"post\" action=\"/transactions/edit\">" + Html.hidden("id", "" + t.getId())
                + "<label for=\"ed\">" + esc(t("Description")) + "</label>"
                + "<input id=\"ed\" name=\"description\" required value=\"" + esc(description) + "\">"
                + "<div class=\"row\"><div><label for=\"ea\">" + esc(t("Amount (RM)")) + "</label>"
                + "<input id=\"ea\" name=\"amount\" inputmode=\"decimal\" required value=\"" + esc(amount) + "\"></div>"
                + "<div><label for=\"edt\">" + esc(t("Date")) + "</label>"
                + "<input id=\"edt\" name=\"date\" type=\"date\" required value=\"" + esc(date) + "\"></div></div>"
                + (codes == null ? "" : "<label for=\"ec\">" + esc(t("Category")) + "</label>"
                + Html.categorySelect(lang, "category", codes, category).replace("<select ", "<select id=\"ec\" "))
                + "<label for=\"es\">" + esc(t("Paid with")) + "</label>"
                + Html.appSelect("source", source).replace("<select ", "<select id=\"es\" ")
                + "<div class=\"actions\"><button>" + esc(t("Save changes")) + "</button>"
                + "<a class=\"button secondary\" style=\"margin-top:12px\" href=\"/transactions?month="
                + esc(t.getDate().substring(0, 7)) + "\">" + esc(t("Cancel")) + "</a></div></form></div>";
    }

    private void saveEdit(HttpExchange ex, User user, String token, Form form) throws IOException {
        String name = user.getUsername();
        Transaction old = ledger.findOwn(name, form.getInt("id", -1));
        if (old == null) {
            redirect(ex, "/transactions");
            return;
        }
        String description = form.get("description").trim();
        String date = dateOrToday(form.get("date"));
        String category = form.get("category");
        String source = PaymentApp.isKnown(form.get("source")) ? form.get("source") : old.getSource();
        String problem = null;
        long amount = 0;
        try {
            amount = Money.parseSen(form.get("amount"));
        } catch (InvalidInputException e) {
            problem = e.getMessage();
        }
        if (problem == null && description.isEmpty()) {
            problem = "Please enter a description.";
        } else if (problem == null && (date == null || form.get("date").trim().isEmpty())) {
            problem = "That is not a valid date.";
        } else if (problem == null && "EXPENSE".equals(old.getType()) && !Category.isExpenseCategory(category)) {
            problem = "Please choose a category.";
        } else if (problem == null && "INCOME".equals(old.getType()) && !Category.isIncomeCategory(category)) {
            problem = "Please choose a category.";
        }
        if (problem != null) {
            send(ex, 200, page(t("Edit transaction"), name, false, null, editForm(old, problem, form.get("date"),
                    form.get("amount"), description, category, source)));
            return;
        }
        Transaction t = ledger.edit(name, old.getId(), date, amount, description, category, source);
        String message = t("Transaction updated: {0}", describe(t));
        if ("EXPENSE".equals(t.getType())) {
            String alert = budgetAlertAfter(name, t.getCategory(), t.getDate());
            if (alert != null) {
                message += "\n" + alert;
            }
        }
        sessions.flash(token, message);
        redirect(ex, "/transactions?month=" + t.getDate().substring(0, 7));
    }

    private void changeCategory(HttpExchange ex, User user, String token, Form form) throws IOException {
        Transaction t = ledger.findOwn(user.getUsername(), form.getInt("id", -1));
        String category = form.get("category");
        if (t != null && (("EXPENSE".equals(t.getType()) && Category.isExpenseCategory(category))
                || ("INCOME".equals(t.getType()) && Category.isIncomeCategory(category)))) {
            ledger.changeCategory(t, category);
            String message = t("Category changed: {0}", describe(t));
            if ("EXPENSE".equals(t.getType())) {
                String alert = budgetAlertAfter(user.getUsername(), category, t.getDate());
                if (alert != null) {
                    message += "\n" + alert;
                }
            }
            sessions.flash(token, message);
        }
        redirect(ex, "/transactions?month=" + validMonth(form.get("month")));
    }

    private void markAsTransfer(HttpExchange ex, User user, String token, Form form) throws IOException {
        Transaction t = ledger.convertToTransfer(user.getUsername(), form.getInt("id", -1));
        if (t != null) {
            sessions.flash(token, t("Now counted as a transfer between your own accounts (not spending or income): {0}",
                    describe(t)));
        }
        redirect(ex, backTo(form));
    }

    private void markAsExpense(HttpExchange ex, User user, String token, Form form) throws IOException {
        Transaction t = ledger.convertToExpense(user.getUsername(), form.getInt("id", -1));
        if (t != null) {
            String message = t("Now counted as spending: {0}", describe(t));
            String alert = budgetAlertAfter(user.getUsername(), t.getCategory(), t.getDate());
            if (alert != null) {
                message += "\n" + alert;
            }
            sessions.flash(token, message);
        }
        redirect(ex, backTo(form));
    }

    /** "Keep both" / "Keep as transfer": remembers the answer so the finding is not shown again. */
    private void keepAsItIs(HttpExchange ex, User user, String token, Form form) throws IOException {
        String key = form.get("key").trim();
        if (isFindingKey(key)) {
            ledger.reviews().dismiss(user.getUsername(), key);
            boolean record = key.startsWith("dup:") || key.startsWith("transfer:") || key.startsWith("income:");
            sessions.flash(token, t(record ? "Kept as it is. BelanjaWise will not ask about it again." : "Got it. This alert is hidden."));
        }
        redirect(ex, backTo(form));
    }

    /** True for a finding key like "dup:12-15" or "transfer:40": letters, then ':', then digits and '-'. */
    static boolean isFindingKey(String key) {
        int colon = key.indexOf(':');
        if (colon <= 0 || colon == key.length() - 1 || key.length() > 60) {
            return false;
        }
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            boolean ok = i < colon ? (c >= 'a' && c <= 'z') || c == '-' : i == colon || (c >= '0' && c <= '9') || c == '-'
                    || (c >= 'a' && c <= 'z');
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /** Where a button on a list sends the user back to: the home page, or the Transactions page's month. */
    private static String backTo(Form form) {
        String back = form.get("back");
        if ("/home".equals(back) || "/insights".equals(back) || "/planning".equals(back) || "/subscriptions".equals(back)) {
            return back;
        }
        return "/transactions?month=" + validMonth(form.get("month"));
    }

    private void deleteTransaction(HttpExchange ex, User user, String token, Form form) throws IOException {
        if (ledger.delete(user.getUsername(), form.getInt("id", -1))) {
            sessions.flash(token, t("Transaction deleted."));
        }
        redirect(ex, backTo(form));
    }

    /** "2026-12-09  -RM12.50  Food  Tealive" in the user's language. */
    private String describe(Transaction t) {
        String sign = "EXPENSE".equals(t.getType()) ? "-" : "INCOME".equals(t.getType()) ? "+" : "~";
        return t.getDate() + "  " + sign + Money.format(t.getAmountSen()) + "  " + I18n.category(lang, t.getCategory())
                + "  " + t.getDescription();
    }

    // ----- report and advice -----

    private String reportPage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        String name = user.getUsername();
        String report = ledger.reports().monthlyReport(name, month);
        String file = ledger.files().saveReport(name + "_" + month + ".txt", report);
        YearMonth ym = YearMonth.parse(month);
        LocalDate now = LocalDate.now();
        boolean current = ym.equals(YearMonth.from(now));
        LocalDate asOf = current ? now : ym.atEndOfMonth();
        int lastDay = ym.isAfter(YearMonth.from(now)) ? 0 : asOf.getDayOfMonth();
        Transaction[] mine = ledger.transactions().forUser(name);
        Insights in = new Insights(mine, asOf);
        Insights prev = new Insights(mine, ym.minusMonths(1).atEndOfMonth());
        long total = lastDay == 0 ? 0 : in.monthToDate();
        long[] cats = in.categoryMonthToDate();
        long[] catsBefore = prev.categoryMonthToDate();
        long before = current ? in.lastMonthSameDay() : in.lastMonthTotal();
        String mon = I18n.monthName(lang, month);

        StringBuilder b = new StringBuilder(monthPicker("/report", month));
        // the month as one number
        b.append("<section class=\"dash-note rep-hero\" id=\"r-total\"><div><span class=\"k\">")
                .append(esc(current ? t("Spent in {0} so far", mon) : t("Spent in {0}", mon)))
                .append("</span><div class=\"big\" data-count=\"").append(total).append("\" data-dec=\"2\"><small>RM</small>")
                .append(esc(Money.format(total).substring(2))).append("</div><span class=\"cap\">")
                .append(before > 0 ? delta(total, before, current ? "last month by this day" : "last month")
                        : esc(t("Nothing to compare with last month.")))
                .append("</span></div><div class=\"tiles\">")
                .append(tile(t("Per day"), Money.format(lastDay == 0 ? 0 : total / lastDay), "<span class=\"d\">"
                        + esc(t("over {0} days", lastDay)) + "</span>"))
                .append(tile(t("Money in"), Money.format(in.receivedMonthToDate()), "<span class=\"d\">"
                        + esc(t("income received")) + "</span>"))
                .append(tile(t("Between my accounts"), Money.format(in.internalMonthToDate()), "<span class=\"d\">"
                        + esc(t("not counted as spending")) + "</span>"))
                .append("</div></section>");

        // where it went
        int top = -1;
        for (int i = 0; i < cats.length; i++) {
            if (cats[i] > 0 && (top < 0 || cats[i] > cats[top])) {
                top = i;
            }
        }
        b.append("<section class=\"chap\" id=\"r-where\">").append(Chapters.head(1, 5, top < 0 ? esc(t("Nothing spent yet."))
                : t("{0} took the most: {1}% of the month.", "<b>" + esc(I18n.category(lang, Category.EXPENSE[top])) + "</b>",
                Charts.percent(cats[top], total))))
                .append("<div class=\"card\"><h2>").append(esc(t("Where the money went"))).append("</h2>")
                .append(Viz.split(lang, cats)).append("</div></section>");

        // against last month
        long change = total - before;
        b.append("<section class=\"chap\" id=\"r-compare\">").append(Chapters.head(2, 5, before <= 0
                ? esc(t("No spending last month to compare with."))
                : change > 0 ? t("Up {0} on last month.", "<b>" + esc(Money.format(change)) + "</b>")
                : t("Down {0} on last month.", "<b>" + esc(Money.format(-change)) + "</b>")))
                .append("<div class=\"card\"><h2>").append(esc(t("{0} against {1}", mon,
                        I18n.monthName(lang, ym.minusMonths(1).toString())))).append("</h2>")
                .append(Viz.dumbbell(lang, cats, catsBefore)).append("</div></section>");

        // day by day
        long[] daily = in.dailyThisMonth();
        int spentDays = 0;
        for (int i = 0; i < daily.length && i < lastDay; i++) {
            if (daily[i] > 0) {
                spentDays++;
            }
        }
        b.append("<section class=\"chap\" id=\"r-days\">").append(Chapters.head(3, 5, lastDay == 0
                ? esc(t("This month has not started."))
                : t("Money went out on {0} days.", "<b>" + t("{0} of {1}", spentDays, lastDay) + "</b>")))
                .append("<div class=\"card\"><h2>").append(esc(t("Day by day"))).append("</h2>")
                .append(Viz.calendar(lang, daily, ym, lastDay)).append("</div></section>");

        // which app paid
        String[] apps = PaymentApp.ALL;
        String[] appNames = new String[apps.length];
        String[] inks = new String[apps.length];
        long[] appSpent = new long[apps.length];
        String[] appFig = new String[apps.length];
        int used = 0;
        for (int i = 0; i < apps.length; i++) {
            appNames[i] = t(PaymentApp.label(apps[i]));
            inks[i] = Html.appInk(apps[i]);
            appSpent[i] = in.appSpent(apps[i]);
            appFig[i] = Money.format(appSpent[i]) + " · " + t("{0} payments", in.appCount(apps[i]));
            if (appSpent[i] > 0) {
                used++;
            }
        }
        b.append("<section class=\"chap\" id=\"r-apps\">").append(Chapters.head(4, 5, used == 0 ? esc(t("No payments yet."))
                : t("Paid through {0} apps.", "<b>" + used + "</b>")))
                .append("<div class=\"card\"><h2>").append(esc(t("Which app paid"))).append("</h2>")
                .append(used == 0 ? "<p class=\"muted\">" + esc(t("No payments in this month.")) + "</p>"
                        : Viz.ranked(appNames, inks, appSpent, appFig))
                .append("</div></section>");

        // budgets
        Budget[] budgets = ledger.budgets().forUser(name);
        String[] bc = new String[budgets.length];
        long[] bs = new long[budgets.length];
        long[] bl = new long[budgets.length];
        int over = 0;
        for (int i = 0; i < budgets.length; i++) {
            bc[i] = budgets[i].getCategory();
            bl[i] = budgets[i].getLimitSen();
            for (int c = 0; c < Category.EXPENSE.length; c++) {
                if (Category.EXPENSE[c].equals(bc[i])) {
                    bs[i] = cats[c];
                }
            }
            if (bs[i] > bl[i]) {
                over++;
            }
        }
        b.append("<section class=\"chap\" id=\"r-budgets\"").append(over > 0 ? " data-tone=\"warn\"" : "").append(">")
                .append(Chapters.head(5, 5, budgets.length == 0 ? esc(t("No budgets set."))
                        : over == 0 ? esc(t("Every budget held.")) : t("{0} budgets went over.", "<b>" + over + "</b>")))
                .append("<div class=\"card\"><h2>").append(esc(t("Budgets"))).append("</h2>")
                .append(budgets.length == 0 ? "<p class=\"muted\">" + esc(t("No budgets yet.")) + " <a href=\"/add#budgets\">"
                        + esc(t("Set one and it shows here as a meter.")) + "</a></p>" : Viz.meters(lang, bc, bs, bl))
                .append("</div></section>");

        b.append("<details class=\"plain\"><summary>").append(esc(t("Read it as text"))).append("</summary>")
                .append(englishNote()).append("<div class=\"card\"><pre>").append(esc(report))
                .append("</pre></div><p class=\"muted\">").append(esc(t("Also saved to {0}.", file))).append("</p></details>");
        b.append(Chapters.rail(lang, new String[][] {{"r-total", t("The month")}, {"r-where", t("Where it went")},
            {"r-compare", t("Against last month")}, {"r-days", t("Day by day")}, {"r-apps", t("Which app")},
            {"r-budgets", t("Budgets")}}));
        return page(t("Report"), name, false, sessions.takeFlash(token), b.toString());
    }

    private String advicePage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        String name = user.getUsername();
        long income = ledger.profiles().getIncome(name);
        String advice;
        String source;
        String facts = ledger.reports().monthSummaryForAi(name, month);
        try {
            advice = ledger.advisor().monthlyAdvice(name, facts, income);
            source = t("Advice from AI, based on your spending in {0}.", I18n.monthName(lang, month));
            int[] dropped = new int[1];
            advice = Grounding.keepGrounded(advice, facts + (income > 0 ? " RM" + Money.format(income).substring(2) : ""),
                    dropped);
            if (advice.trim().isEmpty()) {
                advice = AdviceRules.basicAdvice(ledger.transactions().forUserInMonth(name, month), income);
                source = t("The AI's tips used amounts that are not in your records, so here are basic tips instead.");
            } else if (dropped[0] > 0) {
                source += " " + (dropped[0] == 1 ? t("1 line was left out because it used an amount that is not in your records.")
                        : t("{0} lines were left out because they used amounts that are not in your records.", dropped[0]));
            }
        } catch (AIServiceException e) {
            advice = AdviceRules.basicAdvice(ledger.transactions().forUserInMonth(name, month), income);
            source = t("AI advice is unavailable right now. Here are basic tips instead.");
        } catch (RuntimeException e) {
            advice = AdviceRules.basicAdvice(ledger.transactions().forUserInMonth(name, month), income);
            source = t("AI advice is unavailable right now. Here are basic tips instead.");
        }
        YearMonth ym = YearMonth.parse(month);
        LocalDate now = LocalDate.now();
        LocalDate asOf = ym.equals(YearMonth.from(now)) ? now : ym.atEndOfMonth();
        Insights in = new Insights(ledger.transactions().forUser(name), asOf);
        long spent = ym.isAfter(YearMonth.from(now)) ? 0 : in.monthToDate();

        StringBuilder b = new StringBuilder(monthPicker("/advice", month));
        b.append("<div class=\"grid2 section\"><div class=\"card\"><h2>").append(esc(t("Income against spending"))).append("</h2>");
        if (income > 0) {
            long kept = income - spent;
            b.append("<div class=\"rep-hero one\"><div><span class=\"k\">")
                    .append(esc(kept >= 0 ? t("Left of your income") : t("Spent beyond your income")))
                    .append("</span><div class=\"big\"><small>RM</small>").append(esc(Money.format(Math.abs(kept)).substring(2)))
                    .append("</div><span class=\"cap\">").append(esc(t("Savings rate {0}%", kept <= 0 ? 0 : kept * 100 / income)))
                    .append("</span></div></div><div class=\"meters\">")
                    .append(Viz.meter(lang, t("Spent"), spent, income, t("of your income"))).append("</div>");
        } else {
            b.append("<p class=\"muted\"><a href=\"/settings\">").append(esc(t("Tip: set your monthly income in "
                    + "Settings to see your savings rate and savings tips."))).append("</a></p>");
        }
        b.append("</div><div class=\"card\"><h2>").append(esc(t("Where it went"))).append("</h2>")
                .append(Viz.split(lang, in.categoryMonthToDate())).append("</div></div>");

        b.append("<div class=\"card\"><h2>").append(esc(t("What to try"))).append("</h2><p class=\"muted\">").append(esc(source))
                .append("</p>").append(englishNote()).append("<ol class=\"tips\">");
        String[] lines = advice.split("\r?\n");
        int shown = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim().replace("**", "").replaceFirst("^([-*\u2022]|[0-9]+[.)])[ \t]*", "");
            if (!line.isEmpty()) {
                b.append("<li><span>").append(esc(line)).append("</span></li>");
                shown++;
            }
        }
        if (shown == 0) {
            b.append("<li><span>").append(esc(t("No tips for this month yet."))).append("</span></li>");
        }
        b.append("</ol></div>");
        return page(t("Advice"), name, false, sessions.takeFlash(token), b.toString());
    }

    /** Says that the report and advice text is still in English (when the page is in another language). */
    private String englishNote() {
        return I18n.EN.equals(lang) ? "" : "<p class=\"muted small\">" + esc(t("This text is only available in English for now."))
                + "</p>";
    }

    /** "Previous / Next month" links for a page that takes ?month=. */
    private String monthPicker(String path, String month) {
        YearMonth ym = YearMonth.parse(month);
        return "<h1>" + esc(I18n.monthName(lang, month)) + "</h1><div class=\"actions\" style=\"margin-bottom:16px\">"
                + "<a class=\"button secondary\" href=\"" + path + "?month=" + ym.minusMonths(1) + "\">&lt; "
                + esc(I18n.monthName(lang, ym.minusMonths(1).toString())) + "</a><a class=\"button secondary\" href=\""
                + path + "?month=" + ym.plusMonths(1) + "\">" + esc(I18n.monthName(lang, ym.plusMonths(1).toString()))
                + " &gt;</a></div>";
    }

    // ----- budgets and settings -----

    private void setBudget(HttpExchange ex, User user, String token, Form form) throws IOException {
        String category = form.get("category");
        String text = form.get("limit").trim();
        try {
            long limit = "0".equals(text) || "0.00".equals(text) ? 0 : Money.parseSen(text);
            if (!Category.isExpenseCategory(category)) {
                sessions.flash(token, t("Please choose a category for the budget."));
            } else {
                ledger.setBudget(user.getUsername(), category, limit);
                sessions.flash(token, limit == 0 ? t("Budget removed: {0}", I18n.category(lang, category))
                        : t("Budget saved: {0} {1} a month.", I18n.category(lang, category), Money.format(limit)));
            }
        } catch (InvalidInputException e) {
            sessions.flash(token, t(e.getMessage()));
        }
        redirect(ex, "/planning".equals(form.get("back")) ? "/planning#budgets" : "/add#budgets");
    }

    private String settingsPage(User user, String token) {
        long income = ledger.profiles().getIncome(user.getUsername());
        String current = income > 0 ? Money.format(income).substring(2).replace(",", "") : "";
        StringBuilder languages = new StringBuilder();
        for (int i = 0; i < I18n.LANGS.length; i++) {
            String code = I18n.LANGS[i];
            languages.append("<a class=\"button").append(code.equals(lang) ? "" : " secondary")
                    .append("\" href=\"/lang?to=").append(code).append("&amp;back=/settings\" lang=\"")
                    .append(I18n.htmlLang(code)).append("\">").append(esc(I18n.NAMES[i])).append("</a>");
        }
        String body = "<h1>" + esc(t("Settings")) + "</h1>"
                + "<div class=\"card\"><h2>" + esc(t("Language")) + "</h2><div class=\"actions\">" + languages + "</div></div>"
                + (inApp ? phoneAppCard() : "<div class=\"card\"><h2>" + esc(t("Install on your phone")) + "</h2>"
                + "<p>" + esc(t("BelanjaWise can be added to your home screen and opens like an app.")) + "</p>"
                + "<button id=\"install\" class=\"secondary\" hidden>" + esc(t("Install BelanjaWise")) + "</button>"
                + "<ul class=\"steps\"><li>" + esc(t("Android (Chrome): menu (three dots) > Install app or Add to Home screen."))
                + "</li><li>" + esc(t("iPhone (Safari): Share button > Add to Home Screen.")) + "</li><li>"
                + esc(t("On Android you can then share a payment receipt or copied notification to BelanjaWise "
                + "and it opens the import form.")) + "</li></ul>"
                + "<script>let installPrompt;addEventListener('beforeinstallprompt',e=>{e.preventDefault();installPrompt=e;"
                + "document.getElementById('install').hidden=false;});document.getElementById('install').onclick=()=>{"
                + "if(installPrompt){installPrompt.prompt();installPrompt=null;}};</script></div>")
                + "<div class=\"card\"><h2>" + esc(t("Monthly income")) + "</h2>"
                + "<form method=\"post\" action=\"/settings/income\"><label for=\"inc\">"
                + esc(t("Monthly income in RM (blank = not set)")) + "</label><input id=\"inc\" name=\"income\" "
                + "inputmode=\"decimal\" value=\"" + esc(current) + "\"><button>" + esc(t("Save income")) + "</button></form>"
                + "<p class=\"muted\">" + esc(t("Used only for your savings rate and savings tips.")) + "</p></div>"
                + "<div class=\"card\"><h2>" + esc(t("AI")) + "</h2><p>" + esc(ledger.aiConfigured()
                ? t("AI is set up.")
                : t("AI is not set up. BelanjaWise still works: you choose categories yourself and advice uses built-in rules."))
                + "</p>" + (ledger.aiConfigured() ? PrivacyView.aiNote(lang) : "") + "</div>"
                + PrivacyView.card(lang, ledger.usesCloud(), user instanceof AdminUser);
        if (inApp) {
            // the app hides the top bar, so logging out lives here
            body += "<form method=\"post\" action=\"/logout\"><button class=\"secondary\">" + esc(t("Log out")) + " · "
                    + esc(user.getUsername()) + "</button></form>";
        }
        return page(t("Settings"), user.getUsername(), false, sessions.takeFlash(token), body);
    }

    /**
     * Shows whether the Android app may read payment notifications, with a
     * button to the phone's setting. The app gives the page window.BelanjaWise with
     * hasNotificationAccess() and openNotificationAccess().
     */
    private String phoneAppCard() {
        return "<div class=\"card\"><h2>" + esc(t("Automatic import")) + "</h2>"
                + "<p>" + esc(t("The app reads the payment notifications of Touch 'n Go, ShopeePay, GrabPay, Boost, MAE, "
                + "CIMB and other banks, and saves each payment for you. Other notifications are ignored.")) + "</p>"
                + "<p>" + esc(t("Allow notification access once. New supported payment notifications are imported after that.")) + "</p>"
                + "<p><strong id=\"access-on\" hidden>" + esc(t("On: new payments are saved automatically.")) + "</strong>"
                + "<strong id=\"access-off\" class=\"warn\" hidden>" + esc(t("Off: allow BelanjaWise to read notifications."))
                + "</strong></p><button type=\"button\" id=\"access\" class=\"secondary\" hidden>" + esc(t("Notification access settings"))
                + "</button><script>(function(){const a=window.BelanjaWise;if(!a){return;}"
                + "const refresh=()=>{const on=a.hasNotificationAccess();"
                + "document.getElementById('access-on').hidden=!on;"
                + "document.getElementById('access-off').hidden=on;};"
                + "const button=document.getElementById('access');button.hidden=false;"
                + "button.onclick=()=>a.openNotificationAccess();"
                + "window.addEventListener('focus',refresh);document.addEventListener('visibilitychange',refresh);"
                + "refresh();})();</script></div>";
    }

    private void setIncome(HttpExchange ex, User user, String token, Form form) throws IOException {
        String text = form.get("income").trim();
        try {
            long sen = text.isEmpty() ? 0 : Money.parseSen(text);
            ledger.setIncome(user.getUsername(), sen);
            sessions.flash(token, sen == 0 ? t("Monthly income cleared.") : t("Monthly income saved: {0}", Money.format(sen)));
        } catch (InvalidInputException e) {
            sessions.flash(token, t(e.getMessage()));
        }
        redirect(ex, "/settings");
    }

    /**
     * Deletes the user's records, or their account too, once they typed their password. Wrong
     * passwords count towards the same lock as the login page. An admin's login is never deleted.
     */
    private void deleteMyData(HttpExchange ex, User user, String token, Form form) throws IOException {
        String name = user.getUsername();
        if (loginGuard.isLocked(name)) {
            sessions.flash(token, t("Too many wrong passwords. Please wait 5 minutes and try again."));
            redirect(ex, "/settings#privacy");
            return;
        }
        if (!user.checkPassword(form.get("password"))) {
            loginGuard.failed(name);
            sessions.flash(token, t("That password is not right, so nothing was deleted."));
            redirect(ex, "/settings#privacy");
            return;
        }
        loginGuard.succeeded(name);
        boolean account = "account".equals(form.get("what")) && !(user instanceof AdminUser);
        int deleted = ledger.deleteAllData(name, account);
        uploadGuard.forget(name);
        if (account) {
            sessions.endAllFor(name);
            ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax" + secure(ex));
            redirect(ex, "/");
            return;
        }
        sessions.flash(token, deleted == 1 ? t("Deleted 1 record. Your login is kept, so you can start again.")
                : t("Deleted {0} records. Your login is kept, so you can start again.", deleted));
        redirect(ex, "/home");
    }

    // ----- admin -----

    private String adminPage(User admin, String token, Form query) {
        String month = validMonth(query.get("month"));
        StringBuilder b = new StringBuilder();
        b.append(monthPicker("/admin", month).replace("<h1>", "<h1>" + esc(t("Admin")) + " - "));
        String report = ledger.reports().systemReport(month);
        ledger.files().saveReport("system_" + month + ".txt", report);
        b.append("<div class=\"card\"><h2>").append(esc(t("System report"))).append("</h2><pre>").append(esc(report))
                .append("</pre></div>");
        User[] users = ledger.allUsers();
        b.append("<div class=\"card\"><h2>").append(esc(t("Users"))).append(" (").append(users.length).append(")</h2>");
        for (int i = 0; i < users.length; i++) {
            b.append("<div>").append(esc(users[i].getUsername())).append(" <span class=\"muted\">")
                    .append(users[i].getRole()).append("</span></div>");
        }
        b.append("<p class=\"muted\">").append(esc(t("Deleting users and editing keywords: use the console version.")))
                .append("</p></div>");
        b.append("<div class=\"card\"><h2>").append(esc(t("AI log"))).append("</h2><pre>")
                .append(esc(ledger.files().readAiLog())).append("</pre></div>");
        return page(t("Admin"), admin.getUsername(), true, sessions.takeFlash(token), b.toString());
    }

    // ----- helpers -----

    /** Translates English text into the request's language, filling in {0}, {1}... */
    private String t(String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    private String page(String title, String username, boolean isAdmin, String flash, String body) {
        return Html.page(lang, here, title, username, isAdmin, inApp, flash, body);
    }

    private static boolean contains(String[] items, int count, String value) {
        for (int i = 0; i < count; i++) {
            if (items[i].equals(value)) {
                return true;
            }
        }
        return false;
    }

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

    /** A cookie's value from the request, or null. */
    private static String cookie(HttpExchange ex, String name) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) {
            return null;
        }
        String[] parts = header.split(";");
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i].trim();
            if (p.startsWith(name + "=")) {
                return p.substring(name.length() + 1);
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
        ex.getResponseHeaders().set("Referrer-Policy", "same-origin");
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }

    /** Sends a JSON answer (for the Android app). */
    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendBytesWithStatus(ex, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8), "no-store");
    }

    /** Sends a file (manifest, script, icon). */
    private static void sendBytes(HttpExchange ex, String type, byte[] body, String cache) throws IOException {
        sendBytesWithStatus(ex, 200, type, body, cache);
    }

    private static void sendBytesWithStatus(HttpExchange ex, int status, String type, byte[] body, String cache)
            throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", cache);
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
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
