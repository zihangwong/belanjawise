package belanjawise.web;

import belanjawise.Category;
import belanjawise.PaymentApp;

/** Builds the HTML pages: the shared layout and styles, escaping, and small form pieces. */
public final class Html {

    private Html() {
    }

    /** Escapes text so user input can never become HTML. */
    public static String esc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '<') {
                out.append("&lt;");
            } else if (c == '>') {
                out.append("&gt;");
            } else if (c == '&') {
                out.append("&amp;");
            } else if (c == '"') {
                out.append("&quot;");
            } else if (c == '\'') {
                out.append("&#39;");
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * A whole page, in the user's language, installable as an app (manifest and service worker).
     *
     * @param lang     I18n language code
     * @param here     this page's path and query, so the language links come back to it
     * @param username the logged-in user for the top bar, or null on the login page
     * @param isAdmin  shows the admin link instead of the member links
     * @param flash    a one-time message, or null
     */
    public static String page(String lang, String here, String title, String username, boolean isAdmin, String flash,
                              String body) {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html lang=\"").append(I18n.htmlLang(lang)).append("\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">")
                .append("<title>").append(esc(title)).append(" - BelanjaWise</title>")
                .append("<link rel=\"manifest\" href=\"/manifest.webmanifest\">")
                .append("<meta name=\"theme-color\" content=\"").append(Pwa.THEME_COLOR).append("\">")
                .append("<link rel=\"icon\" href=\"/icon-192.png\" type=\"image/png\">")
                .append("<link rel=\"apple-touch-icon\" href=\"/apple-touch-icon.png\">")
                .append("<meta name=\"apple-mobile-web-app-capable\" content=\"yes\">")
                .append("<meta name=\"apple-mobile-web-app-title\" content=\"BelanjaWise\">")
                .append("<style>").append(CSS).append(CHART_CSS).append("</style></head><body>");
        html.append("<header class=\"top\"><a class=\"brand\" href=\"/\">BelanjaWise</a>");
        if (username != null) {
            html.append("<nav>");
            if (isAdmin) {
                html.append(link("/admin", I18n.t(lang, "Admin")));
            } else {
                html.append(link("/home", I18n.t(lang, "Dashboard"))).append(link("/add", I18n.t(lang, "Add")))
                        .append(link("/transactions", I18n.t(lang, "Transactions")))
                        .append(link("/subscriptions", I18n.t(lang, "Subscriptions")))
                        .append(link("/report", I18n.t(lang, "Report"))).append(link("/advice", I18n.t(lang, "Advice")))
                        .append(link("/settings", I18n.t(lang, "Settings")));
            }
            html.append("<form method=\"post\" action=\"/logout\"><button class=\"link\">")
                    .append(esc(I18n.t(lang, "Log out ({0})", username))).append("</button></form></nav>");
        }
        html.append("</header><main>");
        if (flash != null && !flash.isEmpty()) {
            html.append("<div class=\"flash\" role=\"status\">").append(nl2br(esc(flash))).append("</div>");
        }
        html.append(body).append("</main><footer><div>").append(esc(I18n.t(lang, "All your payment apps in one ledger.")))
                .append("</div><div class=\"langs\">");
        for (int i = 0; i < I18n.LANGS.length; i++) {
            String code = I18n.LANGS[i];
            if (code.equals(lang)) {
                html.append("<strong>").append(esc(I18n.NAMES[i])).append("</strong>");
            } else {
                html.append("<a lang=\"").append(I18n.htmlLang(code)).append("\" href=\"/lang?to=").append(code)
                        .append("&amp;back=").append(esc(urlEncode(here == null ? "/" : here))).append("\">")
                        .append(esc(I18n.NAMES[i])).append("</a>");
            }
        }
        html.append("</div></footer>")
                .append("<script>if('serviceWorker' in navigator){navigator.serviceWorker.register('/sw.js');}</script>")
                .append("</body></html>");
        return html.toString();
    }

    private static String link(String href, String text) {
        return "<a href=\"" + href + "\">" + esc(text) + "</a>";
    }

    /** Percent-encodes text for a URL query value. */
    static String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8);
    }

    /** Line breaks as &lt;br&gt; (for text that is already escaped). */
    public static String nl2br(String escaped) {
        return escaped.replace("\n", "<br>");
    }

    /** A &lt;select&gt; of category codes, labelled in the user's language, with one selected (or none). */
    public static String categorySelect(String lang, String name, String[] codes, String selected) {
        StringBuilder s = new StringBuilder("<select name=\"" + name + "\" required>");
        if (selected == null) {
            s.append("<option value=\"\">").append(esc(I18n.t(lang, "Choose a category"))).append("</option>");
        }
        for (int i = 0; i < codes.length; i++) {
            s.append("<option value=\"").append(codes[i]).append('"');
            if (codes[i].equals(selected)) {
                s.append(" selected");
            }
            s.append('>').append(esc(I18n.category(lang, codes[i]))).append("</option>");
        }
        return s.append("</select>").toString();
    }

    /** A &lt;select&gt; of payment apps (Manual first), with one selected (null = Manual). */
    public static String appSelect(String name, String selected) {
        StringBuilder s = new StringBuilder("<select name=\"" + name + "\">");
        s.append(appOption(PaymentApp.MANUAL, selected));
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            if (!PaymentApp.MANUAL.equals(PaymentApp.ALL[i])) {
                s.append(appOption(PaymentApp.ALL[i], selected));
            }
        }
        return s.append("</select>").toString();
    }

    private static String appOption(String code, String selected) {
        return "<option value=\"" + code + "\"" + (code.equals(selected) ? " selected" : "") + ">"
                + esc(PaymentApp.label(code)) + "</option>";
    }

    /** A hidden form field. */
    public static String hidden(String name, String value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + esc(value) + "\">";
    }

    /** The page styles: mobile first, light and dark. */
    private static final String CSS = ""
            + ":root{--bg:#f6f8f7;--card:#fff;--text:#1d2521;--muted:#5c6b64;--line:#dfe6e2;"
            + "--brand:#1b7f5a;--brand-text:#fff;--warn-bg:#fdecea;--warn:#8c1d18;--bar:#1b7f5a;--flash:#e6f4ee}"
            + "@media (prefers-color-scheme:dark){:root{--bg:#111614;--card:#1a211e;--text:#e6ece9;"
            + "--muted:#9aaba3;--line:#2c3631;--brand:#3fb68b;--brand-text:#06140e;--warn-bg:#3a1d1b;"
            + "--warn:#ffb4ab;--bar:#3fb68b;--flash:#16302a}}"
            + "*{box-sizing:border-box}body{margin:0;background:var(--bg);color:var(--text);"
            + "font:16px/1.5 system-ui,-apple-system,'Segoe UI',Roboto,sans-serif}"
            + ".top{background:var(--brand);color:var(--brand-text);padding:12px 16px;display:flex;flex-wrap:wrap;"
            + "gap:8px 16px;align-items:center;justify-content:space-between}"
            + ".top a,.top .link{color:var(--brand-text);text-decoration:none;font-weight:600}"
            + ".brand{font-size:20px}nav{display:flex;flex-wrap:wrap;gap:4px 14px;align-items:center}"
            + "nav form{margin:0}.top .link{background:none;border:0;padding:0;margin:0;font:inherit;cursor:pointer}"
            + "main{max-width:760px;margin:0 auto;padding:16px}"
            + "footer{max-width:760px;margin:0 auto;padding:16px;color:var(--muted);font-size:13px}"
            + ".card{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:16px;margin:0 0 16px}"
            + "h1{font-size:24px;margin:4px 0 16px}h2{font-size:18px;margin:0 0 12px}"
            + ".muted{color:var(--muted)}.big{font-size:28px;font-weight:700}"
            + ".stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:12px}"
            + "label{display:block;margin:10px 0 4px;font-weight:600}"
            + "input,select,textarea{width:100%;padding:10px;border:1px solid var(--line);border-radius:8px;"
            + "background:var(--bg);color:var(--text);font:inherit}textarea{min-height:140px}"
            + "button,.button{display:inline-block;margin-top:12px;padding:10px 16px;border:0;border-radius:8px;"
            + "background:var(--brand);color:var(--brand-text);font:inherit;font-weight:600;cursor:pointer;text-decoration:none}"
            + ".button.secondary,button.secondary{background:transparent;color:var(--brand);border:1px solid var(--brand)}"
            + "button.danger{background:transparent;color:var(--warn);border:1px solid var(--warn)}"
            + ".actions{display:flex;flex-wrap:wrap;gap:8px}.actions .button{margin-top:0}"
            + ".flash{background:var(--flash);border:1px solid var(--line);border-radius:12px;padding:12px 16px;margin-bottom:16px}"
            + ".warn{background:var(--warn-bg);color:var(--warn);border-radius:8px;padding:8px 12px;margin:8px 0}"
            + ".bar-row{display:grid;grid-template-columns:minmax(110px,30%) 1fr auto;gap:8px;align-items:center;margin:6px 0}"
            + ".bar{height:12px;background:var(--bar);border-radius:6px;min-width:2px}"
            + "pre{white-space:pre-wrap;word-break:break-word;font:14px/1.45 ui-monospace,Consolas,monospace;margin:0}"
            + ".tx{border-top:1px solid var(--line);padding:10px 0}.tx:first-child{border-top:0}"
            + ".tx form{display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin-top:6px}"
            + ".tx form select{width:auto;flex:1;min-width:140px}.tx form button{margin-top:0}"
            + ".row{display:grid;grid-template-columns:1fr 1fr;gap:12px}@media (max-width:480px){.row{grid-template-columns:1fr}}";

    /**
     * Dashboard and chart styles. --c1..--c7 are the categorical slots (fixed order, one per expense
     * category), with separately chosen steps for the dark surface.
     */
    private static final String CHART_CSS = ""
            + ":root{--c1:#257de0;--c2:#f47230;--c3:#00b894;--c4:#f2a600;--c5:#ee7fac;--c6:#008a17;--c7:#6a4ce2;"
            + "--mark:#1b7f5a;--mark-soft:#8cc7ae;--good:#0a7a33;--bad:#b3261e}"
            + "@media (prefers-color-scheme:dark){:root{--c1:#338ced;--c2:#e76624;--c3:#00a888;--c4:#d28e05;"
            + "--c5:#e24d8b;--c6:#0aac23;--c7:#9887ef;--mark:#3fb68b;--mark-soft:#2b6b53;--good:#5fd38a;--bad:#ff8a80}}"
            + "main{max-width:1040px}footer{max-width:1040px}"
            + ".tiles{display:grid;grid-template-columns:repeat(auto-fit,minmax(160px,1fr));gap:12px;margin-bottom:16px}"
            + ".tile{background:var(--card);border:1px solid var(--line);border-radius:12px;padding:14px 16px}"
            + ".tile .k{color:var(--muted);font-size:14px}.tile .v{font-size:26px;font-weight:700;line-height:1.25}"
            + ".tile .d{font-size:13px;color:var(--muted)}.up{color:var(--bad)}.down{color:var(--good)}"
            + ".grid2{display:grid;grid-template-columns:1fr 1fr;gap:16px}@media (max-width:760px){.grid2{grid-template-columns:1fr}}"
            + ".grid2>.card{margin:0}.section{margin-bottom:16px}"
            + ".card h2 .muted{font-weight:400;font-size:14px}"
            + "svg.chart{width:100%;height:auto;display:block;overflow:visible}.chart-scroll{overflow-x:auto}@media (max-width:600px){svg.chart.daily{min-width:560px}svg.chart.weekly{min-width:480px}}"
            + "svg .axis{stroke:var(--line);stroke-width:1}svg .avg{stroke:var(--muted);stroke-width:1.5;stroke-dasharray:4 4}"
            + "svg .mark{fill:var(--mark-soft)}svg .mark.today{fill:var(--mark)}svg .mark:hover{fill:var(--mark)}"
            + "svg .lbl{fill:var(--muted);font-size:11px}svg .lbl.strong{fill:var(--text);font-weight:600}"
            + ".donut-wrap{display:grid;grid-template-columns:minmax(150px,200px) 1fr;gap:16px;align-items:center}"
            + "@media (max-width:480px){.donut-wrap{grid-template-columns:1fr}.donut{max-width:200px;margin:0 auto}}"
            + "svg.donut{width:100%;height:auto}svg.donut .track{fill:none;stroke:var(--line);stroke-width:26}"
            + "svg.donut .seg{fill:none;stroke-width:26}svg.donut .seg:hover{stroke-width:30}"
            + "svg.donut .donut-total{fill:var(--text);font-size:17px;font-weight:700}"
            + "table{width:100%;border-collapse:collapse;font-size:14px}th{text-align:left;color:var(--muted);font-weight:600}"
            + "th,td{padding:6px 4px;border-bottom:1px solid var(--line)}.num{text-align:right;white-space:nowrap}"
            + ".swatch{display:inline-block;width:10px;height:10px;border-radius:3px;margin-right:8px;vertical-align:middle}"
            + ".hbar{margin:10px 0}.hbar-head{display:flex;justify-content:space-between;gap:8px}"
            + ".hbar-track{height:10px;background:var(--line);border-radius:5px;margin-top:4px}"
            + ".hbar-fill{height:10px;background:var(--mark);border-radius:5px}.small{font-size:13px}"
            + ".insight{display:flex;gap:10px;padding:10px 0;border-top:1px solid var(--line)}.insight:first-of-type{border-top:0}"
            + ".tag{display:inline-block;font-size:12px;font-weight:700;padding:2px 8px;border-radius:999px;white-space:nowrap;height:fit-content}"
            + ".tag.bad{background:var(--warn-bg);color:var(--warn)}.tag.ok{background:var(--flash);color:var(--good)}"
            + ".tag.off{background:var(--line);color:var(--muted)}.scroll{overflow-x:auto}"
            + ".head-row{display:flex;flex-wrap:wrap;gap:8px 16px;align-items:center;justify-content:space-between;margin-bottom:12px}"
            + ".head-row h1{margin:0}.head-row .actions .button{margin-top:0}"
            + ":root{--near:#9a5b00;--near-bg:#fff3d6}@media (prefers-color-scheme:dark){:root{--near:#f2b84b;--near-bg:#3a2c10}}"
            + ".tag.near{background:var(--near-bg);color:var(--near)}"
            + ".hbar-fill.bud-ok{background:var(--mark)}.hbar-fill.bud-near{background:var(--near)}"
            + ".hbar-fill.bud-over{background:var(--bad)}"
            + ".tx-actions{display:flex;flex-wrap:wrap;gap:6px 8px;align-items:center;margin-top:6px}"
            + ".tx-actions form{display:flex;flex-wrap:wrap;gap:6px;align-items:center;margin:0}"
            + ".tx-actions select{width:auto}.tx-actions .button,.tx-actions button{margin-top:0}"
            + ".steps{padding-left:20px;margin:8px 0 0}.steps li{margin:4px 0}"
            + "footer{display:flex;flex-wrap:wrap;gap:8px 16px;justify-content:space-between}"
            + ".langs{display:flex;gap:12px}.langs a{color:var(--muted)}"
            + "main{padding-bottom:max(16px,env(safe-area-inset-bottom))}";
}
