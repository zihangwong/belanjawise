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
     * A whole page.
     *
     * @param username the logged-in user for the top bar, or null on the login page
     * @param isAdmin  shows the admin link instead of the member links
     * @param flash    a one-time message, or null
     */
    public static String page(String title, String username, boolean isAdmin, String flash, String body) {
        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html lang=\"en\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
                .append("<title>").append(esc(title)).append(" - BelanjaWise</title>")
                .append("<style>").append(CSS).append("</style></head><body>");
        html.append("<header class=\"top\"><a class=\"brand\" href=\"/\">BelanjaWise</a>");
        if (username != null) {
            html.append("<nav>");
            if (isAdmin) {
                html.append("<a href=\"/admin\">Admin</a>");
            } else {
                html.append("<a href=\"/home\">Home</a><a href=\"/transactions\">Transactions</a>")
                        .append("<a href=\"/report\">Report</a><a href=\"/advice\">Advice</a>")
                        .append("<a href=\"/settings\">Settings</a>");
            }
            html.append("<form method=\"post\" action=\"/logout\"><button class=\"link\">Log out (")
                    .append(esc(username)).append(")</button></form></nav>");
        }
        html.append("</header><main>");
        if (flash != null && !flash.isEmpty()) {
            html.append("<div class=\"flash\">").append(nl2br(esc(flash))).append("</div>");
        }
        html.append(body).append("</main><footer>BelanjaWise - all your payment apps in one ledger.")
                .append(" Data stays in the data/ folder of this computer.</footer></body></html>");
        return html.toString();
    }

    /** Line breaks as &lt;br&gt; (for text that is already escaped). */
    public static String nl2br(String escaped) {
        return escaped.replace("\n", "<br>");
    }

    /** A &lt;select&gt; of category codes, labelled, with one selected (or none). */
    public static String categorySelect(String name, String[] codes, String selected) {
        StringBuilder s = new StringBuilder("<select name=\"" + name + "\" required>");
        if (selected == null) {
            s.append("<option value=\"\">Choose a category</option>");
        }
        for (int i = 0; i < codes.length; i++) {
            s.append("<option value=\"").append(codes[i]).append('"');
            if (codes[i].equals(selected)) {
                s.append(" selected");
            }
            s.append('>').append(esc(Category.label(codes[i]))).append("</option>");
        }
        return s.append("</select>").toString();
    }

    /** A &lt;select&gt; of payment apps (Manual first). */
    public static String appSelect(String name) {
        StringBuilder s = new StringBuilder("<select name=\"" + name + "\">");
        s.append("<option value=\"").append(PaymentApp.MANUAL).append("\">")
                .append(esc(PaymentApp.label(PaymentApp.MANUAL))).append("</option>");
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            if (!PaymentApp.MANUAL.equals(PaymentApp.ALL[i])) {
                s.append("<option value=\"").append(PaymentApp.ALL[i]).append("\">")
                        .append(esc(PaymentApp.label(PaymentApp.ALL[i]))).append("</option>");
            }
        }
        return s.append("</select>").toString();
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
}
