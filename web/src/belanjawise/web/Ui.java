package belanjawise.web;

import belanjawise.Category;

/**
 * The BelanjaWise design system, used by every page in the browser and inside the Android app: the
 * tokens (type, spacing, radius, colour), a light and a dark theme that are each chosen rather than
 * one inverted from the other, the shared parts (cards on a bento grid, chips, buttons, lists, sheets,
 * menus, toasts, skeletons, empty states), the app shell (a side bar on wide screens, bottom tabs on
 * phones, the avatar menu with Settings) and the small script that drives them.
 *
 * Colours: near-black and warm paper grounds, white and graphite tiles, orange-red #F2441C as the one accent
 * (the Safe to spend hero), yellow #FFD12A beside it, green only for money that is left or coming in. The theme follows the device until the user picks one in the avatar menu; the choice
 * is kept in the bw_theme cookie and applied by HEAD_SCRIPT before the page is drawn.
 */
final class Ui {

    private Ui() {
    }

    /** The five main sections: path, label, icon. Settings lives in the avatar menu. */
    static final String[][] NAV = {
        {"/home", "Home", "home"}, {"/money", "Money", "wallet"}, {"/transactions", "Activity", "list"},
        {"/insights", "Insights", "chart"}, {"/planning", "Plan", "target"}
    };

    /** The index in NAV of the section a path belongs to, or -1 (Settings, Admin). */
    static int section(String here) {
        String path = here == null ? "/" : here.replaceFirst("[?#].*$", "");
        if (path.equals("/") || path.equals("/home")) {
            return 0;
        } else if (path.startsWith("/money")) {
            return 1;
        } else if (path.startsWith("/transactions") || path.equals("/add") || path.equals("/share")) {
            return 2;
        } else if (path.startsWith("/insights") || path.equals("/report") || path.equals("/advice")) {
            return 3;
        } else if (path.startsWith("/planning") || path.equals("/subscriptions")) {
            return 4;
        }
        return -1;
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    // ----- icons and brand -----

    /** Lucide icons (ISC licence), drawn with the current text colour. */
    static final String SPRITE = "<svg width=\"0\" height=\"0\" style=\"position:absolute\" aria-hidden=\"true\" focusable=\"false\">"
            + "<symbol id=\"i-home\" viewBox=\"0 0 24 24\"><path d=\"M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8\"/><path d=\"M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z\"/></symbol>"
            + "<symbol id=\"i-wallet\" viewBox=\"0 0 24 24\"><path d=\"M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1\"/><path d=\"M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4\"/></symbol>"
            + "<symbol id=\"i-list\" viewBox=\"0 0 24 24\"><path d=\"M3 12h.01\"/><path d=\"M3 18h.01\"/><path d=\"M3 6h.01\"/><path d=\"M8 12h13\"/><path d=\"M8 18h13\"/><path d=\"M8 6h13\"/></symbol>"
            + "<symbol id=\"i-chart\" viewBox=\"0 0 24 24\"><path d=\"M3 3v16a2 2 0 0 0 2 2h16\"/><path d=\"M18 17V9\"/><path d=\"M13 17V5\"/><path d=\"M8 17v-3\"/></symbol>"
            + "<symbol id=\"i-target\" viewBox=\"0 0 24 24\"><circle cx=\"12\" cy=\"12\" r=\"10\"/><circle cx=\"12\" cy=\"12\" r=\"6\"/><circle cx=\"12\" cy=\"12\" r=\"2\"/></symbol>"
            + "<symbol id=\"i-plus\" viewBox=\"0 0 24 24\"><path d=\"M5 12h14\"/><path d=\"M12 5v14\"/></symbol>"
            + "<symbol id=\"i-search\" viewBox=\"0 0 24 24\"><circle cx=\"11\" cy=\"11\" r=\"8\"/><path d=\"m21 21-4.3-4.3\"/></symbol>"
            + "<symbol id=\"i-settings\" viewBox=\"0 0 24 24\"><path d=\"M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/></symbol>"
            + "<symbol id=\"i-sun\" viewBox=\"0 0 24 24\"><circle cx=\"12\" cy=\"12\" r=\"4\"/><path d=\"M12 2v2\"/><path d=\"M12 20v2\"/><path d=\"m4.93 4.93 1.41 1.41\"/><path d=\"m17.66 17.66 1.41 1.41\"/><path d=\"M2 12h2\"/><path d=\"M20 12h2\"/><path d=\"m6.34 17.66-1.41 1.41\"/><path d=\"m19.07 4.93-1.41 1.41\"/></symbol>"
            + "<symbol id=\"i-moon\" viewBox=\"0 0 24 24\"><path d=\"M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z\"/></symbol>"
            + "<symbol id=\"i-monitor\" viewBox=\"0 0 24 24\"><rect width=\"20\" height=\"14\" x=\"2\" y=\"3\" rx=\"2\"/><path d=\"M8 21h8\"/><path d=\"M12 17v4\"/></symbol>"
            + "<symbol id=\"i-logout\" viewBox=\"0 0 24 24\"><path d=\"M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4\"/><path d=\"m16 17 5-5-5-5\"/><path d=\"M21 12H9\"/></symbol>"
            + "<symbol id=\"i-left\" viewBox=\"0 0 24 24\"><path d=\"m15 18-6-6 6-6\"/></symbol>"
            + "<symbol id=\"i-right\" viewBox=\"0 0 24 24\"><path d=\"m9 18 6-6-6-6\"/></symbol>"
            + "<symbol id=\"i-down\" viewBox=\"0 0 24 24\"><path d=\"m6 9 6 6 6-6\"/></symbol>"
            + "<symbol id=\"i-more\" viewBox=\"0 0 24 24\"><circle cx=\"12\" cy=\"12\" r=\"1\"/><circle cx=\"19\" cy=\"12\" r=\"1\"/><circle cx=\"5\" cy=\"12\" r=\"1\"/></symbol>"
            + "<symbol id=\"i-x\" viewBox=\"0 0 24 24\"><path d=\"M18 6 6 18\"/><path d=\"m6 6 12 12\"/></symbol>"
            + "<symbol id=\"i-download\" viewBox=\"0 0 24 24\"><path d=\"M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4\"/><path d=\"m7 10 5 5 5-5\"/><path d=\"M12 15V3\"/></symbol>"
            + "<symbol id=\"i-sparkle\" viewBox=\"0 0 24 24\"><path d=\"M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z\"/><path d=\"M19 15v4\"/><path d=\"M17 17h4\"/></symbol>"
            + "<symbol id=\"i-repeat\" viewBox=\"0 0 24 24\"><path d=\"m17 2 4 4-4 4\"/><path d=\"M3 11v-1a4 4 0 0 1 4-4h14\"/><path d=\"m7 22-4-4 4-4\"/><path d=\"M21 13v1a4 4 0 0 1-4 4H3\"/></symbol>"
            + "<symbol id=\"i-alert\" viewBox=\"0 0 24 24\"><path d=\"m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3\"/><path d=\"M12 9v4\"/><path d=\"M12 17h.01\"/></symbol>"
            + "<symbol id=\"i-check\" viewBox=\"0 0 24 24\"><path d=\"M20 6 9 17l-5-5\"/></symbol>"
            + "<symbol id=\"i-swap\" viewBox=\"0 0 24 24\"><path d=\"M8 3 4 7l4 4\"/><path d=\"M4 7h16\"/><path d=\"m16 21 4-4-4-4\"/><path d=\"M20 17H4\"/></symbol>"
            + "<symbol id=\"i-import\" viewBox=\"0 0 24 24\"><rect width=\"8\" height=\"4\" x=\"8\" y=\"2\" rx=\"1\"/><path d=\"M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2\"/><path d=\"M12 11v6\"/><path d=\"m9 14 3 3 3-3\"/></symbol>"
            + "<symbol id=\"i-pencil\" viewBox=\"0 0 24 24\"><path d=\"M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z\"/><path d=\"m15 5 4 4\"/></symbol>"
            + "<symbol id=\"i-trash\" viewBox=\"0 0 24 24\"><path d=\"M3 6h18\"/><path d=\"M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6\"/><path d=\"M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2\"/></symbol>"
            + "<symbol id=\"i-info\" viewBox=\"0 0 24 24\"><circle cx=\"12\" cy=\"12\" r=\"10\"/><path d=\"M12 16v-4\"/><path d=\"M12 8h.01\"/></symbol>"
            + "<symbol id=\"i-calendar\" viewBox=\"0 0 24 24\"><path d=\"M8 2v4\"/><path d=\"M16 2v4\"/><rect width=\"18\" height=\"18\" x=\"3\" y=\"4\" rx=\"2\"/><path d=\"M3 10h18\"/></symbol>"
            + "<symbol id=\"i-shield\" viewBox=\"0 0 24 24\"><path d=\"M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z\"/></symbol>"
            + "<symbol id=\"i-globe\" viewBox=\"0 0 24 24\"><circle cx=\"12\" cy=\"12\" r=\"10\"/><path d=\"M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20\"/><path d=\"M2 12h20\"/></symbol>"
            + "<symbol id=\"i-file\" viewBox=\"0 0 24 24\"><path d=\"M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z\"/><path d=\"M14 2v4a2 2 0 0 0 2 2h4\"/><path d=\"M16 13H8\"/><path d=\"M16 17H8\"/><path d=\"M10 9H8\"/></symbol>"
            + "<symbol id=\"i-trend\" viewBox=\"0 0 24 24\"><path d=\"m22 7-8.5 8.5-5-5L2 17\"/><path d=\"M16 7h6v6\"/></symbol>"
            + "<symbol id=\"i-phone\" viewBox=\"0 0 24 24\"><rect width=\"14\" height=\"20\" x=\"5\" y=\"2\" rx=\"2\"/><path d=\"M12 18h.01\"/></symbol>"
            + "<symbol id=\"i-lock\" viewBox=\"0 0 24 24\"><rect width=\"18\" height=\"11\" x=\"3\" y=\"11\" rx=\"2\"/><path d=\"M7 11V7a5 5 0 0 1 10 0v4\"/></symbol>"
            + "<symbol id=\"i-gauge\" viewBox=\"0 0 24 24\"><path d=\"m12 14 4-4\"/><path d=\"M3.34 19a10 10 0 1 1 17.32 0\"/></symbol>"
            + "<symbol id=\"i-bell\" viewBox=\"0 0 24 24\"><path d=\"M10.268 21a2 2 0 0 0 3.464 0\"/><path d=\"M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326\"/></symbol>"
            + "</svg>";

    /** One icon from the sprite. */
    static String icon(String name) {
        return "<svg class=\"gi\" aria-hidden=\"true\" focusable=\"false\"><use href=\"#i-" + name + "\"/></svg>";
    }

    /** The BelanjaWise mark: a white "b" (a stem and a ring) on an orange-red tile. */
    static String mark() {
        return "<svg class=\"bw-mark\" viewBox=\"0 0 40 40\" aria-hidden=\"true\" focusable=\"false\"><rect class=\"m-bg\" width=\"40\" "
                + "height=\"40\" rx=\"12\"/><rect class=\"m-bar\" x=\"11\" y=\"8\" width=\"5\" height=\"24\" rx=\"2.5\"/>"
                + "<circle class=\"m-ring\" cx=\"23\" cy=\"24\" r=\"8\"/></svg>";
    }

    /** The mark and the word mark, linking home. */
    static String brand() {
        return "<a class=\"brand\" href=\"/\">" + mark() + "<span>BelanjaWise</span></a>";
    }

    // ----- shell -----

    /** The side bar on wide screens: brand, the five sections and the avatar menu. */
    static String side(String lang, String here, String username, boolean isAdmin) {
        StringBuilder b = new StringBuilder("<aside class=\"side\">").append(brand()).append("<nav aria-label=\"")
                .append(esc(t(lang, "Main"))).append("\">");
        if (isAdmin) {
            b.append("<a href=\"/admin\" aria-current=\"page\">").append(icon("shield")).append("<span>")
                    .append(esc(t(lang, "Admin"))).append("</span></a>");
        } else {
            int on = section(here);
            for (int i = 0; i < NAV.length; i++) {
                b.append("<a href=\"").append(NAV[i][0]).append('"').append(i == on ? " aria-current=\"page\"" : "").append('>')
                        .append(icon(NAV[i][2])).append("<span>").append(esc(t(lang, NAV[i][1]))).append("</span></a>");
            }
        }
        return b.append("</nav><div class=\"side-foot\">").append(themeToggle(lang)).append(menu(lang, here, username, isAdmin, "s")).append("</div></aside>")
                .toString();
    }

    /** The top bar on phones: brand and the avatar. */
    static String bar(String lang, String here, String username, boolean isAdmin) {
        return "<header class=\"bar\">" + brand() + "<div class=\"bar-r\">" + themeToggle(lang) + menu(lang, here, username, isAdmin, "b")
                + "</div></header>";
    }

    /** The bottom tabs on phones. */
    static String tabs(String lang, String here) {
        StringBuilder b = new StringBuilder("<nav class=\"tabbar\" aria-label=\"").append(esc(t(lang, "Main"))).append("\">");
        int on = section(here);
        for (int i = 0; i < NAV.length; i++) {
            b.append("<a href=\"").append(NAV[i][0]).append('"').append(i == on ? " aria-current=\"page\"" : "").append('>')
                    .append("<span class=\"tab-ic\">").append(icon(NAV[i][2])).append("</span><span>")
                    .append(esc(t(lang, NAV[i][1]))).append("</span></a>");
        }
        return b.append("</nav>").toString();
    }

    /**
     * The avatar menu: Settings, privacy, the theme, the language and logging out. A details element,
     * so it opens without the script; on phones it rises as a sheet.
     *
     * @param where a short id prefix, so the side-bar copy and the top-bar copy differ
     */
    static String menu(String lang, String here, String username, boolean isAdmin, String where) {
        String initial = username == null || username.isEmpty() ? "?" : username.substring(0, 1);
        StringBuilder b = new StringBuilder("<details class=\"menu\"><summary aria-label=\"")
                .append(esc(t(lang, "Account menu"))).append("\"><span class=\"ava\" aria-hidden=\"true\">").append(esc(initial))
                .append("</span><span class=\"menu-who\"><b>").append(esc(username)).append("</b><span>")
                .append(esc(t(lang, "Settings and theme"))).append("</span></span>").append(icon("more")).append("</summary>")
                .append("<div class=\"pop\" role=\"menu\"><div class=\"pop-head\"><span class=\"ava\" aria-hidden=\"true\">")
                .append(esc(initial)).append("</span><div><b>").append(esc(username)).append("</b><span>")
                .append(esc(t(lang, isAdmin ? "Admin" : "Signed in"))).append("</span></div></div>");
        if (!isAdmin) {
            b.append("<a class=\"mi\" role=\"menuitem\" href=\"/settings\">").append(icon("settings")).append(esc(t(lang, "Settings")))
                    .append("</a><a class=\"mi\" role=\"menuitem\" href=\"/settings#privacy\">").append(icon("shield"))
                    .append(esc(t(lang, "Your data and privacy"))).append("</a>");
        }
        b.append("<p class=\"pop-k\">").append(esc(t(lang, "Appearance"))).append("</p>").append(themeSwitch(lang))
                .append("<p class=\"pop-k\">").append(esc(t(lang, "Language"))).append("</p>").append(langSwitch(lang, here))
                .append("<hr><form method=\"post\" action=\"/logout\"><button class=\"mi\" role=\"menuitem\">").append(icon("logout"))
                .append(esc(t(lang, "Log out"))).append("</button></form></div></details>");
        return b.toString();
    }

    /** A small light/dark switch for a corner of the bar (a moon on light pages, a sun on dark ones). */
    static String themeToggle(String lang) {
        return "<button type=\"button\" class=\"icon-btn theme-tg\" data-theme-toggle aria-label=\"" + esc(t(lang, "Appearance"))
                + "\">" + icon("moon") + icon("sun") + "</button>";
    }

    /** System, light or dark: three buttons the script answers (without it the device's theme is used). */
    static String themeSwitch(String lang) {
        return "<div class=\"seg\" role=\"group\" aria-label=\"" + esc(t(lang, "Appearance")) + "\">"
                + "<button type=\"button\" data-theme-set=\"system\" aria-pressed=\"true\">" + icon("monitor") + "<span class=\"seg-l\">"
                + esc(t(lang, "Auto")) + "</span></button><button type=\"button\" data-theme-set=\"light\" aria-pressed=\"false\">"
                + icon("sun") + "<span class=\"seg-l\">" + esc(t(lang, "Light")) + "</span></button><button type=\"button\" "
                + "data-theme-set=\"dark\" aria-pressed=\"false\">" + icon("moon") + "<span class=\"seg-l\">" + esc(t(lang, "Dark"))
                + "</span></button></div>";
    }

    /** The three languages as a segmented row of links back to this page. */
    static String langSwitch(String lang, String here) {
        StringBuilder b = new StringBuilder("<div class=\"seg\" role=\"group\" aria-label=\"").append(esc(t(lang, "Language")))
                .append("\">");
        for (int i = 0; i < I18n.LANGS.length; i++) {
            String code = I18n.LANGS[i];
            b.append("<a lang=\"").append(I18n.htmlLang(code)).append("\" href=\"/lang?to=").append(code).append("&amp;back=")
                    .append(esc(Html.urlEncode(here == null ? "/" : here))).append('"')
                    .append(code.equals(lang) ? " aria-current=\"true\"" : "").append('>').append(esc(I18n.NAMES[i])).append("</a>");
        }
        return b.append("</div>").toString();
    }

    // ----- parts -----

    /**
     * A page header: a small line above the title, the title and the page's actions on the right.
     * eyebrowHtml and titleHtml must already be escaped; actionsHtml may be empty.
     */
    static String pageHead(String eyebrowHtml, String titleHtml, String actionsHtml) {
        return "<header class=\"ph\"><div class=\"ph-t\">" + (eyebrowHtml == null || eyebrowHtml.isEmpty() ? ""
                : "<p class=\"ph-k\">" + eyebrowHtml + "</p>") + "<h1>" + titleHtml + "</h1></div>"
                + (actionsHtml == null || actionsHtml.isEmpty() ? "" : "<div class=\"ph-a\">" + actionsHtml + "</div>") + "</header>";
    }

    /** A status chip: kind is ok, warn, risk, est or "" (neutral). The label is escaped here. */
    static String chip(String kind, String label) {
        return "<span class=\"chip" + (kind == null || kind.isEmpty() ? "" : " " + kind) + "\">" + esc(label) + "</span>";
    }

    /** An empty state: an icon, one line in bold, one short sentence and an optional action (HTML). */
    static String empty(String iconName, String title, String text, String actionHtml) {
        return "<div class=\"empty\"><span class=\"empty-ic\">" + icon(iconName) + "</span><b>" + esc(title) + "</b>"
                + (text == null || text.isEmpty() ? "" : "<p>" + esc(text) + "</p>")
                + (actionHtml == null || actionHtml.isEmpty() ? "" : "<div class=\"actions\">" + actionHtml + "</div>") + "</div>";
    }

    /** A bottom sheet on phones and a dialog on wide screens; buttons with data-sheet="id" open it. */
    static String sheet(String lang, String id, String title, String bodyHtml) {
        return "<dialog class=\"sheet\" id=\"" + id + "\" aria-labelledby=\"" + id + "-h\"><div class=\"sheet-in\">"
                + "<div class=\"sheet-head\"><h2 id=\"" + id + "-h\">" + esc(title) + "</h2><form method=\"dialog\">"
                + "<button class=\"icon-btn\" aria-label=\"" + esc(t(lang, "Close")) + "\">" + icon("x") + "</button></form></div>"
                + bodyHtml + "</div></dialog>";
    }

    /**
     * The forms for a payment typed by hand (cash, or one whose notification never came) and for money
     * received. prefix keeps the field ids unique when the forms appear twice.
     */
    static String manualForms(String lang, String prefix, String today) {
        String p = prefix;
        return "<form method=\"post\" action=\"/expense\" class=\"form-grid\">"
                + "<label for=\"" + p + "d\">" + esc(t(lang, "Merchant or description")) + "</label>"
                + "<input id=\"" + p + "d\" name=\"description\" required placeholder=\"" + esc(t(lang, "e.g. Restoran Ali Maju")) + "\">"
                + "<div class=\"row\"><div><label for=\"" + p + "a\">" + esc(t(lang, "Amount (RM)")) + "</label>"
                + "<input id=\"" + p + "a\" name=\"amount\" inputmode=\"decimal\" required placeholder=\"12.50\"></div>"
                + "<div><label for=\"" + p + "dt\">" + esc(t(lang, "Date")) + "</label>"
                + "<input id=\"" + p + "dt\" name=\"date\" type=\"date\" value=\"" + today + "\"></div></div>"
                + "<label for=\"" + p + "s\">" + esc(t(lang, "Paid with")) + "</label>"
                + Html.appSelect("source", null).replace("<select ", "<select id=\"" + p + "s\" ")
                + "<button>" + esc(t(lang, "Add expense")) + "</button></form>"
                + "<details class=\"disclose\"><summary>" + esc(t(lang, "Money received")) + "</summary>"
                + "<form method=\"post\" action=\"/income\" class=\"form-grid\">"
                + "<label for=\"" + p + "id\">" + esc(t(lang, "Description")) + "</label>"
                + "<input id=\"" + p + "id\" name=\"description\" required placeholder=\"" + esc(t(lang, "e.g. Part-time job")) + "\">"
                + "<div class=\"row\"><div><label for=\"" + p + "ia\">" + esc(t(lang, "Amount (RM)")) + "</label>"
                + "<input id=\"" + p + "ia\" name=\"amount\" inputmode=\"decimal\" required></div>"
                + "<div><label for=\"" + p + "ic\">" + esc(t(lang, "Category")) + "</label>"
                + Html.categorySelect(lang, "category", Category.INCOME, Category.OTHER_INCOME)
                        .replace("<select ", "<select id=\"" + p + "ic\" ")
                + "</div></div><input type=\"hidden\" name=\"date\" value=\"" + today + "\">"
                + "<button class=\"secondary\">" + esc(t(lang, "Add income")) + "</button></form></details>";
    }

    /** The "Add" sheet with the hand-typed forms and a link to importing notifications. */
    static String addSheet(String lang, String today) {
        return sheet(lang, "add-sheet", t(lang, "Add a cash or missed payment"), "<p class=\"muted small\">"
                + esc(t(lang, "Payments from your apps are saved from their notifications. Use this only for cash, or a payment "
                + "whose notification never came.")) + "</p>" + manualForms(lang, "sh-", today)
                + "<p class=\"sheet-foot\"><a href=\"/add#paste\">" + icon("import") + esc(t(lang, "Paste notifications"))
                + "</a></p>");
    }

    /** Previous and next month around the month's name, for pages that show one month (path gets ?month=). */
    static String monthNav(String lang, String path, String month) {
        java.time.YearMonth ym = java.time.YearMonth.parse(month);
        String prev = ym.minusMonths(1).toString();
        String next = ym.plusMonths(1).toString();
        return "<nav class=\"month-nav\" aria-label=\"" + esc(t(lang, "Month")) + "\"><a href=\"" + path + "?month=" + prev
                + "\" aria-label=\"" + esc(I18n.monthName(lang, prev)) + "\">" + icon("left") + "</a><b>"
                + esc(I18n.monthName(lang, month)) + "</b><a href=\"" + path + "?month=" + next + "\" aria-label=\""
                + esc(I18n.monthName(lang, next)) + "\">" + icon("right") + "</a></nav>";
    }

    /** The button that opens the Add sheet (a link to the Add page without the script). */
    static String addButton(String lang) {
        return "<a class=\"button\" href=\"/add#manual\" data-sheet=\"add-sheet\">" + icon("plus") + "<span>" + esc(t(lang, "Add"))
                + "</span></a>";
    }

    // ----- styles -----

    /** The light theme's tokens: warm paper, white and obsidian tiles, orange-red as the one accent, yellow beside it. */
    private static final String LIGHT = """
            :root{color-scheme:light;
            --lime:#F2441C;--obsidian:#0E0E0E;--graphite:#1E1E1E;--sun:#FFD12A;--paper:#FFFFFF;
            --bg:#F2F1EE;--surface:#FFFFFF;--surface-2:#F7F6F3;--surface-3:#EBEAE6;--line:#E7E5E0;--line-2:#D5D3CD;
            --text:#0E0E0E;--text-2:#3A3936;--muted:#6E6C67;--faint:#A8A6A0;
            --btn:#0E0E0E;--btn-ink:#FFFFFF;--btn-hover:#2A2A2A;
            --nav-on:transparent;--nav-on-ink:#0E0E0E;--nav-on-ic:#0E0E0E;
            --accent:#F2441C;--accent-text:#C2330E;--accent-soft:#FDE6DE;
            --good:#1A8A50;--good-bg:#E2F4E9;--warn:#7E5900;--warn-fill:#FFD12A;--warn-bg:#FFF2C2;
            --risk:#C2330E;--risk-fill:#F2441C;--risk-bg:#FDE3DA;
            --hero-bg:#F2441C;--hero-ink:#FFFFFF;--hero-2:rgba(255,255,255,.78);--hero-line:rgba(255,255,255,.24);--hero-num:#FFFFFF;
            --hero-chip:rgba(255,255,255,.18);--hero-chip-ink:#FFFFFF;
            --hero-tight-bg:#F2441C;--hero-tight-num:#FFFFFF;--hero-over-bg:#F2441C;--hero-over-num:#FFFFFF;
            --hero-tight-chip:rgba(255,255,255,.18);--hero-tight-chip-ink:#FFFFFF;--hero-over-chip:#0E0E0E;--hero-over-chip-ink:#FFFFFF;
            --spark:#0E0E0E;--bar:#DAD8D2;--bar-hi:#0E0E0E;--grid:#ECEBE7;--axis:#C9C7C1;
            --c1:#F2441C;--c2:#FFC21A;--c3:#2B2B2B;--c4:#9A9893;--c5:#FF9466;--c6:#CFCBC2;--c7:#6E6C67;
            --ink-tng:#1F5BD8;--ink-shopee:#EE4D2D;--ink-grab:#00A651;--ink-boost:#E41E2B;--ink-mae:#C99A00;--ink-cimb:#8C1D18;
            --hatch:repeating-linear-gradient(135deg,rgba(14,14,14,.22) 0 1.5px,transparent 1.5px 5px);
            --lg-bg:transparent;--lg-fit:86%;--lg-fit-w:100%;--lg-fit-full:100%;--lg-mono:none;--lg-gl-bg:transparent;--lg-gl-fit:62%;
            --appt-w:auto;--appt-h:15px;--appt-r:0;--appt-pad:0;--ring:none;
            --glass:rgba(255,255,255,.52);--glass-line:rgba(255,255,255,.75);--glass-hi:inset 0 1px 0 rgba(255,255,255,.8);
            --pop:0 18px 44px rgba(14,14,14,.14),0 2px 8px rgba(14,14,14,.05);--focus:#0E0E0E;--scrim:rgba(14,14,14,.42);
            --r-xl:32px;--r-lg:26px;--r-md:16px;--r-sm:12px;--gap:22px;
            --font:"Inter",system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;
            --display:"Manrope","Inter",system-ui,-apple-system,"Segoe UI",sans-serif;--side:96px}
            """;

    /** The dark theme's tokens: near-black ground, graphite tiles, the same orange hero, logos on white discs. */
    private static final String DARK = """
            color-scheme:dark;
            --bg:#0A0A0A;--surface:#151515;--surface-2:#1A1A1A;--surface-3:#232323;--line:rgba(255,255,255,.07);--line-2:rgba(255,255,255,.14);
            --text:#F4F4F2;--text-2:#C8C8C4;--muted:#8D8D88;--faint:#5A5A56;
            --btn:#F4F4F2;--btn-ink:#0A0A0A;--btn-hover:#FFFFFF;
            --nav-on:transparent;--nav-on-ink:#F4F4F2;--nav-on-ic:#F4F4F2;
            --accent:#F2441C;--accent-text:#FF7A55;--accent-soft:rgba(242,68,28,.14);
            --good:#3DD68C;--good-bg:rgba(61,214,140,.13);--warn:#FFD12A;--warn-fill:#FFD12A;--warn-bg:rgba(255,209,42,.13);
            --risk:#FF6A45;--risk-fill:#F2441C;--risk-bg:rgba(242,68,28,.16);
            --hero-over-chip:#0E0E0E;--hero-over-chip-ink:#FFFFFF;
            --spark:#F4F4F2;--bar:#2C2C2C;--bar-hi:#F4F4F2;--grid:rgba(255,255,255,.06);--axis:rgba(255,255,255,.18);
            --c1:#F2441C;--c2:#FFD12A;--c3:#F4F4F2;--c4:#8D8D88;--c5:#FF9466;--c6:#55554F;--c7:#76766F;
            --ink-tng:#5D8EEE;--ink-shopee:#FF6A45;--ink-grab:#3DD68C;--ink-boost:#F25D62;--ink-mae:#FFD12A;--ink-cimb:#D3735F;
            --hatch:repeating-linear-gradient(135deg,rgba(255,255,255,.2) 0 1.5px,transparent 1.5px 5px);
            --lg-bg:#FFFFFF;--lg-fit:62%;--lg-fit-w:74%;--lg-fit-full:100%;--lg-gl-bg:#232323;--lg-gl-fit:48%;
            --appt-w:19px;--appt-h:19px;--appt-r:50%;--appt-pad:2.5px;--ring:inset 0 0 0 1px rgba(255,255,255,.06);
            --glass:rgba(24,24,24,.52);--glass-line:rgba(255,255,255,.12);--glass-hi:inset 0 1px 0 rgba(255,255,255,.12);
            --pop:0 20px 48px rgba(0,0,0,.6),0 0 0 1px rgba(255,255,255,.08);--focus:#F4F4F2;--scrim:rgba(0,0,0,.64)
            """;

    /** Both themes: the device's choice, overridden by data-theme on the html element. */
    private static final String TOKENS = LIGHT + "@media (prefers-color-scheme:dark){:root:not([data-theme=light]){" + DARK + "}}"
            + ":root[data-theme=dark]{" + DARK + "}";

    /** Type, links, forms and buttons. */
    private static final String BASE = """
            [hidden]{display:none!important}
            *,*::before,*::after{box-sizing:border-box}
            html{-webkit-text-size-adjust:100%;scroll-padding-top:76px;background:var(--bg)}
            body{margin:0;background:var(--bg);color:var(--text);font:400 15px/1.5 var(--font);-webkit-font-smoothing:antialiased;
            font-synthesis:none;text-rendering:optimizeLegibility;accent-color:var(--text)}
            a{color:var(--accent-text);text-decoration-thickness:1px;text-underline-offset:3px}
            a:hover{text-decoration-thickness:2px}
            :focus-visible{outline:2px solid var(--focus);outline-offset:2px}
            ::selection{background:var(--sun);color:#0E0E0E}
            h1,h2,h3{margin:0;color:var(--text);font-weight:700;text-wrap:balance}
            h1{font-size:30px;line-height:1.1;letter-spacing:-.028em}
            h2{font-size:16px;line-height:1.3;font-weight:650;letter-spacing:-.01em}
            h3{font-size:14px;line-height:1.35;font-weight:650}
            p{margin:0 0 10px}
            ul,ol{margin:0}
            .muted{color:var(--muted)}.small{font-size:13px}.num,.tnum{font-variant-numeric:tabular-nums}
            .up{color:var(--risk)}.down{color:var(--good)}
            .skip{position:absolute;left:12px;top:-80px;z-index:100;background:var(--btn);color:var(--btn-ink);padding:10px 14px;border-radius:10px}
            .skip:focus{top:12px}
            .gi{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round;flex:none}
            hr{border:0;border-top:1px solid var(--line);margin:14px 0}

            /* forms */
            label{display:block;margin:14px 0 6px;font-weight:600;font-size:13.5px;color:var(--text-2)}
            input,select,textarea{width:100%;min-height:46px;padding:10px 14px;border:1px solid var(--line-2);border-radius:var(--r-sm);
            background:var(--surface);color:var(--text);font:inherit;font-size:16px;transition:border-color .15s}
            input:hover,select:hover,textarea:hover{border-color:var(--muted)}
            input:focus-visible,select:focus-visible,textarea:focus-visible{outline:2px solid var(--focus);outline-offset:0;border-color:transparent}
            input::placeholder,textarea::placeholder{color:var(--faint);opacity:1}
            select{appearance:none;-webkit-appearance:none;padding-right:40px;background-image:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%238E9589' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='m6 9 6 6 6-6'/%3E%3C/svg%3E");
            background-repeat:no-repeat;background-position:right 12px center;background-size:18px}
            textarea{min-height:150px;line-height:1.5;resize:vertical}
            input[type=radio],input[type=checkbox]{width:auto;min-height:0}
            .row{display:grid;grid-template-columns:1fr 1fr;gap:12px}
            @media (max-width:520px){.row{grid-template-columns:1fr}}
            .form-grid>button{margin-top:16px}

            /* buttons */
            button,.button{display:inline-flex;align-items:center;justify-content:center;gap:8px;min-height:44px;padding:0 18px;margin:0;
            border:1px solid transparent;border-radius:99px;background:var(--btn);color:var(--btn-ink);font:inherit;font-size:14.5px;font-weight:650;
            line-height:1.1;cursor:pointer;text-decoration:none;white-space:nowrap;-webkit-tap-highlight-color:transparent;
            transition:background-color .15s ease-out,border-color .15s ease-out,color .15s ease-out,transform .12s ease-out}
            button:hover,.button:hover{background:var(--btn-hover);text-decoration:none}
            button:active,.button:active{transform:scale(.97)}
            button:disabled{opacity:.5;cursor:not-allowed}
            button .gi,.button .gi{width:18px;height:18px}
            .secondary,button.secondary,.button.secondary{background:transparent;color:var(--text);border-color:var(--line-2)}
            .secondary:hover,button.secondary:hover,.button.secondary:hover{background:var(--surface-3);border-color:var(--muted)}
            button.danger,.button.danger{background:transparent;color:var(--risk);border-color:color-mix(in srgb,var(--risk) 45%,transparent)}
            button.danger:hover{background:var(--risk-bg)}
            button.link,button.linkish{min-height:0;padding:4px 0;background:none;border:0;border-radius:4px;color:var(--accent-text);
            font-weight:600;text-decoration:underline;text-underline-offset:3px}
            button.linkish{color:var(--risk)}
            button.link:hover,button.linkish:hover{background:none;text-decoration-thickness:2px}
            .icon-btn,button.icon-btn{width:40px;min-height:40px;padding:0;border-radius:50%;background:var(--surface-3);color:var(--text);border:0}
            .icon-btn:hover,button.icon-btn:hover{background:var(--line-2)}
            .actions{display:flex;flex-wrap:wrap;gap:8px;align-items:center}
            .actions form{margin:0}
            button[aria-busy=true]{position:relative;color:transparent!important}
            button[aria-busy=true]::after{content:"";position:absolute;width:16px;height:16px;border-radius:50%;border:2px solid var(--btn-ink);
            border-right-color:transparent;animation:spin .7s linear infinite}
            button.secondary[aria-busy=true]::after,button.danger[aria-busy=true]::after,button.mi[aria-busy=true]::after{border-color:var(--text);border-right-color:transparent}
            @keyframes spin{to{transform:rotate(360deg)}}

            /* disclosure */
            details>summary{cursor:pointer;list-style:none}
            details>summary::-webkit-details-marker{display:none}
            .disclose>summary{display:flex;align-items:center;gap:8px;min-height:44px;color:var(--text-2);font-weight:600;font-size:14px}
            .disclose>summary::after{content:"";width:7px;height:7px;border-right:1.7px solid currentColor;border-bottom:1.7px solid currentColor;
            transform:translateY(-2px) rotate(45deg);margin-left:auto;transition:transform .2s ease-out}
            .disclose[open]>summary::after{transform:translateY(2px) rotate(225deg)}
            .disclose[open]>summary{color:var(--text)}
            .card>.disclose:only-child{border-top:0;margin:-10px 0}

            /* tables */
            table{width:100%;border-collapse:collapse;font-size:14px;font-variant-numeric:tabular-nums}
            th{font-size:12px;font-weight:600;color:var(--muted);text-align:left;padding:8px 10px;border-bottom:1px solid var(--line);white-space:nowrap}
            td{padding:10px;border-bottom:1px solid var(--line)}
            tr:last-child td{border-bottom:0}
            .num,td.num,th.num{text-align:right;white-space:nowrap}
            .scroll,.table-scroll{overflow-x:auto}
            pre{white-space:pre-wrap;word-break:break-word;font:13px/1.55 ui-monospace,SFMono-Regular,Consolas,monospace;margin:0;color:var(--text-2)}
            """;

    /** The shell: side bar, top bar, bottom tabs, page header, footer. */
    private static final String SHELL = """
            .shell{min-height:100vh;min-height:100dvh}
            .side{display:none}
            .bar{position:sticky;top:0;z-index:40;display:flex;align-items:center;justify-content:space-between;gap:12px;height:60px;
            padding:0 12px 0 16px;background:var(--bg);border-bottom:1px solid var(--line)}
            .bar:has(details[open]){z-index:80}
            .brand{display:inline-flex;align-items:center;gap:10px;color:var(--text);text-decoration:none;font-weight:750;font-size:16.5px;letter-spacing:-.02em}
            .brand:hover{text-decoration:none}
            .bw-mark{width:30px;height:30px;flex:none}.bw-mark .m-bg{fill:#F2441C}.bw-mark .m-bar{fill:#fff}.bw-mark .m-ring{fill:none;stroke:#fff;stroke-width:5}
            main{display:block;max-width:1320px;margin:0 auto;padding:18px 16px calc(108px + env(safe-area-inset-bottom))}
            .tabbar{position:fixed;z-index:50;left:0;right:0;bottom:0;display:grid;grid-template-columns:repeat(5,minmax(0,1fr));
            padding:6px 4px calc(6px + env(safe-area-inset-bottom));background:color-mix(in srgb,var(--surface) 92%,transparent);
            -webkit-backdrop-filter:saturate(1.6) blur(18px);backdrop-filter:saturate(1.6) blur(18px);border-top:1px solid var(--line)}
            .tabbar a{display:flex;flex-direction:column;align-items:center;gap:3px;min-height:54px;padding:3px 0 0;color:var(--muted);
            text-decoration:none;font-size:11px;font-weight:600;letter-spacing:.01em;-webkit-tap-highlight-color:transparent}
            .tabbar .tab-ic{display:grid;place-items:center;width:54px;height:30px;border-radius:99px;transition:background-color .2s ease-out}
            .tabbar a[aria-current]{color:var(--text)}
            .tabbar a[aria-current] .tab-ic{background:var(--nav-on);color:var(--nav-on-ic)}
            .tabbar a:active .tab-ic{transform:scale(.94)}

            /* the avatar menu and the row menus open as popovers, or as sheets on phones */
            .menu,.ctx{position:relative}
            .menu>summary{display:flex;align-items:center;gap:10px;border-radius:99px;-webkit-tap-highlight-color:transparent}
            .menu>summary .menu-who,.menu>summary>.gi{display:none}
            .ava{width:36px;height:36px;border-radius:50%;display:grid;place-items:center;background:var(--accent);color:#fff;
            font-weight:750;font-size:14px;text-transform:uppercase;flex:none}
            .menu[open]>summary::before,.ctx[open]>summary::before{content:"";position:fixed;inset:0;z-index:55;cursor:default}
            .pop{position:absolute;z-index:60;min-width:272px;padding:8px;background:var(--surface);color:var(--text);
            border:1px solid var(--line-2);border-radius:18px;box-shadow:var(--pop)}
            .bar .pop{right:0;top:calc(100% + 10px)}
            .pop-head{display:flex;align-items:center;gap:12px;padding:8px 8px 12px;border-bottom:1px solid var(--line);margin-bottom:6px}
            .pop-head div{display:grid;line-height:1.25;min-width:0}.pop-head b{overflow:hidden;text-overflow:ellipsis}
            .pop-head span:not(.ava){font-size:12.5px;color:var(--muted)}
            .pop-k{margin:10px 10px 6px;font-size:11.5px;font-weight:650;letter-spacing:.06em;text-transform:uppercase;color:var(--muted)}
            .pop hr{margin:8px 4px}
            .mi,a.mi,button.mi{display:flex;align-items:center;justify-content:flex-start;gap:12px;width:100%;min-height:42px;padding:0 10px;
            border:0;border-radius:11px;background:none;color:var(--text);font:inherit;font-weight:550;font-size:14px;text-decoration:none;cursor:pointer}
            .mi:hover,a.mi:hover,button.mi:hover{background:var(--surface-3);text-decoration:none}
            .mi .gi{width:18px;height:18px;color:var(--text-2)}
            .mi.danger,button.mi.danger{color:var(--risk)}.mi.danger .gi{color:var(--risk)}
            .pop form{margin:0}

            /* segmented control */
            .seg{display:flex;gap:2px;padding:3px;border-radius:12px;background:var(--surface-3)}
            .seg>button,.seg>a{flex:1;display:inline-flex;align-items:center;justify-content:center;gap:6px;min-height:34px;padding:0 8px;
            border:0;border-radius:9px;background:none;color:var(--text-2);font:inherit;font-size:13px;font-weight:600;text-decoration:none;white-space:nowrap}
            .seg>button:hover,.seg>a:hover{background:color-mix(in srgb,var(--surface) 60%,transparent);color:var(--text);text-decoration:none}
            .seg>[aria-pressed=true],.seg>[aria-current]{background:var(--surface);color:var(--text);box-shadow:0 1px 2px rgba(0,0,0,.14)}
            .seg .gi{width:16px;height:16px}
            .pop .seg{margin:0 6px}

            /* page header */
            .ph{display:flex;flex-wrap:wrap;align-items:flex-end;justify-content:space-between;gap:14px 20px;margin:6px 0 20px}
            .ph-t{min-width:0}
            .ph-k{margin:0 0 6px;color:var(--muted);font-size:13.5px;font-weight:500}
            .ph h1{font-size:clamp(26px,3vw,34px)}
            .ph-a{display:flex;flex-wrap:wrap;gap:8px;align-items:center}
            .month-nav{display:inline-flex;align-items:center;gap:4px;padding:3px;border-radius:99px;border:1px solid var(--line-2)}
            .month-nav a{display:grid;place-items:center;width:36px;height:36px;border-radius:50%;color:var(--text)}
            .month-nav a:hover{background:var(--surface-3)}
            .month-nav b{padding:0 8px;font-size:14px;font-weight:650;white-space:nowrap}

            /* footer */
            .foot{max-width:1320px;margin:0 auto;padding:4px 16px calc(112px + env(safe-area-inset-bottom));display:flex;flex-wrap:wrap;
            align-items:center;gap:8px 18px;color:var(--muted);font-size:12.5px}
            .shell .foot{padding-top:0}
            .foot .langs{display:flex;gap:12px;margin-left:auto}.foot .langs a{color:inherit}
            .foot strong{color:var(--text-2);font-weight:600}
            main+.foot{margin-top:-84px}

            @media (min-width:1024px){
            .shell{display:grid;grid-template-columns:var(--side) minmax(0,1fr)}
            .side{display:flex;flex-direction:column;gap:6px;position:sticky;top:0;height:100vh;height:100dvh;padding:22px 14px 14px;
            border-right:1px solid var(--line);background:var(--bg)}
            .side .brand{padding:2px 10px 26px}
            .side nav{display:grid;gap:3px}
            .side nav a{display:flex;align-items:center;gap:12px;height:44px;padding:0 14px;border-radius:12px;color:var(--text-2);
            text-decoration:none;font-weight:600;font-size:14.5px;transition:background-color .15s ease-out,color .15s ease-out}
            .side nav a:hover{background:var(--surface-3);color:var(--text)}
            .side nav a[aria-current]{background:var(--nav-on);color:var(--nav-on-ink)}
            .side nav a[aria-current] .gi{color:var(--nav-on-ic)}
            .side-foot{margin-top:auto;border-top:1px solid var(--line);padding-top:12px}
            .side .menu>summary{padding:8px;border-radius:14px}
            .side .menu>summary:hover{background:var(--surface-3)}
            .side .menu>summary .menu-who{display:grid;line-height:1.25;min-width:0;flex:1}
            .side .menu>summary .menu-who b{font-size:14px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .side .menu>summary .menu-who span{font-size:12px;color:var(--muted)}
            .side .menu>summary>.gi{display:block;color:var(--muted)}
            .side .pop{left:0;right:0;bottom:calc(100% + 8px)}
            .bar,.tabbar{display:none}
            main{padding:34px 40px 40px}
            .foot{padding:8px 40px 32px}
            main+.foot{margin-top:0}
            }
            @media (max-width:719px){
            .menu[open]>summary::before,.ctx[open]>summary::before{background:var(--scrim);z-index:75}
            .menu[open]>.pop,.ctx[open]>.pop{position:fixed;left:8px;right:8px;top:auto;bottom:calc(8px + env(safe-area-inset-bottom));z-index:76;
            max-height:82vh;overflow:auto;border-radius:24px;padding:10px;animation:rise .26s cubic-bezier(.2,.8,.2,1)}
            h1{font-size:26px}
            }
            """;

    /** Cards, the bento grid, chips, lists, sheets, toasts, skeletons and empty states. */
    private static final String PARTS = """
            /* cards and the bento grid */
            .card{position:relative;background:var(--surface);border:1px solid var(--line);border-radius:var(--r-lg);padding:20px;min-width:0;margin:0 0 16px}
            .card>:last-child{margin-bottom:0}
            .card-h{display:flex;align-items:center;justify-content:space-between;gap:12px;margin:0 0 14px;min-height:28px}
            .card-h h2{display:flex;align-items:center;gap:8px}
            .card-h a{display:inline-flex;align-items:center;gap:2px;font-size:13.5px;font-weight:600;color:var(--text-2);text-decoration:none;white-space:nowrap}
            .card-h a:hover{color:var(--text)}
            .card-h a .gi{width:16px;height:16px}
            .bento{display:grid;grid-template-columns:repeat(12,minmax(0,1fr));gap:16px;grid-auto-flow:row dense;margin:0 0 16px}
            .bento>*{grid-column:span 12;margin:0;min-width:0}
            .bento>.s8{grid-column:span 8}.bento>.s7{grid-column:span 7}.bento>.s6{grid-column:span 6}.bento>.s5{grid-column:span 5}
            .bento>.s4{grid-column:span 4}.bento>.s3{grid-column:span 3}.bento>.r2{grid-row:span 2}
            @media (max-width:1180px){.bento{grid-template-columns:repeat(6,minmax(0,1fr))}.bento>*,.bento>.s8,.bento>.s7,.bento>.s6{grid-column:span 6}
            .bento>.s5,.bento>.s4,.bento>.s3{grid-column:span 3}}
            @media (max-width:719px){.bento{grid-template-columns:repeat(2,minmax(0,1fr));gap:12px}
            .bento>*,.bento>.s8,.bento>.s7,.bento>.s6,.bento>.s5,.bento>.s4,.bento>.s3{grid-column:span 2}
            .bento>.mini{grid-column:span 1}.bento>.r2{grid-row:auto}.card{padding:16px;border-radius:18px}}
            .k{margin:0;font-size:12px;font-weight:650;letter-spacing:.06em;text-transform:uppercase;color:var(--muted)}
            .kpi .v{margin:8px 0 2px;font-size:clamp(22px,2.4vw,30px);font-weight:700;letter-spacing:-.025em;line-height:1.1;white-space:nowrap}
            .kpi .d{margin:0;font-size:13px;color:var(--muted)}
            .kpi-h{display:flex;align-items:center;justify-content:space-between;gap:8px}
            @media (max-width:719px){.kpi .v{font-size:21px}.mini .chip{display:none}}

            /* chips: always a dot and a word, so the state never rests on colour alone */
            .chip,.tag,.count{display:inline-flex;align-items:center;gap:6px;height:24px;padding:0 10px;border-radius:99px;font-size:12px;
            font-weight:650;line-height:1;white-space:nowrap;background:var(--surface-3);color:var(--text-2);vertical-align:middle}
            .chip::before{content:"";width:6px;height:6px;border-radius:50%;background:currentColor;flex:none}
            .chip.ok,.tag.ok{background:var(--good-bg);color:var(--good)}
            .chip.warn,.tag.near,.chip.est{background:var(--warn-bg);color:var(--warn)}
            .chip.risk,.tag.bad{background:var(--risk-bg);color:var(--risk)}
            .tag.off{background:var(--surface-3);color:var(--muted)}
            .count{min-width:24px;justify-content:center;padding:0 7px}

            /* lists */
            .lst{list-style:none;margin:0;padding:0}
            .lst>li{display:grid;grid-template-columns:40px minmax(0,1fr) auto;gap:12px;align-items:center;padding:11px 0;border-top:1px solid var(--line)}
            .lst>li:first-child{border-top:0;padding-top:2px}
            .av{width:40px;height:40px;border-radius:13px;display:grid;place-items:center;font-weight:750;font-size:14px;
            color:var(--ink,var(--c7));background:color-mix(in srgb,var(--ink,var(--c7)) 15%,var(--surface))}
            .li-t{min-width:0}.li-t b{display:block;font-weight:600;font-size:14.5px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .li-t span{display:block;font-size:12.5px;color:var(--muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .amt{font-weight:650;font-size:15px;font-variant-numeric:tabular-nums;white-space:nowrap;text-align:right}
            .amt.in{color:var(--good)}.amt.own{color:var(--muted)}

            /* row menu */
            .ctx>summary{display:grid;place-items:center;width:36px;height:36px;border-radius:50%;color:var(--muted)}
            .ctx>summary:hover,.ctx[open]>summary{background:var(--surface-3);color:var(--text)}
            .ctx .pop{right:0;top:calc(100% + 4px);min-width:280px}
            .ctx .pop-h{margin:4px 10px 8px;font-size:13px;color:var(--muted)}
            .ctx .pop-h b{color:var(--text);font-weight:650}
            .ctx-f{display:flex;gap:8px;align-items:center;padding:6px 8px 10px;border-bottom:1px solid var(--line);margin-bottom:6px}
            .ctx-f select{min-height:40px;font-size:14px}.ctx-f button{min-height:40px;padding:0 14px}

            /* sheets */
            dialog.sheet{border:0;padding:0;margin:auto;width:min(560px,calc(100% - 32px));max-height:min(88vh,880px);border-radius:var(--r-xl);
            background:var(--surface);color:var(--text);box-shadow:var(--pop);overflow:hidden}
            dialog.sheet::backdrop{background:var(--scrim)}
            .sheet-in{padding:20px 22px 24px;overflow:auto;max-height:inherit}
            .sheet-head{display:flex;align-items:center;justify-content:space-between;gap:12px;margin:0 0 6px}
            .sheet-head h2{font-size:19px}.sheet-head form{margin:0}
            .sheet-foot{margin:14px 0 0;padding-top:14px;border-top:1px solid var(--line)}
            .sheet-foot a{display:inline-flex;align-items:center;gap:8px;font-weight:600}
            .sheet-foot .gi{width:18px;height:18px}
            dialog.sheet[open]{animation:pop-in .22s cubic-bezier(.2,.8,.2,1)}
            @media (max-width:719px){dialog.sheet{margin:auto 0 0;width:100%;max-width:100%;border-radius:26px 26px 0 0;max-height:92vh}
            dialog.sheet[open]{animation:rise .3s cubic-bezier(.2,.8,.2,1)}
            .sheet-in{padding:10px 18px calc(22px + env(safe-area-inset-bottom))}
            .sheet-in::before{content:"";display:block;width:40px;height:4px;border-radius:2px;background:var(--line-2);margin:0 auto 12px}}

            /* the toast after an action */
            .toast{position:fixed;z-index:90;left:50%;bottom:calc(84px + env(safe-area-inset-bottom));transform:translateX(-50%);
            width:min(560px,calc(100% - 24px));display:flex;gap:12px;align-items:flex-start;padding:14px 12px 14px 16px;border-radius:18px;
            background:var(--text);color:var(--bg);box-shadow:var(--pop);font-size:14px;line-height:1.45;animation:toast-in .32s cubic-bezier(.2,.8,.2,1)}
            .toast>.gi{color:var(--lime);margin-top:1px}
            .toast>div{flex:1;min-width:0}
            .toast button{min-height:28px;width:28px;padding:0;border-radius:50%;background:transparent;color:inherit;border:0;opacity:.7}
            .toast button:hover{background:color-mix(in srgb,var(--bg) 18%,transparent);opacity:1}
            .toast.out{opacity:0;transition:opacity .25s}
            @media (min-width:1024px){.toast{left:auto;right:28px;top:24px;bottom:auto;transform:none;width:min(440px,calc(100% - 56px))}}

            /* loading and empty states */
            .skel{display:block;border-radius:8px;background:var(--surface-3);position:relative;overflow:hidden;height:14px;margin:0 0 10px}
            .skel::after{content:"";position:absolute;inset:0;transform:translateX(-100%);
            background:linear-gradient(90deg,transparent,color-mix(in srgb,var(--surface) 65%,transparent),transparent);animation:shimmer 1.3s infinite}
            .skel.w60{width:60%}.skel.w80{width:80%}.skel.w40{width:40%}.skel.tall{height:44px;border-radius:12px}
            [aria-busy=true]>.result-body{opacity:.45;transition:opacity .2s}
            .empty{display:grid;justify-items:start;gap:6px;padding:4px 0}
            .empty-ic{display:grid;place-items:center;width:42px;height:42px;border-radius:13px;background:var(--surface-3);color:var(--text-2);margin-bottom:4px}
            .empty b{font-size:15px;font-weight:650}.empty p{margin:0;color:var(--muted);font-size:14px;max-width:44ch}
            .empty .actions{margin-top:8px}
            .warn{background:var(--risk-bg);color:var(--risk);border-radius:var(--r-sm);padding:10px 14px;margin:10px 0;font-weight:550}
            .hint{font-size:13px;color:var(--muted);margin:8px 0 0}
            .note-line{display:flex;gap:10px;align-items:flex-start;color:var(--muted);font-size:13px;margin:12px 0 0}
            .note-line .gi{width:16px;height:16px;margin-top:2px}

            /* steps */
            .steps{list-style:none;margin:0;padding:0;counter-reset:s;display:grid;gap:2px}
            .steps li{display:grid;grid-template-columns:30px minmax(0,1fr) auto;gap:12px;align-items:center;padding:10px 0;border-top:1px solid var(--line)}
            .steps li:first-child{border-top:0}
            .steps li::before{counter-increment:s;content:counter(s);width:28px;height:28px;border-radius:50%;display:grid;place-items:center;
            background:var(--surface-3);font-weight:700;font-size:13px}
            .steps li>:last-child:not(:first-child){justify-self:end}
            @media (max-width:560px){.steps li{grid-template-columns:30px minmax(0,1fr)}.steps li>:nth-child(2){grid-column:2}}

            /* the chart tooltip */
            .tip{position:fixed;left:0;top:0;z-index:95;pointer-events:none;transform:translate(-50%,calc(-100% - 12px));background:var(--text);
            color:var(--bg);padding:6px 10px;border-radius:9px;font-weight:600;font-size:12.5px;white-space:nowrap;opacity:0;transition:opacity .12s ease-out;
            font-variant-numeric:tabular-nums}
            .tip.on{opacity:1}

            /* motion: restrained, and none when the device asks for less */
            @keyframes rise{from{transform:translateY(24px);opacity:0}}
            @keyframes pop-in{from{transform:scale(.97);opacity:0}}
            @keyframes toast-in{from{opacity:0;translate:0 10px}}
            @keyframes shimmer{to{transform:translateX(100%)}}
            @keyframes fade-up{from{opacity:0;translate:0 6px}}
            @media (prefers-reduced-motion:no-preference){.bento>*{animation:fade-up .4s cubic-bezier(.2,.8,.2,1) both}
            .bento>:nth-child(2){animation-delay:.03s}.bento>:nth-child(3){animation-delay:.06s}.bento>:nth-child(4){animation-delay:.09s}
            .bento>:nth-child(5){animation-delay:.12s}.bento>:nth-child(n+6){animation-delay:.15s}}
            @media (prefers-reduced-motion:reduce){*,*::before,*::after{animation-duration:.01ms!important;animation-iteration-count:1!important;transition-duration:.01ms!important}}
            @view-transition{navigation:auto}
            ::view-transition-old(root),::view-transition-new(root){animation-duration:.16s}
            .side,.tabbar,.bar{view-transition-name:none}
            """;

    /** The login page. */
    private static final String AUTH = """
            body.auth{min-height:100vh;min-height:100dvh}
            .auth-top{display:flex;align-items:center;justify-content:space-between;gap:12px;max-width:1240px;margin:0 auto;padding:18px 20px}
            .auth-top .seg{width:auto}
            .auth-wrap{max-width:1240px;margin:0 auto;padding:8px 20px 40px;display:grid;grid-template-columns:minmax(0,1.15fr) minmax(320px,440px);gap:20px;align-items:stretch}
            .auth-hero{position:relative;display:flex;flex-direction:column;justify-content:space-between;gap:28px;padding:36px;border-radius:var(--r-xl);
            background:var(--hero-bg);color:var(--hero-ink);overflow:hidden;min-height:560px}
            .auth-hero h1{color:inherit;font-size:clamp(36px,4.6vw,60px);line-height:1;letter-spacing:-.04em;max-width:12ch}
            .auth-hero .lead{font-size:17px;color:var(--hero-2);max-width:40ch;margin:16px 0 0}
            .auth-sample{display:grid;gap:10px;max-width:420px}
            .auth-sample .k{color:var(--hero-2)}
            .auth-sample .big{font-size:clamp(44px,5vw,68px);font-weight:700;letter-spacing:-.04em;line-height:1}
            .auth-sample .big small{font-size:.42em;font-weight:600;margin-right:4px;letter-spacing:0}
            .auth-bar{display:flex;gap:3px;height:12px;border-radius:6px;overflow:hidden;background:var(--hero-line)}
            .auth-bar i{display:block;height:100%}
            .auth-apps{display:flex;flex-wrap:wrap;gap:8px;list-style:none;padding:0;margin:0}
            .auth-apps li{display:inline-flex;align-items:center;gap:8px;height:32px;padding:0 12px;border-radius:99px;border:1px solid var(--hero-line);font-size:13px;font-weight:600}
            .auth-apps i{width:8px;height:8px;border-radius:50%}
            .auth-points{list-style:none;padding:0;margin:0;display:grid;gap:10px;max-width:46ch}
            .auth-points li{display:flex;gap:10px;align-items:flex-start;font-size:15px}
            .auth-points .gi{width:18px;height:18px;margin-top:2px;flex:none}
            .auth-card{background:var(--surface);border:1px solid var(--line);border-radius:var(--r-xl);padding:32px;display:flex;flex-direction:column;justify-content:center}
            .auth-card h2{font-size:24px;letter-spacing:-.02em;margin:0 0 4px}
            .auth-card form>button{width:100%;margin-top:18px}
            .auth-card details{margin-top:18px;border-top:1px solid var(--line);padding-top:6px}
            .auth-card .notice{margin:16px 0 0;font-size:13px;color:var(--muted)}
            .auth-card .notice strong{color:var(--text)}
            @media (max-width:900px){.auth-wrap{grid-template-columns:1fr}.auth-hero{min-height:0;padding:26px}.auth-card{padding:24px}
            .auth-sample{display:none}}
            body.auth .foot{padding:0 20px 28px;max-width:1240px}
            """;

    /** Page layouts shared by several pages: stacks, number rows, the month switch, lists and problem pages. */
    private static final String PAGES = """
            /* two stacks side by side (Plan), one stack beside a card (Add) */
            .cols{display:grid;grid-template-columns:minmax(0,7fr) minmax(0,5fr);gap:16px;align-items:start}
            .col,.stack-col{display:grid;gap:16px;align-content:start;min-width:0}
            .col>.card,.stack-col>.card{margin:0}
            @media (max-width:1023px){.cols{grid-template-columns:minmax(0,1fr)}}
            @media (max-width:719px){.cols,.col,.stack-col{gap:12px}}

            /* a row of numbers at the top of a card */
            .kpi-row{display:flex;flex-wrap:wrap;gap:12px 36px;align-items:flex-end;margin:0 0 16px}
            .kpi-row>div{min-width:0}
            .big-num{margin:6px 0 4px;font-size:clamp(28px,3vw,38px);font-weight:700;letter-spacing:-.03em;line-height:1.05;font-variant-numeric:tabular-nums}
            .mid-num{margin:6px 0 4px;font-size:20px;font-weight:650;letter-spacing:-.02em;line-height:1.1;font-variant-numeric:tabular-nums}
            .d{font-size:13px;color:var(--muted)}.d.up{color:var(--risk)}.d.down{color:var(--good)}
            .hero .d,.hero .d.up,.hero .d.down{color:var(--hero-2)}
            .tip-line{font-size:14px;color:var(--text-2);margin-top:8px}
            .lead-line{margin:-4px 0 14px;font-size:15px;font-weight:550;color:var(--text);max-width:60ch}
            .lead-line b{font-weight:700}

            /* the month switch */
            .month-nav{display:inline-flex;align-items:center;gap:2px;padding:3px;border-radius:99px;background:var(--surface);border:1px solid var(--line)}
            .month-nav a{display:grid;place-items:center;width:38px;height:38px;border-radius:50%;color:var(--text-2)}
            .month-nav a:hover{background:var(--surface-3);color:var(--text)}
            .month-nav b{min-width:7.5em;text-align:center;font-weight:650;font-size:14px;white-space:nowrap}

            /* supported apps */
            .app-list{list-style:none;margin:0;padding:0;display:flex;flex-wrap:wrap;gap:8px}
            .app-list li{display:inline-flex;align-items:center;gap:8px;height:34px;padding:0 12px;border-radius:99px;background:var(--surface-2);
            border:1px solid var(--line);font-size:13.5px;font-weight:600}
            .app-list i{width:8px;height:8px;border-radius:50%;background:var(--faint)}

            /* report text, forms and problem pages */
            .report-text{background:var(--surface-2);border:1px solid var(--line);border-radius:var(--r-md);padding:14px 16px;overflow:auto;
            max-height:560px;margin:12px 0 0;white-space:pre}
            @media (max-width:560px){.report-text{font-size:11.5px;padding:12px}}
            .form-actions{margin-top:18px}
            .inline-form .inline{display:flex;gap:8px;align-items:stretch}.inline-form .inline input{flex:1;min-width:0}
            @media (min-width:1181px){.bento>.problem{grid-column:3/span 8}}
            .problem{padding:32px}.problem .empty{justify-items:center;text-align:center}.problem .empty p{max-width:52ch}
            .problem .empty-ic{width:52px;height:52px;border-radius:16px}
            @media (max-width:900px){.auth-card{order:-1}}
            @media (max-width:560px){.auth-top .seg-l{position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0 0 0 0);white-space:nowrap}
            .auth-top .seg button{padding:0 10px}}
            """;

    /** Every style of the design system, joined at run time (one constant would pass the class file's limit). */
    static final String CSS = String.join("", TOKENS, BASE, SHELL, PARTS, AUTH, PAGES);

    /**
     * Runs in the head before anything is drawn: applies the theme the user picked (the bw_theme cookie;
     * light when there is none, the device's when it says system) and gives the browser bar the matching colour.
     */
    static final String HEAD_SCRIPT = "<script>(function(){var m=document.cookie.match(/(?:^|; )bw_theme=(light|dark|system)/);"
            + "if(!m)m=[0,'light'];if(m[1]!=='system'){document.documentElement.setAttribute('data-theme',m[1]);document.querySelectorAll('meta[name=theme-color]')"
            + ".forEach(function(e){e.removeAttribute('media');e.setAttribute('content',m[1]==='dark'?'#0A0A0A':'#F2F1EE')})}})();</script>";

    /**
     * The page script, small and optional: every page works without it. It shows a busy state on
     * buttons while a form is sent, counts the hero number up once, switches the theme, opens sheets
     * and closes menus, hides the toast, previews pasted notifications as they are typed (the server
     * parses them, nothing is saved), filters the activity list, refreshes live forms such as What-if
     * (the server works out the answer), loads slow parts after the page, and shows chart values.
     */
    static final String SCRIPT = """
            (function(){
            var d=document,root=d.documentElement,reduce=window.matchMedia&&matchMedia('(prefers-reduced-motion: reduce)').matches;
            d.addEventListener('submit',function(e){if(e.defaultPrevented)return;var f=e.target;if(f.getAttribute('method')==='dialog'||f.hasAttribute('data-live'))return;
            var b=e.submitter||f.querySelector('button');if(b){b.setAttribute('aria-busy','true');setTimeout(function(){b.disabled=true},0)}});
            addEventListener('pageshow',function(){d.querySelectorAll('button[aria-busy]').forEach(function(b){b.disabled=false;b.removeAttribute('aria-busy')})});
            function money(s,dec){return (s/100).toLocaleString('en-US',{minimumFractionDigits:dec,maximumFractionDigits:dec})}
            if(!reduce)d.querySelectorAll('[data-count]').forEach(function(el){var orig=el.textContent,end=+el.getAttribute('data-count'),neg=end<0,t0=0,dur=650;end=Math.abs(end);
            if(!end)return;var pre=el.hasAttribute('data-prefix')?el.getAttribute('data-prefix'):'RM';function step(t){if(!t0)t0=t;var p=Math.min(1,(t-t0)/dur),k=1-Math.pow(1-p,3);el.textContent=p>=1?orig:(neg?'−':'')+pre+money(Math.round(end*k),2);if(p<1)requestAnimationFrame(step)}
            requestAnimationFrame(step)});
            function paintMeta(){var th=root.getAttribute('data-theme');d.querySelectorAll('meta[name=theme-color]').forEach(function(m){
            if(th){m.removeAttribute('media');m.setAttribute('content',th==='dark'?'#0A0A0A':'#F2F1EE')}else{m.setAttribute('media',m.getAttribute('data-media'));m.setAttribute('content',m.getAttribute('data-color'))}})}
            var themeBtns=d.querySelectorAll('[data-theme-set]');
            function mark(v){themeBtns.forEach(function(b){b.setAttribute('aria-pressed',b.getAttribute('data-theme-set')===v?'true':'false')})}
            mark(root.getAttribute('data-theme')||'system');
            themeBtns.forEach(function(b){b.addEventListener('click',function(){var v=b.getAttribute('data-theme-set');
            if(v==='light'||v==='dark'){root.setAttribute('data-theme',v);d.cookie='bw_theme='+v+'; Path=/; Max-Age=31536000; SameSite=Lax'}
            else{root.removeAttribute('data-theme');d.cookie='bw_theme=system; Path=/; Max-Age=31536000; SameSite=Lax'}mark(v);paintMeta()})});
            d.querySelectorAll('[data-theme-toggle]').forEach(function(b){b.addEventListener('click',function(){var dark=root.getAttribute('data-theme')==='dark'||(!root.getAttribute('data-theme')&&matchMedia('(prefers-color-scheme: dark)').matches),v=dark?'light':'dark';
            root.setAttribute('data-theme',v);d.cookie='bw_theme='+v+'; Path=/; Max-Age=31536000; SameSite=Lax';mark(v);paintMeta()})});
            var menus=[].slice.call(d.querySelectorAll('details.menu,details.ctx'));
            menus.forEach(function(m){m.addEventListener('toggle',function(){if(m.open)menus.forEach(function(o){if(o!==m&&o.open)o.open=false})})});
            d.addEventListener('click',function(e){menus.forEach(function(m){if(m.open&&!m.contains(e.target))m.open=false})});
            d.addEventListener('keydown',function(e){if(e.key==='Escape')menus.forEach(function(m){if(m.open){m.open=false;var s=m.querySelector('summary');if(s)s.focus()}})});
            d.querySelectorAll('[data-sheet]').forEach(function(a){a.addEventListener('click',function(e){var s=d.getElementById(a.getAttribute('data-sheet'));
            if(s&&s.showModal){e.preventDefault();menus.forEach(function(m){m.open=false});s.showModal();
            var f=s.querySelector('input:not([type=hidden]),select,textarea');if(f&&matchMedia('(pointer:fine)').matches)f.focus()}})});
            d.querySelectorAll('dialog.sheet').forEach(function(s){s.addEventListener('click',function(e){if(e.target===s)s.close()})});
            var toast=d.querySelector('.toast');
            if(toast){var hide=function(){toast.classList.add('out');setTimeout(function(){toast.remove()},260)},
            wait=Math.min(16000,4500+toast.textContent.length*45),tm=setTimeout(hide,wait);
            toast.addEventListener('mouseenter',function(){clearTimeout(tm)});toast.addEventListener('mouseleave',function(){tm=setTimeout(hide,3000)});
            var x=toast.querySelector('button');if(x)x.addEventListener('click',hide)}
            var ta=d.querySelector('textarea[data-preview]');
            if(ta){var out=d.getElementById(ta.getAttribute('data-preview')),timer,last=null;
            var run=function(){var v=ta.value;if(v===last)return;last=v;if(!v.trim()){out.innerHTML='';return}
            out.setAttribute('aria-busy','true');
            fetch('/paste/preview',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'text='+encodeURIComponent(v)})
            .then(function(r){return r.ok?r.text():''}).then(function(h){if(ta.value===v){out.innerHTML=h;out.removeAttribute('aria-busy')}}).catch(function(){out.removeAttribute('aria-busy')})};
            ta.addEventListener('input',function(){clearTimeout(timer);timer=setTimeout(run,280)});
            d.querySelectorAll('[data-sample]').forEach(function(b){b.addEventListener('click',function(){ta.value=b.getAttribute('data-sample');run();ta.focus()})});
            if(ta.value.trim())run()}
            var list=d.querySelector('[data-filter-list]');
            if(list){var q=d.getElementById('tx-q'),cat=d.getElementById('tx-cat'),count=d.getElementById('tx-count'),chips=d.querySelectorAll('[data-app-chip]'),app='';
            var apply=function(){var s=q.value.trim().toLowerCase(),c=cat.value,n=0,rows=list.querySelectorAll('.tx');
            rows.forEach(function(r){var ok=(!s||r.getAttribute('data-text').indexOf(s)>=0)&&(!app||r.getAttribute('data-app')===app)&&(!c||r.getAttribute('data-cat')===c);r.hidden=!ok;if(ok)n++});
            list.querySelectorAll('.day').forEach(function(g){g.hidden=!g.querySelector('.tx:not([hidden])')});
            count.textContent=(n===rows.length?count.getAttribute('data-all'):count.getAttribute('data-some')).replace('{0}',n).replace('{1}',rows.length);list.classList.toggle('none-shown',n===0)};
            q.addEventListener('input',apply);cat.addEventListener('change',apply);
            chips.forEach(function(ch){ch.addEventListener('click',function(){app=ch.getAttribute('data-app-chip');chips.forEach(function(o){o.setAttribute('aria-pressed',o===ch?'true':'false')});apply()})});
            apply()}
            d.querySelectorAll('form[data-live]').forEach(function(f){var out=d.getElementById(f.getAttribute('data-live')),seq=0;
            var run=function(){var p=new URLSearchParams(new FormData(f));p.set('part','1');var my=++seq;out.setAttribute('aria-busy','true');
            fetch(f.getAttribute('action')+'?'+p.toString(),{credentials:'same-origin'}).then(function(r){return r.ok?r.text():Promise.reject(r.status)})
            .then(function(h){if(my===seq){out.innerHTML=h;out.removeAttribute('aria-busy')}}).catch(function(){out.removeAttribute('aria-busy')})};
            f.addEventListener('change',run);f.addEventListener('submit',function(e){e.preventDefault();run()});
            f.querySelectorAll('[data-live-hide]').forEach(function(b){b.hidden=true})});
            d.querySelectorAll('[data-lazy]').forEach(function(el){fetch(el.getAttribute('data-lazy'),{credentials:'same-origin'})
            .then(function(r){return r.ok?r.text():Promise.reject(r.status)}).then(function(h){el.innerHTML=h;el.removeAttribute('aria-busy')})
            .catch(function(){el.removeAttribute('aria-busy');var f=el.querySelector('[data-fail]');if(f){f.hidden=false;el.querySelectorAll('.skel').forEach(function(s){s.remove()})}})});
            var tip=d.createElement('div');tip.className='tip';tip.setAttribute('aria-hidden','true');d.body.appendChild(tip);
            var hit=function(e){return e.target.closest?e.target.closest('svg .mark,svg .seg,[data-tip]'):null};
            var cross=function(t){var fig=t.closest&&t.closest('.trend');if(!fig)return;var x=t.getAttribute('data-px'),y=t.getAttribute('data-py');
            var l=fig.querySelector('.xh'),c=fig.querySelector('.xd');if(l&&x){l.style.left=x+'%';l.style.opacity=1}if(c&&x&&y){c.style.left=x+'%';c.style.top=y+'%';c.style.opacity=1}};
            var uncross=function(){d.querySelectorAll('.trend .xh,.trend .xd').forEach(function(n){n.style.opacity=0})};
            var show=function(t,x,y){var ti=t.querySelector('title');if(ti){t.setAttribute('data-tip',ti.textContent);ti.remove()}
            var s=t.getAttribute('data-tip');if(!s)return false;tip.textContent=s;var w=tip.offsetWidth/2+8;tip.style.left=Math.min(Math.max(x,w),innerWidth-w)+'px';
            tip.style.top=Math.max(y,tip.offsetHeight+24)+'px';tip.classList.add('on');cross(t);return true};
            d.addEventListener('pointerover',function(e){if(e.pointerType!=='mouse')return;var t=hit(e);if(t)show(t,e.clientX,e.clientY)});
            d.addEventListener('pointermove',function(e){if(e.pointerType==='mouse'&&tip.classList.contains('on')){tip.style.left=e.clientX+'px';tip.style.top=e.clientY+'px'}});
            d.addEventListener('pointerout',function(e){if(e.pointerType==='mouse'&&hit(e)){tip.classList.remove('on');uncross()}});
            d.addEventListener('pointerdown',function(e){if(e.pointerType==='mouse')return;var t=hit(e);if(!(t&&show(t,e.clientX,e.clientY))){tip.classList.remove('on');uncross()}});
            addEventListener('scroll',function(){tip.classList.remove('on')},{passive:true});
            d.addEventListener('keydown',function(e){var q=d.getElementById('tx-q'),a=d.activeElement;
            if(e.key==='/'&&q&&!/INPUT|TEXTAREA|SELECT/.test(a.tagName)){e.preventDefault();q.focus()}});
            })();
            """;
}
