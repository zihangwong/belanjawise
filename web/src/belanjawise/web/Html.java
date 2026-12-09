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

    /** The member menu: path and label. */
    private static final String[][] NAV = {
        {"/home", "Dashboard"}, {"/add", "Add"}, {"/transactions", "Transactions"},
        {"/subscriptions", "Subscriptions"}, {"/report", "Report"}, {"/advice", "Advice"}, {"/settings", "Settings"}
    };

    /** The repeated microprint line printed along the edges of the note, like on a ringgit note. */
    static final String MICRO = "<div class=\"micro\" aria-hidden=\"true\">"
            + "BELANJAWISE · SATU LEJAR · ONE LEDGER · ".repeat(14) + "</div>";

    /** The head: meta tags, the installable-app links, the Archivo font and the styles. */
    private static String head(String lang, String title) {
        return "<!doctype html><html lang=\"" + I18n.htmlLang(lang) + "\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">"
                + "<meta name=\"description\" content=\"BelanjaWise puts your Touch 'n Go, ShopeePay, GrabPay, Boost and bank "
                + "payments in one ledger and sorts every payment into a category.\">"
                + "<meta name=\"theme-color\" content=\"#eef2ee\" media=\"(prefers-color-scheme: light)\">"
                + "<meta name=\"theme-color\" content=\"#0f151b\" media=\"(prefers-color-scheme: dark)\">"
                + "<title>" + esc(title) + " - BelanjaWise</title>"
                + "<link rel=\"manifest\" href=\"/manifest.webmanifest\">"
                + "<link rel=\"icon\" href=\"/icon-192.png\" type=\"image/png\">"
                + "<link rel=\"apple-touch-icon\" href=\"/apple-touch-icon.png\">"
                + "<meta name=\"apple-mobile-web-app-capable\" content=\"yes\">"
                + "<meta name=\"apple-mobile-web-app-title\" content=\"BelanjaWise\">"
                + "<link rel=\"preconnect\" href=\"https://fonts.googleapis.com\">"
                + "<link rel=\"preconnect\" href=\"https://fonts.gstatic.com\" crossorigin>"
                + "<link rel=\"stylesheet\" href=\"https://fonts.googleapis.com/css2?family=Archivo:wdth,wght@62..125,100..900&display=swap\">"
                + "<style>" + CSS + CHART_CSS + LANDING_CSS + "</style></head>";
    }

    /** The BelanjaWise mark and wordmark. */
    private static String brand() {
        return "<a class=\"brand\" href=\"/\">" + Note.mark() + "<span>BelanjaWise</span></a>";
    }

    /**
     * A whole page, in the user's language.
     *
     * @param lang     I18n language code
     * @param here     this page's path and query, so the language links come back to it
     * @param username the logged-in user for the top bar, or null when nobody is logged in
     * @param isAdmin  shows the admin link instead of the member links
     * @param flash    a one-time message, or null
     */
    public static String page(String lang, String here, String title, String username, boolean isAdmin, String flash,
                              String body) {
        StringBuilder html = new StringBuilder(head(lang, title));
        html.append("<body><a class=\"skip\" href=\"#main\">").append(esc(I18n.t(lang, "Skip to content"))).append("</a>");
        html.append("<header class=\"top\"><div class=\"top-in\">").append(brand());
        if (username != null) {
            html.append("<nav aria-label=\"Main\">");
            if (isAdmin) {
                html.append("<a href=\"/admin\" aria-current=\"page\">").append(esc(I18n.t(lang, "Admin"))).append("</a>");
            } else {
                for (int i = 0; i < NAV.length; i++) {
                    String label = I18n.t(lang, NAV[i][1]);
                    html.append("<a href=\"").append(NAV[i][0]).append('"');
                    if (title.startsWith(label)) {
                        html.append(" aria-current=\"page\"");
                    }
                    html.append('>').append(esc(label)).append("</a>");
                }
            }
            html.append("<form method=\"post\" action=\"/logout\"><button class=\"link\">").append(esc(I18n.t(lang, "Log out")))
                    .append(" <span class=\"who\">").append(esc(username)).append("</span></button></form></nav>");
        }
        html.append("</div>").append(MICRO).append("</header><main id=\"main\">");
        if (flash != null && !flash.isEmpty()) {
            html.append("<div class=\"flash\" role=\"status\">").append(nl2br(esc(flash))).append("</div>");
        }
        html.append(body).append("</main>").append(footer(lang, here)).append("</body></html>");
        return html.toString();
    }

    /** The login page shell: no menu, the body is the full-width note. */
    public static String landing(String lang, String here, String title, String body) {
        return head(lang, title) + "<body class=\"landing\"><a class=\"skip\" href=\"#main\">"
                + esc(I18n.t(lang, "Skip to content")) + "</a>"
                + "<main id=\"main\">" + body + "</main>" + footer(lang, here) + "</body></html>";
    }

    /** The footer: what BelanjaWise is, the language switcher, and the service worker that makes it installable. */
    private static String footer(String lang, String here) {
        StringBuilder f = new StringBuilder("<footer><div class=\"foot-in\"><span class=\"serial\">BW · 2026</span><span>")
                .append(esc(I18n.t(lang, "BelanjaWise: all your payment apps in one ledger. A student project for a Java "
                        + "hackathon."))).append("</span><nav class=\"langs\" aria-label=\"")
                .append(esc(I18n.t(lang, "Language"))).append("\">");
        for (int i = 0; i < I18n.LANGS.length; i++) {
            String code = I18n.LANGS[i];
            if (code.equals(lang)) {
                f.append("<strong aria-current=\"true\">").append(esc(I18n.NAMES[i])).append("</strong>");
            } else {
                f.append("<a lang=\"").append(I18n.htmlLang(code)).append("\" href=\"/lang?to=").append(code)
                        .append("&amp;back=").append(esc(urlEncode(here == null ? "/" : here))).append("\">")
                        .append(esc(I18n.NAMES[i])).append("</a>");
            }
        }
        return f.append("</nav></div></footer>")
                .append("<script>if('serviceWorker' in navigator){navigator.serviceWorker.register('/sw.js');}</script>")
                .toString();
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

    /**
     * The page styles: the "polymer note" look. A pale note ground, intaglio ink, one ink per payment app
     * (the colours of the ringgit notes), microprint rules and sharp corners. Mobile first, day and night.
     */
    private static final String CSS = """
            :root{color-scheme:light dark;
            --paper:#e6ece7;--note:#eef2ee;--sheet:#f8faf7;--field:#ffffff;
            --ink:#17202b;--ink-2:#34413b;--muted:#53605a;--rule:#c4cfc7;--rule-2:#9fb0a5;
            --serial:#b3262d;--link:#1f4f94;--focus:#2b5aa8;--on-ink:#f4f7f3;--ink-hover:#2c3c4f;
            --ink-tng:#2b5aa8;--ink-shopee:#c95a12;--ink-grab:#23824f;--ink-boost:#c8343a;--ink-mae:#1d7487;--ink-cimb:#7a3b2e;
            --good:#1d7a47;--bad:#b3262d;--bad-bg:#f7e3e2;--ok-bg:#e1efe6;--flash:#e3ece6;
            --r:6px;--wide:125%;
            --font:"Archivo",system-ui,-apple-system,"Segoe UI",Roboto,sans-serif}
            @media (prefers-color-scheme:dark){:root{
            --paper:#0b1015;--note:#0f151b;--sheet:#151d25;--field:#0f151b;
            --ink:#e9eee9;--ink-2:#c6cfc9;--muted:#9eaba4;--rule:#2a3540;--rule-2:#43525e;
            --serial:#ff8a8f;--link:#8cb4f0;--focus:#8cb4f0;--on-ink:#0f151b;--ink-hover:#cdd6cf;
            --ink-tng:#6e9de8;--ink-shopee:#f0934f;--ink-grab:#4fbf85;--ink-boost:#f06a6f;--ink-mae:#4cb3c6;--ink-cimb:#d08d77;
            --good:#5fcf8f;--bad:#ff8a8f;--bad-bg:#3a1d20;--ok-bg:#16302a;--flash:#17262a}}
            *{box-sizing:border-box}
            html{-webkit-text-size-adjust:100%}
            body{margin:0;background:var(--paper);color:var(--ink);font:400 16px/1.55 var(--font);
            font-variant-numeric:tabular-nums;caret-color:var(--focus);accent-color:var(--ink);
            scrollbar-color:var(--rule-2) var(--paper)}
            ::selection{background:var(--ink-tng);color:#fff}
            a{color:var(--link);text-underline-offset:3px;text-decoration-thickness:1px}
            a:hover{text-decoration-thickness:2px}
            :focus-visible{outline:2px solid var(--focus);outline-offset:2px}
            .skip{position:absolute;left:12px;top:-60px;z-index:10;background:var(--ink);color:var(--on-ink);padding:10px 14px;border-radius:var(--r)}
            .skip:focus{top:12px}
            .micro{font:600 7px/1 var(--font);letter-spacing:.22em;color:var(--rule-2);white-space:nowrap;overflow:hidden;
            user-select:none;padding:3px 0;border-top:1px solid var(--rule);border-bottom:1px solid var(--rule)}

            /* top bar */
            .top{background:var(--note)}
            .top-in{max-width:1120px;margin:0 auto;padding:10px 16px;display:flex;flex-wrap:wrap;gap:6px 20px;
            align-items:center;justify-content:space-between}
            .brand{display:inline-flex;align-items:center;gap:10px;color:var(--ink);text-decoration:none;min-height:44px}
            .brand span{font-weight:800;font-stretch:var(--wide);letter-spacing:.12em;text-transform:uppercase;font-size:15px}
            .mark-svg{width:30px;height:30px}
            .mark-svg polyline{fill:none;stroke:var(--ink-tng);stroke-width:14}
            .mark-svg .ring{fill:none;stroke:var(--ink);stroke-width:22}
            nav{display:flex;flex-wrap:wrap;gap:0 2px;align-items:center}
            nav a,nav .link{color:var(--ink-2);text-decoration:none;font-weight:600;font-size:15px;padding:10px 10px;
            min-height:44px;display:inline-flex;align-items:center;border-radius:var(--r)}
            nav a:hover,nav .link:hover{color:var(--ink);background:var(--sheet)}
            nav a[aria-current]{color:var(--ink);box-shadow:inset 0 -2px 0 var(--ink)}
            nav form{margin:0}
            .top .link{background:none;border:0;margin:0;font:inherit;font-weight:600;cursor:pointer}
            .who{color:var(--serial);font-weight:700;margin-left:4px}
            @media (max-width:720px){.top-in{padding:6px 12px 0}nav{flex-wrap:nowrap;overflow-x:auto;width:calc(100% + 24px);margin:0 -12px;
            padding:0 6px;scrollbar-width:none;-webkit-mask-image:linear-gradient(90deg,#000 88%,transparent)}
            nav::-webkit-scrollbar{display:none}nav a,nav .link{white-space:nowrap;padding:10px 9px}}

            /* page */
            main{max-width:1120px;margin:0 auto;padding:24px 16px 40px}
            footer{border-top:1px solid var(--rule);background:var(--note)}
            .foot-in{max-width:1120px;margin:0 auto;padding:18px 16px;display:flex;flex-wrap:wrap;gap:6px 18px;
            color:var(--muted);font-size:14px}
            .serial{color:var(--serial);font-weight:700;letter-spacing:.14em;font-stretch:var(--wide)}
            h1{font-size:30px;line-height:1.1;font-weight:800;font-stretch:var(--wide);letter-spacing:-.01em;margin:4px 0 20px;text-wrap:balance}
            h2{font-size:14px;line-height:1.3;font-weight:800;font-stretch:var(--wide);letter-spacing:.09em;text-transform:uppercase;
            margin:0 0 14px}
            h2 .muted{text-transform:none;letter-spacing:0;font-stretch:100%;font-weight:500;font-size:14px}
            p{margin:0 0 12px;max-width:72ch}
            .muted{color:var(--muted)}.small{font-size:14px}
            .big{font-size:30px;font-weight:800;font-stretch:var(--wide)}
            .card{background:var(--sheet);border:1px solid var(--rule);border-radius:var(--r);padding:20px;margin:0 0 20px}
            .card>:last-child{margin-bottom:0}
            .stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:12px}

            /* forms */
            label{display:block;margin:14px 0 6px;font-weight:600;font-size:15px}
            input,select,textarea{width:100%;min-height:46px;padding:10px 12px;border:1px solid var(--rule-2);border-radius:var(--r);
            background:var(--field);color:var(--ink);font:inherit}
            input:hover,select:hover,textarea:hover{border-color:var(--ink-2)}
            input:focus-visible,select:focus-visible,textarea:focus-visible{outline:2px solid var(--focus);outline-offset:1px;border-color:var(--focus)}
            input::placeholder,textarea::placeholder{color:var(--muted);opacity:1}
            textarea{min-height:150px;line-height:1.5}
            button,.button{display:inline-flex;align-items:center;justify-content:center;gap:8px;margin-top:16px;min-height:46px;
            padding:10px 18px;border:1px solid var(--ink);border-radius:var(--r);background:var(--ink);color:var(--on-ink);
            font:inherit;font-weight:700;cursor:pointer;text-decoration:none;
            transition:background-color .15s ease-out,transform .1s ease-out,box-shadow .15s ease-out}
            button:hover,.button:hover{background:var(--ink-hover);box-shadow:0 2px 6px rgba(23,32,43,.18)}
            button:active,.button:active{transform:translateY(1px);box-shadow:none}
            button:disabled{opacity:.5;cursor:not-allowed}
            .button.secondary,button.secondary{background:transparent;color:var(--ink);border:1.5px solid var(--ink)}
            .button.secondary:hover,button.secondary:hover{background:var(--note)}
            button.danger{background:transparent;color:var(--bad);border:1.5px solid var(--bad)}
            button.danger:hover{background:var(--bad-bg)}
            .actions{display:flex;flex-wrap:wrap;gap:10px}.actions .button,.actions button{margin-top:0}
            .row{display:grid;grid-template-columns:1fr 1fr;gap:14px}@media (max-width:520px){.row{grid-template-columns:1fr}}

            /* messages */
            .flash{background:var(--flash);border:1px solid var(--rule-2);border-radius:var(--r);padding:12px 16px;margin-bottom:20px}
            .warn{background:var(--bad-bg);color:var(--bad);border-radius:var(--r);padding:10px 14px;margin:10px 0;font-weight:500}

            /* lists */
            .bar-row{display:grid;grid-template-columns:minmax(110px,30%) 1fr auto;gap:10px;align-items:center;margin:8px 0}
            .bar{height:10px;background:var(--ink-tng);border-radius:2px;min-width:2px}
            pre{white-space:pre-wrap;word-break:break-word;font:14px/1.5 ui-monospace,Consolas,monospace;margin:0}
            .tx{border-top:1px solid var(--rule);padding:12px 0;display:grid;grid-template-columns:minmax(0,1fr) auto;gap:10px 20px;align-items:center}
            .tx:first-child{border-top:0}.tx-info>div:first-child{font-weight:600}
            .tx-actions{display:flex;flex-wrap:wrap;gap:8px;align-items:center;justify-content:flex-end}
            .tx form{display:flex;gap:8px;align-items:center;margin:0}
            .tx form select{width:auto;min-width:170px}.tx form button{margin-top:0;padding:8px 14px}
            @media (max-width:820px){.tx{grid-template-columns:1fr}.tx-actions{justify-content:flex-start}.tx form select{flex:1}}
            """;

    /**
     * Dashboard and chart styles. --c1..--c7 are the categorical slots (fixed order, one per expense
     * category), each a ringgit note ink, with lifted steps for the night surface.
     */
    private static final String CHART_CSS = """
            :root{--c1:var(--ink-boost);--c2:var(--ink-shopee);--c3:var(--ink-tng);--c4:var(--ink-mae);--c5:var(--ink-grab);
            --c6:var(--ink-cimb);--c7:#6b7a72;--mark:var(--ink-tng);--mark-soft:#a9bddb}
            @media (prefers-color-scheme:dark){:root{--c7:#93a39b;--mark-soft:#2c4466}}

            /* headline numbers: a ruled strip, like the billing block under the note */
            .tiles{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));margin:0 0 24px;
            border-top:2px solid var(--ink);border-bottom:1px solid var(--ink)}
            .tile{padding:16px 16px 14px;border-right:1px solid var(--rule)}
            .tile:last-child{border-right:0}
            .tile .k{color:var(--ink-2);font-size:13px;font-weight:700;letter-spacing:.06em;text-transform:uppercase}
            .tile .v{font-size:clamp(22px,2vw,28px);font-weight:800;font-stretch:112%;line-height:1.2;letter-spacing:-.015em;margin:6px 0 2px;white-space:nowrap}
            .tile .d{font-size:14px;color:var(--muted)}
            .up{color:var(--bad)}.down{color:var(--good)}
            @media (max-width:560px){.tiles{grid-template-columns:1fr 1fr}.tile{border-bottom:1px solid var(--rule)}
            .tile:nth-child(2n){border-right:0}.tile .v{font-size:20px;font-stretch:100%}.tile{padding:12px 10px}}

            .grid2{display:grid;grid-template-columns:1fr 1fr;gap:20px}@media (max-width:780px){.grid2{grid-template-columns:1fr}}
            .grid2>.card{margin:0}.section{margin-bottom:20px}
            svg.chart{width:100%;height:auto;display:block;overflow:visible}.chart-scroll{overflow-x:auto}
            @media (max-width:600px){svg.chart.daily{min-width:560px}svg.chart.weekly{min-width:480px}}
            svg .axis{stroke:var(--ink);stroke-width:1}svg .avg{stroke:var(--serial);stroke-width:1.2;stroke-dasharray:3 4}
            svg .mark{fill:var(--mark-soft);transition:fill .15s ease-out}svg .mark.ahead{fill:none;stroke:var(--mark-soft);stroke-width:1.5;stroke-dasharray:2 3}svg .mark.ahead:hover{fill:none}svg .mark.today{fill:var(--mark)}svg .mark:hover{fill:var(--mark)}
            svg .lbl{fill:var(--muted);font-size:11px;font-family:var(--font)}svg .lbl.strong{fill:var(--ink);font-weight:700}
            .donut-wrap{display:grid;grid-template-columns:minmax(150px,200px) 1fr;gap:20px;align-items:center}
            @media (max-width:480px){.donut-wrap{grid-template-columns:1fr}.donut{max-width:200px;margin:0 auto}}
            svg.donut{width:100%;height:auto}svg.donut .track{fill:none;stroke:var(--rule);stroke-width:22}
            svg.donut .seg{fill:none;stroke-width:22;transition:stroke-width .15s ease-out}svg.donut .seg:hover{stroke-width:28}
            svg.donut .donut-total{fill:var(--ink);font-size:17px;font-weight:800;font-family:var(--font)}
            table{width:100%;border-collapse:collapse;font-size:15px}
            th{text-align:left;color:var(--ink-2);font-weight:700;font-size:13px;letter-spacing:.05em;text-transform:uppercase;
            border-bottom:2px solid var(--ink)}
            th,td{padding:8px 6px;border-bottom:1px solid var(--rule)}.num{text-align:right;white-space:nowrap}
            .swatch{display:inline-block;width:10px;height:10px;border-radius:50%;margin-right:8px;vertical-align:middle}
            .hbar{margin:12px 0}.hbar-head{display:flex;justify-content:space-between;gap:8px;font-weight:600}
            .hbar-track{height:8px;background:var(--rule);border-radius:2px;margin-top:6px}
            .hbar-fill{height:8px;background:var(--mark);border-radius:2px}
            .insight{display:flex;gap:12px;padding:12px 0;border-top:1px solid var(--rule)}.insight:first-of-type{border-top:0}
            .tag{display:inline-block;font-size:12px;font-weight:800;letter-spacing:.04em;padding:3px 8px;border-radius:3px;
            white-space:nowrap;height:fit-content}
            .tag.bad{background:var(--bad-bg);color:var(--bad)}.tag.ok{background:var(--ok-bg);color:var(--good)}
            .tag.off{background:var(--rule);color:var(--ink-2)}.scroll{overflow-x:auto}
            .head-row{display:flex;flex-wrap:wrap;gap:12px 16px;align-items:flex-end;justify-content:space-between;margin-bottom:18px}
            .head-row h1{margin:0}.head-row .actions .button{margin-top:0}
            :root{--near:#8a5300;--near-bg:#fbefd5}@media (prefers-color-scheme:dark){:root{--near:#f2b84b;--near-bg:#3a2c10}}
            .tag.near{background:var(--near-bg);color:var(--near)}
            .hbar-fill.bud-ok{background:var(--mark)}.hbar-fill.bud-near{background:var(--near)}
            .hbar-fill.bud-over{background:var(--bad)}
            .tx-actions .button{margin-top:0;padding:8px 14px}
            .steps{padding-left:20px;margin:8px 0 0}.steps li{margin:4px 0}
            .langs{display:flex;gap:14px;margin-left:auto}.langs a{color:inherit}
            main{padding-bottom:max(16px,env(safe-area-inset-bottom))}
            """;

    /** The login page: the note face. */
    private static final String LANDING_CSS = """
            body.landing{background:var(--paper)}
            .note{position:relative;max-width:1360px;margin:16px auto 0;background:var(--note);border:1px solid var(--rule);
            border-radius:var(--r);overflow:hidden}
            .note>.micro{border:0;padding:8px 20px}
            .note-head{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:6px 28px 0}
            .note-head .tag-line{color:var(--muted);font-size:14px}
            .face{position:relative;display:grid;grid-template-columns:minmax(0,1.05fr) minmax(0,1fr) minmax(320px,360px);
            gap:24px;align-items:center;padding:16px 28px 24px;min-height:540px}
            .thread{position:absolute;top:0;bottom:0;left:40%;width:9px;opacity:.55;
            background:repeating-linear-gradient(180deg,var(--rule-2) 0 16px,transparent 16px 21px)}
            .value{position:relative;z-index:1}
            .value .rm{font-size:clamp(64px,7.4vw,108px);line-height:.9;font-weight:800;font-stretch:var(--wide);letter-spacing:-.03em}
            .value .rm small{font-size:.34em;vertical-align:.95em;margin-right:.12em;letter-spacing:0}
            .value .denom{display:block;margin-top:12px;color:var(--ink-2);font-weight:600;font-size:15px}
            .value h1{font-size:clamp(32px,3.3vw,46px);line-height:1.04;margin:26px 0 14px;max-width:13em}
            .value p{font-size:18px;color:var(--ink-2);max-width:34em}
            .art{position:relative;align-self:stretch;display:flex;align-items:center;justify-content:center;min-height:300px}
            svg.rosette{width:min(112%,540px);height:auto;overflow:visible;margin:0 -6%}
            svg.rosette polyline{fill:none;stroke:var(--strand);stroke-width:7;opacity:1;transition:stroke-width .2s ease-out,opacity .2s ease-out}
            svg.rosette .ring{fill:none;stroke:var(--ink);stroke-width:3}svg.rosette .ring.thin{stroke-width:2;stroke-dasharray:3 9}
            .serial-no{position:absolute;right:8px;bottom:8px;font-size:22px}
            .window{position:relative;z-index:1;background:color-mix(in srgb,var(--field) 62%,transparent);border:1px solid var(--rule-2);
            border-radius:var(--r);padding:26px;box-shadow:inset 0 0 0 6px color-mix(in srgb,var(--field) 45%,transparent),0 6px 24px rgba(23,32,43,.08);
            backdrop-filter:blur(2px)}
            .window h2{font-size:22px;letter-spacing:.02em;text-transform:none;margin:0 0 4px}
            .window form button{width:100%}
            .window details{margin-top:18px;border-top:1px solid var(--rule);padding-top:14px}
            .window summary{cursor:pointer;font-weight:700;min-height:44px;display:flex;align-items:center;gap:8px;list-style:none}
            .window summary::-webkit-details-marker{display:none}
            .window summary::after{content:"";width:8px;height:8px;border-right:2px solid currentColor;border-bottom:2px solid currentColor;
            transform:rotate(45deg) translateY(-2px);margin-left:auto;transition:transform .15s ease-out}
            .window details[open] summary::after{transform:rotate(225deg)}
            .window .hint{font-size:14px;color:var(--muted);margin:8px 0 0}
            .billing{display:grid;grid-template-columns:repeat(6,minmax(0,1fr)) minmax(0,1.6fr);margin:0 28px;
            border-top:2px solid var(--ink);border-bottom:1px solid var(--ink)}
            .billing>div{padding:14px 10px;border-right:1px solid var(--rule);display:flex;align-items:center;gap:8px;font-weight:700;font-size:15px}
            .billing>div:last-child{border-right:0;font-weight:500;color:var(--ink-2)}
            .billing i{width:12px;height:12px;border-radius:50%;flex:none;background:var(--ink)}
            .billing [data-s]{cursor:default;transition:background-color .15s ease-out}.billing [data-s]:hover{background:var(--sheet)}
            .note:has(.billing [data-s="0"]:hover) svg.rosette .strand:not(.s0) polyline{opacity:.12}
            .note:has(.billing [data-s="0"]:hover) svg.rosette .s0 polyline{stroke-width:9;opacity:1}
            .note:has(.billing [data-s="1"]:hover) svg.rosette .strand:not(.s1) polyline{opacity:.12}
            .note:has(.billing [data-s="1"]:hover) svg.rosette .s1 polyline{stroke-width:9;opacity:1}
            .note:has(.billing [data-s="2"]:hover) svg.rosette .strand:not(.s2) polyline{opacity:.12}
            .note:has(.billing [data-s="2"]:hover) svg.rosette .s2 polyline{stroke-width:9;opacity:1}
            .note:has(.billing [data-s="3"]:hover) svg.rosette .strand:not(.s3) polyline{opacity:.12}
            .note:has(.billing [data-s="3"]:hover) svg.rosette .s3 polyline{stroke-width:9;opacity:1}
            .note:has(.billing [data-s="4"]:hover) svg.rosette .strand:not(.s4) polyline{opacity:.12}
            .note:has(.billing [data-s="4"]:hover) svg.rosette .s4 polyline{stroke-width:9;opacity:1}
            .note:has(.billing [data-s="5"]:hover) svg.rosette .strand:not(.s5) polyline{opacity:.12}
            .note:has(.billing [data-s="5"]:hover) svg.rosette .s5 polyline{stroke-width:9;opacity:1}
            .notice{margin:14px 28px 0;color:var(--ink-2);font-size:14px}
            .notice strong{color:var(--ink)}
            .note>.micro:last-child{margin-top:18px}
            .how{max-width:1360px;margin:0 auto;padding:56px 28px 64px;display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:0}
            .how h2{grid-column:1/-1;font-size:clamp(24px,2.4vw,32px);letter-spacing:-.01em;text-transform:none;margin:0 0 28px}
            .how article{padding:0 24px 0 0;margin-right:24px;border-right:1px solid var(--rule)}
            .how article:last-child{border-right:0;margin-right:0}
            .how h3{font-size:18px;font-weight:800;font-stretch:var(--wide);margin:14px 0 8px}
            .how p{color:var(--ink-2)}
            .slip{background:var(--sheet);border:1px solid var(--rule);border-radius:var(--r);padding:12px 14px;font-size:14px;line-height:1.5}
            .slip b{color:var(--serial);font-weight:700}
            .chain{display:flex;flex-wrap:wrap;gap:6px;font-size:14px;font-weight:700}
            .chain span{border:1px solid var(--rule-2);border-radius:3px;padding:4px 8px;background:var(--sheet)}
            .mini{display:grid;gap:6px;font-size:14px}
            .mini div{display:grid;grid-template-columns:110px 1fr auto;gap:8px;align-items:center}
            .mini i{height:8px;border-radius:2px;display:block}
            @media (prefers-reduced-motion:no-preference){
            svg.rosette.draw polyline{stroke-dasharray:1;stroke-dashoffset:1;animation:draw 1.8s cubic-bezier(.16,1,.3,1) forwards}
            svg.rosette.draw .s1 polyline{animation-delay:.12s}svg.rosette.draw .s2 polyline{animation-delay:.24s}
            svg.rosette.draw .s3 polyline{animation-delay:.36s}svg.rosette.draw .s4 polyline{animation-delay:.48s}
            svg.rosette.draw .s5 polyline{animation-delay:.6s}
            @keyframes draw{to{stroke-dashoffset:0}}}
            @media (max-width:1100px){.face{grid-template-columns:minmax(0,1fr) minmax(300px,360px)}
            .art{grid-column:1/-1;grid-row:2;min-height:0}svg.rosette{width:min(70%,420px)}.thread{left:62%}
            .billing{grid-template-columns:repeat(3,minmax(0,1fr))}.billing>div:last-child{grid-column:1/-1;border-top:1px solid var(--rule)}
            .billing>div:nth-child(3n){border-right:0}.billing>div:nth-child(-n+3){border-bottom:1px solid var(--rule)}}
            @media (max-width:720px){.note{margin:0;border-radius:0;border-left:0;border-right:0}
            .note-head{padding:4px 16px 0}.note-head .tag-line{display:none}
            .face{grid-template-columns:1fr;padding:12px 16px 20px;gap:20px;min-height:0}.thread{display:none}
            .window{order:2}.art{order:3;grid-row:auto}svg.rosette{width:min(64%,250px);margin:0}
            .value h1{margin-top:20px}.value p{font-size:17px}
            .billing{margin:0 16px;grid-template-columns:1fr 1fr}.billing>div:nth-child(3n){border-right:1px solid var(--rule)}
            .billing>div:nth-child(2n){border-right:0}.billing>div{border-bottom:1px solid var(--rule)}
            .notice{margin:14px 16px 0}
            .how{grid-template-columns:1fr;padding:40px 16px 48px}.how article{border-right:0;margin:0 0 28px;padding:0}}
            """;
}
