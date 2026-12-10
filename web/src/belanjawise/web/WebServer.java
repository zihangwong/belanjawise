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
            send(ex, 500, page(t("Something went wrong"), null, false, null, problemPage("alert", t("Something went wrong"),
                    String.valueOf(e.getMessage()), "/", t("Back"))));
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
        } else if (path.startsWith("/logos/")) {
            String file = path.substring("/logos/".length());
            byte[] logo = Logos.bytes(file);
            if (logo == null) {
                send(ex, 404, "Not found");
            } else {
                sendBytes(ex, Logos.type(file), logo, "public, max-age=604800");
            }
            return;
        } else if (path.equals("/offline")) {
            send(ex, 200, page(t("Offline"), null, false, null, problemPage("globe", t("You are offline"),
                    t("BelanjaWise needs the internet to load your data. Try again when you are connected."), "/home", t("Try again"))));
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
        } else if (path.equals("/advice/card")) {
            send(ex, 200, adviceCard(user));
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
        } else if (path.equals("/planning") && "1".equals(query.get("part"))) {
            // the what-if answer alone, for the live calculator
            String wi = query.get("wi");
            int cut = query.getInt("cut", 20);
            send(ex, 200, Category.isExpenseCategory(wi) && PlanningView.isCut(cut)
                    ? PlanningView.whatIfResult(lang, ledger.userData(user.getUsername()), wi, cut) : "");
        } else if (path.equals("/planning")) {
            send(ex, 200, planningPage(user, token, query));
        } else if (path.equals("/spending/limit") && post) {
            setSpendingLimit(ex, token, user, form);
        } else if (path.equals("/savings/target") && post) {
            setSavingsTarget(ex, user, token, form);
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
            send(ex, 404, page(t("Page not found"), user.getUsername(), false, null, problemPage("search", t("Page not found"),
                    t("The page you asked for is not here."), "/home", t("Home"))));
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

    /** A sample month for the login page, per app in NOTE_APPS order (sen): shown as a sample, never as the user's data. */
    private static final long[] SAMPLE_MONTH = {41200, 31800, 23600, 14200, 10400, 7200};

    private String loginPage(String problem) {
        StringBuilder b = new StringBuilder("<div class=\"auth-wrap\">");
        // what BelanjaWise does, on the inverse panel
        b.append("<section class=\"auth-hero\" aria-labelledby=\"hero-title\"><div><p class=\"k\">")
                .append(esc(t("Personal finance for Malaysian e-wallets"))).append("</p><h1 id=\"hero-title\">")
                .append(esc(t("Every payment app in one ledger."))).append("</h1><p class=\"lead\">")
                .append(esc(t("Paste the payment notifications from Touch 'n Go, ShopeePay, GrabPay, Boost and "
                        + "your bank. BelanjaWise sorts every payment into a category and shows where the month went.")))
                .append("</p></div>");
        long sample = 0;
        for (int i = 0; i < SAMPLE_MONTH.length; i++) {
            sample += SAMPLE_MONTH[i];
        }
        b.append("<div class=\"auth-sample\"><p class=\"k\">").append(esc(t("A sample month: six apps, one total")))
                .append("</p><p class=\"big\" aria-label=\"").append(esc(t("RM1,284, a sample month"))).append("\"><small>RM</small>")
                .append("<span data-count=\"").append(sample).append("\" data-prefix=\"\">")
                .append(Money.format(sample).substring(2)).append("</span></p><div class=\"auth-bar\" aria-hidden=\"true\">");
        for (int i = 0; i < NOTE_APPS.length; i++) {
            b.append("<i style=\"flex-grow:").append(SAMPLE_MONTH[i]).append(";background:var(").append(NOTE_APPS[i][1])
                    .append(")\"></i>");
        }
        b.append("</div><ul class=\"auth-apps\">");
        for (int i = 0; i < NOTE_APPS.length; i++) {
            b.append("<li><i style=\"background:var(").append(NOTE_APPS[i][1]).append(")\"></i>").append(esc(NOTE_APPS[i][0]))
                    .append("</li>");
        }
        b.append("</ul></div><ul class=\"auth-points\"><li>").append(Ui.icon("gauge"))
                .append(esc(t("Safe to Spend: what is left for the month, day by day."))).append("</li><li>").append(Ui.icon("swap"))
                .append(esc(t("Reloads between your own accounts are not counted as spending"))).append("</li><li>")
                .append(Ui.icon("shield")).append(esc(t("Your data stays yours: download or delete it any time.")))
                .append("</li></ul></section>");

        // log in, or create an account
        b.append("<section class=\"auth-card\" aria-labelledby=\"login-h\"><h2 id=\"login-h\">").append(esc(t("Log in")))
                .append("</h2><p class=\"muted\">").append(esc(t("Welcome back."))).append("</p>")
                .append(problem == null ? "" : "<div class=\"warn\" role=\"alert\">" + esc(t(problem)) + "</div>")
                .append("<form method=\"post\" action=\"/login\">")
                .append("<label for=\"u\">").append(esc(t("Email"))).append("</label>")
                .append("<input id=\"u\" name=\"username\" inputmode=\"email\" autocomplete=\"username\" ")
                .append("autocapitalize=\"none\" spellcheck=\"false\" placeholder=\"you@example.com\" required>")
                .append("<p class=\"hint\">").append(esc(t("Older accounts can still log in with their username.")))
                .append("</p>")
                .append("<label for=\"p\">").append(esc(t("Password"))).append("</label>")
                .append("<input id=\"p\" name=\"password\" type=\"password\" autocomplete=\"current-password\" required>")
                .append("<button>").append(esc(t("Log in"))).append("</button></form>")
                .append("<details class=\"disclose\" id=\"join\"")
                .append(problem != null && !"Wrong email or password.".equals(problem) ? " open" : "")
                .append("><summary>").append(esc(t("New here? Create an account"))).append("</summary>")
                .append("<form method=\"post\" action=\"/register\">")
                .append("<label for=\"ru\">").append(esc(t("Email"))).append("</label>")
                .append("<input id=\"ru\" name=\"username\" type=\"email\" autocomplete=\"email\" autocapitalize=\"none\" ")
                .append("spellcheck=\"false\" placeholder=\"you@example.com\" required>")
                .append("<label for=\"rp\">").append(esc(t("Password"))).append("</label>")
                .append("<input id=\"rp\" name=\"password\" type=\"password\" autocomplete=\"new-password\" required>")
                .append("<label for=\"ri\">").append(esc(t("Monthly income in RM (optional)"))).append("</label>")
                .append("<input id=\"ri\" name=\"income\" inputmode=\"decimal\" placeholder=\"").append(esc(t("e.g. 3000")))
                .append("\"><p class=\"hint\">").append(esc(t("With your income you also get your savings rate and savings tips.")))
                .append("</p><button class=\"secondary\">").append(esc(t("Create account"))).append("</button></form></details>");
        if (PUBLIC_DEMO) {
            b.append("<p class=\"notice\"><strong>").append(esc(t("Public demo."))).append("</strong> ")
                    .append(esc(t("Don't reuse a password from another site and don't enter bank card or account numbers.")))
                    .append(ledger.usesCloud() ? "" : " " + esc(t("Everything is deleted when the server restarts.")))
                    .append("</p>");
        }
        b.append("</section></div>");
        return Html.landing(lang, here, t("Log in"), b.toString(), inApp);
    }

    private void login(HttpExchange ex, Form form) throws IOException {
        String username = loginName(form.get("username"));
        if (loginGuard.isLocked(username)) {
            send(ex, 200, loginPage("Too many wrong passwords. Please wait 5 minutes and try again."));
            return;
        }
        User user = ledger.login(username, form.get("password"));
        if (user == null) {
            loginGuard.failed(username);
            send(ex, 200, loginPage("Wrong email or password."));
            return;
        }
        loginGuard.succeeded(username);
        String token = sessions.start(user.getUsername());
        ex.getResponseHeaders().add("Set-Cookie", COOKIE + "=" + token + "; Path=/; Max-Age=" + Sessions.LIFETIME_SECONDS
                + "; HttpOnly; SameSite=Lax" + secure(ex));
        redirect(ex, user instanceof AdminUser ? "/admin" : "/home");
    }

    private void register(HttpExchange ex, Form form) throws IOException {
        String email = loginName(form.get("username"));
        if (!isEmail(email)) {
            send(ex, 200, loginPage("Please enter a valid email address."));
            return;
        }
        String problem = ledger.register(email, form.get("password"), form.get("income"));
        if (problem != null) {
            send(ex, 200, loginPage("That username is already taken.".equals(problem)
                    ? "An account with this email already exists." : problem));
            return;
        }
        loginGuard.succeeded(email); // a new account starts with no failed logins
        login(ex, form);
    }

    /** The login name as typed: trimmed, and an email address in lower case (older usernames are kept as they are). */
    static String loginName(String typed) {
        String name = typed == null ? "" : typed.trim();
        return name.indexOf('@') >= 0 ? name.toLowerCase(java.util.Locale.ROOT) : name;
    }

    /** True for a plain email address: one '@', text before it, a dot inside the part after it, no spaces or '|'. */
    static boolean isEmail(String s) {
        if (s == null || s.length() > 100) {
            return false;
        }
        int at = s.indexOf('@');
        if (at <= 0 || at != s.lastIndexOf('@')) {
            return false;
        }
        String domain = s.substring(at + 1);
        int dot = domain.lastIndexOf('.');
        if (dot <= 0 || dot == domain.length() - 1 || domain.contains("..")) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (Character.isWhitespace(s.charAt(i)) || s.charAt(i) == '|') {
                return false;
            }
        }
        return true;
    }

    /** The name to greet: the part before '@' of an email login, or the username itself. */
    static String displayName(String username) {
        int at = username.indexOf('@');
        return at > 0 ? username.substring(0, at) : username;
    }

    // ----- add -----

    /**
     * The Add page: paste notifications (with a live preview), and a folded form for a payment typed
     * by hand.
     *
     * @param shared text shared from another app (opens the import form with it), or null
     */
    private String addPage(User user, String token, String shared) {
        String name = user.getUsername();
        StringBuilder b = new StringBuilder(Ui.pageHead(esc(t("Activity")), esc(t("Add payments")), ""));
        b.append("<div class=\"bento\">").append(pasteCard(shared)).append("<div class=\"s5 stack-col\">");

        // by hand: only for cash, or a payment whose notification never came
        b.append("<details class=\"card manual\" id=\"manual\"><summary>").append(Ui.icon("pencil"))
                .append(esc(t("Add a cash or missed payment"))).append("</summary><p class=\"muted small\">")
                .append(esc(t("Payments from your apps are saved from their notifications. Use this only for cash, or a "
                        + "payment whose notification never came."))).append("</p>").append(Ui.manualForms(lang, "", today()))
                .append("</details>");
        if (inApp && shared == null) {
            b.append(ActivityView.importCard(lang, true));
        } else {
            b.append("<section class=\"card\"><div class=\"card-h\"><h2>").append(esc(t("Supported apps")))
                    .append("</h2></div><ul class=\"app-list\">");
            for (int i = 0; i < NOTE_APPS.length; i++) {
                b.append("<li><i style=\"background:var(").append(NOTE_APPS[i][1]).append(")\"></i>").append(esc(NOTE_APPS[i][0]))
                        .append("</li>");
            }
            b.append("<li><i></i>").append(esc(t("and other banks"))).append("</li></ul><p class=\"hint\">")
                    .append(esc(t("Reloads between your own accounts are not counted as spending"))).append("</p></section>");
        }
        b.append("</div></div><script>if(location.hash==='#manual'){document.getElementById('manual').open=true;}</script>");
        return page(t("Add payments"), name, false, sessions.takeFlash(token), b.toString());
    }

    private String pasteCard(String shared) {
        return "<section class=\"card s7\" id=\"paste\" aria-labelledby=\"paste-h\"><div class=\"card-h\"><h2 id=\"paste-h\">"
                + esc(t("Paste payment notifications")) + "</h2>" + Ui.icon("import") + "</div>"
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
                + "<div class=\"preview\" id=\"paste-preview\" aria-live=\"polite\"></div></section>";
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

    /** The weekday names, Monday first, as the calendar heads say them. */
    private static final String[] WEEKDAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    /**
     * Home: Safe to Spend as the one big number, today's allowance and the total in every account
     * beside it, then the smart alerts, the latest activity and the month-end forecast.
     */
    private String dashboardPage(User user, String token) {
        String name = user.getUsername();
        LocalDate now = LocalDate.now();
        Transaction[] mine = ledger.transactions().forUser(name);
        Insights in = new Insights(mine, now);
        UserData data = ledger.userData(name);
        Forecast fc = data.forecast();
        SafeToSpend safe = data.safeToSpend();
        Finding[] alerts = Findings.alerts(data, lang);
        int hour = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kuala_Lumpur")).getHour();
        String hello = hour < 12 ? "Good morning, {0}" : hour < 18 ? "Good afternoon, {0}" : "Good evening, {0}";
        String eyebrow = esc(t(WEEKDAYS[now.getDayOfWeek().getValue() - 1])) + " · "
                + esc(I18n.dayMonth(lang, now.getMonthValue(), now.getDayOfMonth()));
        StringBuilder b = new StringBuilder(Ui.pageHead(eyebrow, esc(t(hello, displayName(name))), Ui.addButton(lang)));
        b.append("<div class=\"bento\">");
        if (mine.length == 0) {
            b.append(HomeCards.start(lang, "s12"));
        }
        b.append(HomeCards.safe(lang, safe, in.spentToday(), "s7 r2"))
                .append(HomeCards.total(lang, ledger.money(name), "s5"))
                .append(HomeCards.spent(lang, safe, in, now, "s5"))
                .append(HomeCards.alerts(lang, alerts, 3, "s5"))
                .append(HomeCards.recent(lang, newestFirst(mine), now, 6, "s7 r2"))
                .append(HomeCards.forecast(lang, fc, safe.known() && !SafeToSpend.FROM_LIMIT.equals(safe.incomeBasis)
                        ? safe.income : 0, "s5"))
                .append("</div>").append(Ui.addSheet(lang, today()));
        return page(t("Home"), name, false, sessions.takeFlash(token), b.toString());
    }

    // ----- insights -----

    /**
     * Insights: how this month is going against the last (an interactive trend), blind spots, where
     * the money went, the weekly review, advice (loaded after the page), financial memory, the apps
     * and the monthly report.
     */
    private String insightsPage(User user, String token) {
        String name = user.getUsername();
        LocalDate now = LocalDate.now();
        Transaction[] mine = ledger.transactions().forUser(name);
        Insights in = new Insights(mine, now);
        UserData data = ledger.userData(name);
        Finding[] spots = Findings.blindSpots(data, lang);
        String month = thisMonth();
        StringBuilder b = new StringBuilder(Ui.pageHead(esc(I18n.monthName(lang, month)), esc(t("Insights")),
                "<a class=\"button secondary\" href=\"/report\">" + Ui.icon("file") + "<span>" + esc(t("Monthly report"))
                        + "</span></a>"));
        b.append("<div class=\"bento\">").append(trendCard(in, mine, now, "s8"));

        // blind spots
        b.append("<section class=\"card s4\" id=\"c-spots\" aria-labelledby=\"bs-h\"><div class=\"card-h\"><h2 id=\"bs-h\">")
                .append(esc(t("Blind spots")));
        if (spots.length > 0) {
            b.append(" <span class=\"count hot\">").append(spots.length).append("</span>");
        }
        b.append("</h2></div>");
        if (spots.length == 0) {
            b.append(Ui.empty("search", t("No blind spots found in your recent spending."), t("BelanjaWise looks for small "
                    + "payments that add up, payments far above your usual, and categories that keep growing. Nothing stands out "
                    + "right now."), ""));
        } else {
            b.append("<p class=\"lead-line\">").append(spots.length == 1 ? t("{0} you may not have noticed.", esc(t("1 thing")))
                    : t("{0} you may not have noticed.", esc(t("{0} things", spots.length)))).append("</p>")
                    .append(HomeCards.rows(lang, spots, 4, "/insights"));
        }
        b.append("</section>");

        // where it went
        long mtd = in.monthToDate();
        long[] categories = in.categoryMonthToDate();
        int top = -1;
        for (int i = 0; i < categories.length; i++) {
            if (categories[i] > 0 && (top < 0 || categories[i] > categories[top])) {
                top = i;
            }
        }
        b.append("<section class=\"card s7\" id=\"c-where\" aria-labelledby=\"wh-h\"><div class=\"card-h\"><h2 id=\"wh-h\">")
                .append(esc(t("Where the money went"))).append("</h2></div>");
        if (mtd == 0) {
            b.append(Ui.empty("chart", t("No spending this month yet."), "", ""));
        } else {
            b.append("<p class=\"lead-line\">").append(t("{0} took {1}% of it.", "<b>"
                    + esc(I18n.category(lang, Category.EXPENSE[top])) + "</b>", Charts.percent(categories[top], mtd))).append("</p>")
                    .append(Charts.categoryDonut(lang, categories));
        }
        b.append("</section>");

        b.append(InsightsView.weekly(lang, WeeklyReview.of(data), "s5"));

        // advice: loaded after the page, so a slow AI never holds it up
        b.append("<section class=\"card ai-card s7\" id=\"c-advice\" aria-labelledby=\"ai-h\"><div class=\"card-h\"><h2 id=\"ai-h\">")
                .append(Ui.icon("sparkle")).append(esc(t("What to try"))).append("</h2><a href=\"/advice\">").append(esc(t("Advice")))
                .append(Ui.icon("right")).append("</a></div><div class=\"lazy\" data-lazy=\"/advice/card\" aria-busy=\"true\">")
                .append("<span class=\"skel tall\"></span><span class=\"skel tall\"></span><span class=\"skel tall w80\"></span>")
                .append("<p class=\"muted\" data-fail hidden>").append(esc(t("Advice could not load right now.")))
                .append(" <a href=\"/advice\">").append(esc(t("Open Advice"))).append("</a></p><noscript><a href=\"/advice\">")
                .append(esc(t("Open Advice"))).append("</a></noscript></div></section>");

        b.append(InsightsView.memory(lang, Memory.of(data), "s5"));

        // payment apps
        String topAmount = in.topAppByAmount();
        b.append("<section class=\"card s6\" id=\"c-apps\" aria-labelledby=\"ap-h\"><div class=\"card-h\"><h2 id=\"ap-h\">")
                .append(esc(t("Payment apps"))).append("</h2></div>");
        if (topAmount == null) {
            b.append(Ui.empty("phone", t("No payments this month yet."), "", ""));
        } else {
            String topCount = in.topAppByCount();
            b.append("<p class=\"lead-line\">").append(esc(t("Most money goes through {0}.", PaymentApp.label(topAmount))));
            if (!topAmount.equals(topCount)) {
                b.append(' ').append(esc(t("You pay most often with {0}.", PaymentApp.label(topCount))));
            }
            b.append("</p>");
            String[] apps = PaymentApp.ALL;
            String[] names = new String[apps.length];
            String[] inks = new String[apps.length];
            long[] spent = new long[apps.length];
            String[] figures = new String[apps.length];
            for (int i = 0; i < apps.length; i++) {
                names[i] = PaymentApp.label(apps[i]);
                inks[i] = Html.appInk(apps[i]);
                spent[i] = in.appSpent(apps[i]);
                figures[i] = Money.format(spent[i]) + " · " + t("{0} payments", in.appCount(apps[i]));
            }
            b.append(Viz.ranked(names, inks, spent, figures));
        }
        if (in.internalMonthToDate() > 0) {
            b.append("<p class=\"note-line\">").append(Ui.icon("swap")).append("<span>").append(esc(t("{0} moved between your own "
                    + "accounts (reloads, bank to e-wallet) is not counted as spending.", Money.format(in.internalMonthToDate()))))
                    .append("</span></p>");
        }
        b.append("</section>");

        // the monthly report
        YearMonth ym = YearMonth.from(now);
        Insights last = new Insights(mine, ym.minusMonths(1).atEndOfMonth());
        b.append("<section class=\"card rep-card s6\" id=\"c-report\" aria-labelledby=\"rp-h\"><div class=\"card-h\"><h2 id=\"rp-h\">")
                .append(esc(t("Monthly report"))).append("</h2>").append(Ui.icon("file")).append("</div><p class=\"muted small\">")
                .append(esc(t("Each month on one page: where it went, against the month before, day by day, which app paid "
                        + "and your budgets."))).append("</p><dl class=\"rep-mini\"><div><dt>")
                .append(esc(I18n.monthName(lang, ym.minusMonths(1).toString()))).append("</dt><dd>")
                .append(Money.format(last.monthToDate())).append("</dd></div><div><dt>").append(esc(t("So far this month")))
                .append("</dt><dd>").append(Money.format(mtd)).append("</dd></div><div><dt>").append(esc(t("Per day")))
                .append("</dt><dd>").append(Money.format(in.averagePerDay())).append("</dd></div></dl><div class=\"actions\">")
                .append("<a class=\"button\" href=\"/report\">").append(esc(t("Open this month"))).append("</a>")
                .append("<a class=\"button secondary\" href=\"/report?month=").append(ym.minusMonths(1)).append("\">")
                .append(esc(t("Last month"))).append("</a></div></section>");
        b.append("</div>");
        return page(t("Insights"), name, false, sessions.takeFlash(token), b.toString());
    }

    /**
     * The month so far as a running total against last month's running total, one point per day,
     * with the day's figures on hover or tap; the daily bars are folded under it.
     */
    private String trendCard(Insights in, Transaction[] mine, LocalDate now, String cls) {
        YearMonth ym = YearMonth.from(now);
        int days = ym.lengthOfMonth();
        int today = now.getDayOfMonth();
        long[] daily = in.dailyThisMonth();
        long[] lastDaily = new Insights(mine, ym.minusMonths(1).atEndOfMonth()).dailyThisMonth();
        long[] run = new long[Math.min(today, daily.length)];
        long sum = 0;
        for (int i = 0; i < run.length; i++) {
            sum += daily[i];
            run[i] = sum;
        }
        long[] before = new long[Math.min(days, lastDaily.length)];
        long sumBefore = 0;
        for (int i = 0; i < before.length; i++) {
            sumBefore += lastDaily[i];
            before[i] = sumBefore;
        }
        String[] tips = new String[days];
        for (int i = 0; i < days; i++) {
            String day = I18n.dayMonth(lang, now.getMonthValue(), i + 1);
            if (i < run.length) {
                tips[i] = day + ": " + Money.format(run[i]) + (i < before.length ? " · " + t("last month {0}",
                        Money.format(before[i])) : "");
            } else if (i < before.length) {
                tips[i] = day + ": " + t("last month {0}", Money.format(before[i]));
            }
        }
        long mtd = in.monthToDate();
        long sameDay = in.lastMonthSameDay();
        String aria = t("Spent so far this month: {0}. Last month by this day: {1}.", Money.format(mtd), Money.format(sameDay));
        StringBuilder b = new StringBuilder("<section class=\"card ").append(cls).append("\" id=\"c-days\" aria-labelledby=\"td-h\">")
                .append("<div class=\"card-h\"><h2 id=\"td-h\">").append(esc(t("This month against the last"))).append("</h2>")
                .append("<ul class=\"tr-key\"><li><i></i>").append(esc(t("This month"))).append("</li><li><i class=\"cmp\"></i>")
                .append(esc(t("Last month"))).append("</li></ul></div><div class=\"kpi-row\"><div><p class=\"k\">")
                .append(esc(t("Spent so far"))).append("</p><p class=\"big-num\">").append(Skin.fig(mtd, "l")).append("</p>")
                .append(delta(mtd, sameDay, "last month by this day")).append("</div><div><p class=\"k\">")
                .append(esc(t("Per day"))).append("</p><p class=\"mid-num\">").append(Money.format(in.averagePerDay()))
                .append("</p></div><div><p class=\"k\">").append(esc(t("Last month"))).append("</p><p class=\"mid-num\">")
                .append(Money.format(sumBefore)).append("</p></div></div>");
        if (mtd == 0 && sumBefore == 0) {
            b.append(Ui.empty("trend", t("No spending recorded yet this month."), "", ""));
        } else {
            b.append(Charts.trend(aria, run, before, days, tips, new String[] {I18n.dayMonth(lang, now.getMonthValue(), 1),
                I18n.dayMonth(lang, now.getMonthValue(), days / 2), I18n.dayMonth(lang, now.getMonthValue(), days)}));
            b.append("<details class=\"disclose\"><summary>").append(esc(t("Spending per day"))).append("</summary>")
                    .append(Charts.dailyBars(lang, daily, today - 1, in.averagePerDay(), now.getMonthValue())).append("</details>");
        }
        return b.append("</section>").toString();
    }

    // ----- planning -----

    /** Planning: smart budgets, savings goals and what-if. */
    private String planningPage(User user, String token, Form query) {
        String name = user.getUsername();
        String wi = query.get("wi");
        return page(t("Plan"), name, false, sessions.takeFlash(token), PlanningView.page(lang, ledger.userData(name),
                wi.isEmpty() ? null : wi, query.getInt("cut", 20)));
    }

    /** Saves the monthly spending limit (Home or Planning); blank clears it. */
    private void setSpendingLimit(HttpExchange ex, String token, User user, Form form) throws IOException {
        String text = form.get("limit").trim();
        String back = "/home#safe".equals(form.get("back")) ? "/home#safe" : "/planning#savings";
        try {
            long sen = text.isEmpty() ? 0 : WebLedger.parseBalance(text);
            ledger.setSpendingLimit(user.getUsername(), sen);
            sessions.flash(token, sen <= 0 ? t("Spending limit cleared.") : t("Spending limit saved: {0} a month.",
                    Money.format(sen)));
        } catch (InvalidInputException e) {
            sessions.flash(token, t(e.getMessage()));
        }
        redirect(ex, back);
    }

    /** Saves the monthly savings target from Planning; blank clears it (20% of the income is kept). */
    private void setSavingsTarget(HttpExchange ex, User user, String token, Form form) throws IOException {
        String text = form.get("target").trim();
        try {
            long sen = text.isEmpty() ? -1 : WebLedger.parseBalance(text);
            ledger.setSavingsTarget(user.getUsername(), sen);
            sessions.flash(token, sen < 0 ? t("Savings target cleared: Safe to Spend keeps {0}% of your income aside.",
                    SafeToSpend.DEFAULT_PERCENT) : t("Savings target saved: {0} a month.", Money.format(sen)));
        } catch (InvalidInputException e) {
            sessions.flash(token, t(e.getMessage()));
        }
        redirect(ex, "/planning#savings");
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

    // ----- budgets -----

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
        int active = 0;
        for (int i = 0; i < subs.length; i++) {
            if (subs[i].active) {
                active++;
            }
        }
        StringBuilder b = new StringBuilder(Ui.pageHead("<a href=\"/planning\">" + esc(t("Plan")) + "</a>",
                esc(t("Subscriptions")), ""));
        b.append("<div class=\"bento\"><section class=\"card kpi s4 mini\"><h2 class=\"k\">").append(esc(t("Still charging, per month")))
                .append("</h2><p class=\"v\">").append(Money.format(monthly)).append("</p><p class=\"d\">")
                .append(esc(t("{0} active", active))).append("</p></section><section class=\"card kpi s4 mini\"><h2 class=\"k\">")
                .append(esc(t("Per year"))).append("</h2><p class=\"v\">").append(Money.format(monthly * 12)).append("</p><p class=\"d\">")
                .append(esc(t("if nothing changes"))).append("</p></section><section class=\"card kpi s4\"><h2 class=\"k\">")
                .append(Ui.icon("sparkle")).append("</h2><p class=\"d tip-line\">")
                .append(esc(t("Tip: cancel what you no longer use. Every RM10 a month is RM120 a year."))).append("</p></section>");
        UserData subData = ledger.userData(user.getUsername());
        Finding[] watch = Findings.run(new Detector[] {new SubscriptionWatch()}, subData, lang);
        if (watch.length > 0) {
            b.append("<section class=\"card s12\" aria-labelledby=\"sw-h\"><div class=\"card-h\"><h2 id=\"sw-h\">")
                    .append(esc(t("Subscription watch"))).append(" <span class=\"count hot\">").append(watch.length)
                    .append("</span></h2></div><div class=\"review-grid\">").append(Cards.list(lang, watch, 0, watch.length, "/subscriptions"))
                    .append("</div></section>");
        }
        if (active > 0) {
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
            b.append("<section class=\"card s7\"><div class=\"card-h\"><h2>").append(esc(t("Next 30 days"))).append("</h2>")
                    .append(Ui.icon("calendar")).append("</div>").append(Viz.timeline(lang, names, dates, costs, LocalDate.now()))
                    .append("</section><section class=\"card s5\"><div class=\"card-h\"><h2>").append(esc(t("What each costs a year")))
                    .append("</h2></div>").append(Viz.ranked(names, inks, yearly, figs).replace("class=\"rk\"", "class=\"rk stack\""))
                    .append("</section>");
        }
        b.append("<section class=\"card s12\"><div class=\"card-h\"><h2>").append(esc(t("All subscriptions"))).append("</h2></div>");
        if (subs.length == 0) {
            b.append(Ui.empty("repeat", t("No subscriptions found yet."), t("No subscriptions found yet. BelanjaWise lists well-known "
                    + "services (Netflix, Spotify, iCloud, ChatGPT, gyms...) and anything that charges about the same amount every "
                    + "month."), ""));
        } else {
            b.append("<div class=\"table-scroll\"><table><thead><tr><th>").append(esc(t("Service"))).append("</th><th class=\"num\">")
                    .append(esc(t("Monthly"))).append("</th><th class=\"num\">").append(esc(t("Yearly"))).append("</th><th>")
                    .append(esc(t("Charged"))).append("</th><th>").append(esc(t("Last charge"))).append("</th><th>")
                    .append(esc(t("Next expected"))).append("</th><th>").append(esc(t("Paid with"))).append("</th><th>")
                    .append(esc(t("Status"))).append("</th></tr></thead><tbody>");
            for (int i = 0; i < subs.length; i++) {
                Insights.Subscription s = subs[i];
                b.append("<tr><td><b>").append(esc(s.displayName)).append("</b></td><td class=\"num\">")
                        .append(Money.format(s.monthlyCost)).append("</td><td class=\"num\">")
                        .append(Money.format(s.monthlyCost * 12)).append("</td><td>")
                        .append(esc(t("{0} months", s.months))).append("</td><td>").append(s.lastDate)
                        .append("</td><td>").append(s.active ? s.nextExpected : "-").append("</td><td>")
                        .append(esc(PaymentApp.label(s.app))).append("</td><td>")
                        .append(s.active ? Ui.chip("ok", t("Charging")) : Ui.chip("", t("Stopped")))
                        .append("</td></tr>");
            }
            b.append("</tbody></table></div>");
        }
        b.append("</section></div>");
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
            redirect(ex, "/add#manual");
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
                + "<a class=\"button secondary\" style=\"margin-top:12px\" href=\"/add#manual\">" + esc(t("Cancel"))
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
            redirect(ex, "/add#manual");
            return;
        }
        if (!Category.isExpenseCategory(category) || date == null || form.get("description").trim().isEmpty()) {
            sessions.flash(token, t("Please choose a category."));
            redirect(ex, "/add#manual");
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
        String name = user.getUsername();
        Transaction[] rows = newestFirst(ledger.transactions().forUserInMonth(name, month));
        LocalDate today = LocalDate.now();
        LocalDate asOf = ym.equals(YearMonth.from(today)) ? today : ym.atEndOfMonth();
        long[] cats = ym.isAfter(YearMonth.from(today)) ? new long[Category.EXPENSE.length]
                : new Insights(ledger.transactions().forUser(name), asOf).categoryMonthToDate();
        String review = Cards.review(lang, Findings.review(ledger.userData(name), lang), month, "");
        return page(t("Activity"), name, false, sessions.takeFlash(token), ActivityView.page(lang, month, rows, cats, review,
                ActivityView.importCard(lang, inApp), today));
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
        return Ui.pageHead("<a href=\"/transactions?month=" + esc(t.getDate().substring(0, 7)) + "\">" + esc(t("Activity")) + "</a>",
                esc(t("Edit transaction")), "")
                + "<div class=\"bento\"><section class=\"card s7\"><div class=\"card-h\"><h2>" + esc(t.getDescription()) + "</h2>"
                + Ui.chip("", kind) + "</div>"
                + (problem == null ? "" : "<div class=\"warn\" role=\"alert\">" + esc(t(problem)) + "</div>")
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
                + "<div class=\"actions form-actions\"><button>" + esc(t("Save changes")) + "</button>"
                + "<a class=\"button secondary\" href=\"/transactions?month="
                + esc(t.getDate().substring(0, 7)) + "\">" + esc(t("Cancel")) + "</a></div></form></section></div>";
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
        if (form.getInt("id2", -1) > 0) {
            ledger.convertToTransfer(user.getUsername(), form.getInt("id2", -1));
        }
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
        long[] daily = in.dailyThisMonth();
        int spentDays = 0;
        for (int i = 0; i < daily.length && i < lastDay; i++) {
            if (daily[i] > 0) {
                spentDays++;
            }
        }

        StringBuilder b = new StringBuilder(Ui.pageHead("<a href=\"/insights\">" + esc(t("Monthly report")) + "</a>", esc(mon),
                Ui.monthNav(lang, "/report", month)));
        b.append("<div class=\"bento\">");
        // the month as one number
        b.append("<section class=\"card hero s6 r2\" id=\"r-total\"><div class=\"hero-top\"><h2>")
                .append(esc(current ? t("Spent in {0} so far", mon) : t("Spent in {0}", mon))).append("</h2></div><p class=\"hero-num\">")
                .append("<small>RM</small><span data-count=\"").append(total).append("\" data-prefix=\"\">")
                .append(esc(Money.format(total).substring(2))).append("</span></p><p class=\"hero-line\">")
                .append(before > 0 ? delta(total, before, current ? "last month by this day" : "last month")
                        : esc(t("Nothing to compare with last month."))).append("</p></section>")
                .append(miniTile(t("Per day"), Money.format(lastDay == 0 ? 0 : total / lastDay), t("over {0} days", lastDay)))
                .append(miniTile(t("Days with spending"), t("{0} of {1}", spentDays, lastDay), mon))
                .append(miniTile(t("Money in"), Money.format(in.receivedMonthToDate()), t("income received")))
                .append(miniTile(t("Between my accounts"), Money.format(in.internalMonthToDate()), t("not counted as spending")));

        // where it went
        int top = -1;
        for (int i = 0; i < cats.length; i++) {
            if (cats[i] > 0 && (top < 0 || cats[i] > cats[top])) {
                top = i;
            }
        }
        b.append("<section class=\"card s12\" id=\"r-where\"><div class=\"card-h\"><h2>").append(esc(t("Where the money went")))
                .append("</h2></div><p class=\"lead-line\">").append(top < 0 ? esc(t("Nothing spent yet."))
                        : t("{0} took the most: {1}% of the month.", "<b>" + esc(I18n.category(lang, Category.EXPENSE[top])) + "</b>",
                        Charts.percent(cats[top], total))).append("</p>").append(Viz.split(lang, cats)).append("</section>");

        // against last month
        long change = total - before;
        b.append("<section class=\"card s7\" id=\"r-compare\"><div class=\"card-h\"><h2>").append(esc(t("{0} against {1}", mon,
                I18n.monthName(lang, ym.minusMonths(1).toString())))).append("</h2></div><p class=\"lead-line\">")
                .append(before <= 0 ? esc(t("No spending last month to compare with."))
                        : change > 0 ? t("Up {0} on last month.", "<b>" + esc(Money.format(change)) + "</b>")
                        : t("Down {0} on last month.", "<b>" + esc(Money.format(-change)) + "</b>"))
                .append("</p>").append(Viz.dumbbell(lang, cats, catsBefore)).append("</section>");

        // day by day
        b.append("<section class=\"card s5\" id=\"r-days\"><div class=\"card-h\"><h2>").append(esc(t("Day by day")))
                .append("</h2></div><p class=\"lead-line\">").append(lastDay == 0 ? esc(t("This month has not started."))
                        : t("Money went out on {0} days.", "<b>" + t("{0} of {1}", spentDays, lastDay) + "</b>")).append("</p>")
                .append(Viz.calendar(lang, daily, ym, lastDay)).append("</section>");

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
        b.append("<section class=\"card s6\" id=\"r-apps\"><div class=\"card-h\"><h2>").append(esc(t("Which app paid")))
                .append("</h2></div>").append(used == 0 ? Ui.empty("phone", t("No payments in this month."), "", "")
                        : "<p class=\"lead-line\">" + t("Paid through {0} apps.", "<b>" + used + "</b>") + "</p>"
                        + Viz.ranked(appNames, inks, appSpent, appFig)).append("</section>");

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
        b.append("<section class=\"card s6\" id=\"r-budgets\"><div class=\"card-h\"><h2>").append(esc(t("Budgets"))).append("</h2>")
                .append(budgets.length == 0 ? "" : over == 0 ? Ui.chip("ok", t("Every budget held."))
                        : Ui.chip("risk", t("{0} budgets went over.", over))).append("</div>")
                .append(budgets.length == 0 ? Ui.empty("gauge", t("No budgets yet."), t("Set one and it shows here as a meter."),
                        "<a class=\"button secondary\" href=\"/planning#budgets\">" + esc(t("Plan")) + "</a>")
                        : Viz.meters(lang, bc, bs, bl)).append("</section>");

        b.append("<section class=\"card s12\"><details class=\"disclose\"><summary>").append(Ui.icon("file"))
                .append(esc(t("Read it as text"))).append("</summary>").append(englishNote()).append("<pre class=\"report-text\">")
                .append(esc(report)).append("</pre><p class=\"hint\">").append(esc(t("Also saved to {0}.", file)))
                .append("</p></details></section></div>");
        return page(t("Report"), name, false, sessions.takeFlash(token), b.toString());
    }

    /** A small number tile: label, value (already formatted text) and one line under it. */
    private static String miniTile(String label, String value, String detail) {
        return "<section class=\"card kpi s3 mini\"><h2 class=\"k\">" + esc(label) + "</h2><p class=\"v\">" + esc(value)
                + "</p><p class=\"d\">" + esc(detail) + "</p></section>";
    }

    /**
     * Advice for a month: the AI's tips (each amount checked against the user's records) or the
     * built-in rules when the AI is not set up, slow or wrong. Returns the line that says where the
     * tips come from, and the tips.
     */
    private String[] advice(String name, String month, long income) {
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
        return new String[] {source, advice};
    }

    /** The tips as a numbered list, at most max of them. */
    private String tipsList(String advice, int max) {
        StringBuilder b = new StringBuilder("<ol class=\"tips\">");
        String[] lines = advice.split("\r?\n");
        int shown = 0;
        for (int i = 0; i < lines.length && shown < max; i++) {
            String line = lines[i].trim().replace("**", "").replaceFirst("^([-*•]|[0-9]+[.)])[ \t]*", "");
            // a heading such as "Basic tips (worked out without AI):" is not a tip; the source line says where they come from
            if (!line.isEmpty() && !line.endsWith(":")) {
                b.append("<li><span>").append(esc(line)).append("</span></li>");
                shown++;
            }
        }
        if (shown == 0) {
            b.append("<li><span>").append(esc(t("No tips for this month yet."))).append("</span></li>");
        }
        return b.append("</ol>").toString();
    }

    /** The advice card's inside for the Insights page, loaded after the page: three tips and where they come from. */
    private String adviceCard(User user) {
        String name = user.getUsername();
        String[] a = advice(name, thisMonth(), ledger.profiles().getIncome(name));
        return tipsList(a[1], 3) + "<p class=\"ai-src\">" + esc(a[0]) + "</p>" + englishNote();
    }

    private String advicePage(User user, String token, String monthParam) {
        String month = validMonth(monthParam);
        String name = user.getUsername();
        long income = ledger.profiles().getIncome(name);
        String[] a = advice(name, month, income);
        YearMonth ym = YearMonth.parse(month);
        LocalDate now = LocalDate.now();
        LocalDate asOf = ym.equals(YearMonth.from(now)) ? now : ym.atEndOfMonth();
        Insights in = new Insights(ledger.transactions().forUser(name), asOf);
        long spent = ym.isAfter(YearMonth.from(now)) ? 0 : in.monthToDate();

        StringBuilder b = new StringBuilder(Ui.pageHead("<a href=\"/insights\">" + esc(t("Advice")) + "</a>",
                esc(I18n.monthName(lang, month)), Ui.monthNav(lang, "/advice", month)));
        b.append("<div class=\"bento\"><section class=\"card ai-card s7\"><div class=\"card-h\"><h2>").append(Ui.icon("sparkle"))
                .append(esc(t("What to try"))).append("</h2></div>").append(tipsList(a[1], 12)).append("<p class=\"ai-src\">")
                .append(esc(a[0])).append("</p>").append(englishNote()).append("</section>");
        b.append("<section class=\"card s5\"><div class=\"card-h\"><h2>").append(esc(t("Income against spending"))).append("</h2></div>");
        if (income > 0) {
            long kept = income - spent;
            b.append("<p class=\"k\">").append(esc(kept >= 0 ? t("Left of your income") : t("Spent beyond your income")))
                    .append("</p><p class=\"fc-big\">").append(Money.format(Math.abs(kept))).append("</p><p class=\"fc-range\">")
                    .append(esc(t("Savings rate {0}%", kept <= 0 ? 0 : kept * 100 / income))).append("</p><div class=\"meters\">")
                    .append(Viz.meter(lang, t("Spent"), spent, income, t("of your income"))).append("</div>");
        } else {
            b.append(Ui.empty("wallet", t("No income set"), t("Tip: set your monthly income in Settings to see your savings rate "
                    + "and savings tips."), "<a class=\"button secondary\" href=\"/settings#income\">" + esc(t("Settings")) + "</a>"));
        }
        b.append("<h3 class=\"sub-k\">").append(esc(t("Where it went"))).append("</h3>")
                .append(Viz.split(lang, in.categoryMonthToDate())).append("</section></div>");
        return page(t("Advice"), name, false, sessions.takeFlash(token), b.toString());
    }

    /** Says that the report and advice text is still in English (when the page is in another language). */
    private String englishNote() {
        return I18n.EN.equals(lang) ? "" : "<p class=\"hint\">" + esc(t("This text is only available in English for now."))
                + "</p>";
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
        redirect(ex, "/planning#budgets");
    }

    private String settingsPage(User user, String token) {
        long income = ledger.profiles().getIncome(user.getUsername());
        String current = income > 0 ? Money.format(income).substring(2).replace(",", "") : "";
        StringBuilder b = new StringBuilder(Ui.pageHead(esc(user.getUsername()), esc(t("Settings")), ""));
        b.append("<div class=\"bento\"><section class=\"card s6\" id=\"appearance\" aria-labelledby=\"ap-h\"><div class=\"card-h\">")
                .append("<h2 id=\"ap-h\">").append(esc(t("Appearance"))).append("</h2>").append(Ui.icon("sun")).append("</div>")
                .append("<p class=\"muted small\">").append(esc(t("Light, dark, or the same as your device."))).append("</p>")
                .append(Ui.themeSwitch(lang)).append("<h3 class=\"sub-k\">").append(esc(t("Language"))).append("</h3>")
                .append(Ui.langSwitch(lang, "/settings")).append("</section>");
        b.append("<section class=\"card s6\" id=\"income\" aria-labelledby=\"in-h\"><div class=\"card-h\"><h2 id=\"in-h\">")
                .append(esc(t("Monthly income"))).append("</h2>").append(Ui.icon("wallet")).append("</div>")
                .append("<form class=\"inline-form\" method=\"post\" action=\"/settings/income\"><label for=\"inc\">")
                .append(esc(t("Monthly income in RM (blank = not set)"))).append("</label><div class=\"inline\"><input id=\"inc\" ")
                .append("name=\"income\" inputmode=\"decimal\" value=\"").append(esc(current)).append("\"><button>")
                .append(esc(t("Save income"))).append("</button></div></form><p class=\"hint\">")
                .append(esc(t("Used only for your savings rate and savings tips."))).append("</p></section>");
        if (inApp) {
            b.append(ActivityView.importCard(lang, true).replace("class=\"card imp\"", "class=\"card imp s6\""));
        } else {
            b.append("<section class=\"card s6\" aria-labelledby=\"inst-h\"><div class=\"card-h\"><h2 id=\"inst-h\">")
                    .append(esc(t("Install on your phone"))).append("</h2>").append(Ui.icon("phone")).append("</div><p class=\"muted small\">")
                    .append(esc(t("BelanjaWise can be added to your home screen and opens like an app."))).append("</p>")
                    .append("<button id=\"install\" class=\"secondary\" hidden>").append(esc(t("Install BelanjaWise")))
                    .append("</button><ul class=\"steps\"><li><span>")
                    .append(esc(t("Android (Chrome): menu (three dots) > Install app or Add to Home screen."))).append("</span></li><li><span>")
                    .append(esc(t("iPhone (Safari): Share button > Add to Home Screen."))).append("</span></li><li><span>")
                    .append(esc(t("On Android you can then share a payment receipt or copied notification to BelanjaWise "
                            + "and it opens the import form."))).append("</span></li></ul>")
                    .append("<script>let installPrompt;addEventListener('beforeinstallprompt',e=>{e.preventDefault();installPrompt=e;"
                            + "document.getElementById('install').hidden=false;});document.getElementById('install').onclick=()=>{"
                            + "if(installPrompt){installPrompt.prompt();installPrompt=null;}};</script></section>");
        }
        b.append("<section class=\"card s6\" id=\"ai\" aria-labelledby=\"ai-s-h\"><div class=\"card-h\"><h2 id=\"ai-s-h\">")
                .append(esc(t("AI"))).append("</h2>").append(ledger.aiConfigured() ? Ui.chip("ok", t("On")) : Ui.chip("", t("Off")))
                .append("</div><p>").append(esc(ledger.aiConfigured() ? t("AI is set up.")
                        : t("AI is not set up. BelanjaWise still works: you choose categories yourself and advice uses built-in rules.")))
                .append("</p>").append(ledger.aiConfigured() ? PrivacyView.aiNote(lang) : "").append("</section>")
                .append(PrivacyView.card(lang, ledger.usesCloud(), user instanceof AdminUser)).append("</div>");
        return page(t("Settings"), user.getUsername(), false, sessions.takeFlash(token), b.toString());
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
        StringBuilder b = new StringBuilder(Ui.pageHead(esc(t("Admin")), esc(I18n.monthName(lang, month)),
                Ui.monthNav(lang, "/admin", month)));
        String report = ledger.reports().systemReport(month);
        ledger.files().saveReport("system_" + month + ".txt", report);
        b.append("<div class=\"bento\"><section class=\"card s8\"><div class=\"card-h\"><h2>").append(esc(t("System report")))
                .append("</h2>").append(Ui.icon("file")).append("</div><pre class=\"report-text\">").append(esc(report)).append("</pre></section>");
        User[] users = ledger.allUsers();
        b.append("<section class=\"card s4\"><div class=\"card-h\"><h2>").append(esc(t("Users"))).append(" <span class=\"count\">")
                .append(users.length).append("</span></h2></div><ul class=\"lst\">");
        for (int i = 0; i < users.length; i++) {
            b.append("<li><span class=\"av\" aria-hidden=\"true\">").append(esc(users[i].getUsername().substring(0, 1).toUpperCase()))
                    .append("</span><div class=\"li-t\"><b>").append(esc(users[i].getUsername())).append("</b><span>")
                    .append(esc(String.valueOf(users[i].getRole()))).append("</span></div><span></span></li>");
        }
        b.append("</ul><p class=\"hint\">").append(esc(t("Deleting users and editing keywords: use the console version.")))
                .append("</p></section><section class=\"card s12\"><div class=\"card-h\"><h2>").append(esc(t("AI log")))
                .append("</h2></div><pre class=\"report-text\">").append(esc(ledger.files().readAiLog())).append("</pre></section></div>");
        return page(t("Admin"), admin.getUsername(), true, sessions.takeFlash(token), b.toString());
    }

    /** A page for a problem (offline, not found, an error): an icon, a title, a line and a way back. */
    private String problemPage(String icon, String title, String text, String href, String label) {
        return "<div class=\"bento\"><section class=\"card s7 problem\">" + Ui.empty(icon, title, text, "<a class=\"button\" href=\""
                + href + "\">" + esc(label) + "</a>") + "</section></div>";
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
