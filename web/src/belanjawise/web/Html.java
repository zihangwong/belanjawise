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

    /** The head: meta tags, the theme colours, the installable-app links, the Inter and Manrope fonts and the styles. */
    private static String head(String lang, String title) {
        return "<!doctype html><html lang=\"" + I18n.htmlLang(lang) + "\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">"
                + "<meta name=\"color-scheme\" content=\"light dark\">"
                + "<meta name=\"description\" content=\"BelanjaWise puts your Touch 'n Go, ShopeePay, GrabPay, Boost and bank "
                + "payments in one ledger and sorts every payment into a category.\">"
                + "<meta name=\"theme-color\" content=\"#F2F1EE\" media=\"(prefers-color-scheme: light)\" data-color=\"#F2F1EE\" "
                + "data-media=\"(prefers-color-scheme: light)\">"
                + "<meta name=\"theme-color\" content=\"#0A0A0A\" media=\"(prefers-color-scheme: dark)\" data-color=\"#0A0A0A\" "
                + "data-media=\"(prefers-color-scheme: dark)\">"
                + Ui.HEAD_SCRIPT
                + "<title>" + esc(title) + " - BelanjaWise</title>"
                + "<link rel=\"manifest\" href=\"/manifest.webmanifest\">"
                + "<link rel=\"icon\" href=\"/icon-192.png\" type=\"image/png\">"
                + "<link rel=\"apple-touch-icon\" href=\"/apple-touch-icon.png\">"
                + "<meta name=\"apple-mobile-web-app-capable\" content=\"yes\">"
                + "<meta name=\"apple-mobile-web-app-title\" content=\"BelanjaWise\">"
                + "<link rel=\"preconnect\" href=\"https://fonts.googleapis.com\">"
                + "<link rel=\"preconnect\" href=\"https://fonts.gstatic.com\" crossorigin>"
                + "<link rel=\"stylesheet\" href=\"https://fonts.googleapis.com/css2?family=Inter:wght@300..700&family=Manrope:wght@200..700&display=swap\">"
                + STYLE;
    }

    /**
     * All the page CSS in one style element. Joined at run time: as one compile-time constant it would
     * pass the class file's 64 KB limit for a single string.
     */
    private static final String STYLE = String.join("", "<style>", Ui.CSS, Charts.CSS, Viz.CSS, Cards.CSS, HomeCards.CSS,
            ActivityView.CSS, MoneyView.CSS, PlanningView.CSS, InsightsView.CSS, PrivacyView.CSS, Logos.CSS, Skin.CSS, "</style></head>");

    /**
     * A whole page, in the user's language: the side bar (wide screens) or top bar and bottom tabs
     * (phones), the page and a toast for a one-time message.
     *
     * @param lang     I18n language code
     * @param here     this page's path and query, so the language links come back to it
     * @param username the logged-in user, or null when nobody is logged in
     * @param isAdmin  shows the admin link instead of the member sections
     * @param inApp    whether the page is inside the Android app
     * @param flash    a one-time message, or null
     */
    public static String page(String lang, String here, String title, String username, boolean isAdmin, boolean inApp, String flash,
                              String body) {
        StringBuilder html = new StringBuilder(head(lang, title));
        html.append(inApp ? "<body class=\"app\">" : "<body>").append(Ui.SPRITE)
                .append("<a class=\"skip\" href=\"#main\">").append(esc(I18n.t(lang, "Skip to content"))).append("</a>");
        if (username != null) {
            html.append("<div class=\"shell\">").append(Ui.side(lang, here, username, isAdmin)).append("<div class=\"frame\">")
                    .append(Ui.bar(lang, here, username, isAdmin));
        } else {
            html.append("<div class=\"shell solo\"><div class=\"frame\"><header class=\"bar\">").append(Ui.brand())
                    .append("</header>");
        }
        html.append("<main id=\"main\">").append(body).append("</main>").append(footer(lang, here, inApp)).append("</div></div>");
        if (username != null && !isAdmin) {
            html.append(Ui.tabs(lang, here));
        }
        if (flash != null && !flash.isEmpty()) {
            html.append(toast(lang, flash));
        }
        html.append("<script>").append(Ui.SCRIPT).append("</script></body></html>");
        return html.toString();
    }

    /** A one-time message after an action, as a toast that hides itself (it stays without the script). */
    static String toast(String lang, String flash) {
        return "<div class=\"toast\" role=\"status\">" + Ui.icon("check") + "<div>" + nl2br(esc(flash)) + "</div>"
                + "<button type=\"button\" aria-label=\"" + esc(I18n.t(lang, "Close")) + "\">" + Ui.icon("x") + "</button></div>";
    }

    /**
     * The login page shell, in the browser and in the Android app: the brand and the theme switch at
     * the top, no sections.
     */
    public static String landing(String lang, String here, String title, String body, boolean inApp) {
        return head(lang, title) + "<body class=\"auth" + (inApp ? " app" : "") + "\">" + Ui.SPRITE
                + "<a class=\"skip\" href=\"#main\">" + esc(I18n.t(lang, "Skip to content")) + "</a>"
                + "<header class=\"auth-top\">" + Ui.brand() + Ui.themeSwitch(lang) + "</header>"
                + "<main id=\"main\" class=\"auth-main\">" + body + "</main>" + footer(lang, here, inApp)
                + "<script>" + Ui.SCRIPT + "</script></body></html>";
    }

    /**
     * The footer: what BelanjaWise is, the language switcher, and the service worker that makes the website
     * installable. Inside the Android app there is no service worker, and an old one is removed: the
     * WebView sends a service worker's requests without the app's user agent, so pages fetched through
     * it would come back with the website's look instead of the app's.
     */
    private static String footer(String lang, String here, boolean inApp) {
        StringBuilder f = new StringBuilder("<footer class=\"foot\"><span>")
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
        return f.append("</nav></footer>")
                .append(inApp
                        ? "<script>if('serviceWorker' in navigator){navigator.serviceWorker.getRegistrations()"
                                + ".then(function(r){r.forEach(function(w){w.unregister()})});}</script>"
                        : "<script>if('serviceWorker' in navigator){navigator.serviceWorker.register('/sw.js');}</script>")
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

    /** The note ink (a CSS variable) a payment app is printed in. */
    public static String appInk(String app) {
        if (PaymentApp.TNG.equals(app)) {
            return "var(--ink-tng)";
        } else if (PaymentApp.SHOPEEPAY.equals(app)) {
            return "var(--ink-shopee)";
        } else if (PaymentApp.GRABPAY.equals(app)) {
            return "var(--ink-grab)";
        } else if (PaymentApp.BOOST.equals(app)) {
            return "var(--ink-boost)";
        } else if (PaymentApp.MAE.equals(app)) {
            return "var(--ink-mae)";
        } else if (PaymentApp.CIMB.equals(app)) {
            return "var(--ink-cimb)";
        }
        return "var(--c7)";
    }

    /** A hidden form field. */
    public static String hidden(String name, String value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + esc(value) + "\">";
    }
}
