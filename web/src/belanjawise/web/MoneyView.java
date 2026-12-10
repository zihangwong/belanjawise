package belanjawise.web;

import belanjawise.BalanceChange;
import belanjawise.Money;
import belanjawise.MoneyAccount;
import belanjawise.PaymentApp;
import belanjawise.Transaction;

/**
 * HTML for Unified Money: the total of every bank account, e-wallet and cash, each balance with a
 * clear Confirmed or Estimated mark, where the money is, the last 30 days, the history of
 * corrections, and the forms to add an account or enter a real balance. Also the small card on the
 * home page. BelanjaWise can't read a live bank balance, and every page says so.
 */
final class MoneyView {

    /** E-wallets offered when adding an account. */
    private static final String[] WALLETS = {PaymentApp.TNG, PaymentApp.SHOPEEPAY, PaymentApp.GRABPAY, PaymentApp.BOOST};
    /** "Other bank" without notifications. */
    static final String OTHER_BANK = "BANK_NONE";
    /** "Other e-wallet" without notifications. */
    static final String OTHER_WALLET = "EWALLET_NONE";
    /** Cash. */
    static final String CASH = "CASH";

    private MoneyView() {
    }

    private static String t(String lang, String english, Object... args) {
        return I18n.t(lang, english, args);
    }

    private static String esc(String s) {
        return Html.esc(s);
    }

    /**
     * The banks and e-wallets the user's payments in the last 90 days came from that have no account
     * here yet, most used first (cash and other banks left out): the setup suggests adding them.
     */
    static String[] suggestedApps(Transaction[] mine, MoneyAccount[] accounts) {
        String since = java.time.LocalDate.now().minusDays(90).toString();
        int[] counts = new int[PaymentApp.ALL.length];
        for (int i = 0; i < mine.length; i++) {
            Transaction t = mine[i];
            if (t == null || t.getDate() == null || t.getDate().compareTo(since) < 0) {
                continue;
            }
            for (int a = 0; a < PaymentApp.ALL.length; a++) {
                if (PaymentApp.ALL[a].equals(t.getSource())) {
                    counts[a]++;
                }
            }
        }
        String[] found = new String[PaymentApp.ALL.length];
        int[] foundCounts = new int[PaymentApp.ALL.length];
        int n = 0;
        for (int a = 0; a < PaymentApp.ALL.length; a++) {
            String code = PaymentApp.ALL[a];
            if (counts[a] == 0 || PaymentApp.MANUAL.equals(code) || PaymentApp.OTHER_BANK.equals(code)
                    || UnifiedMoney.ownerOf(accounts, code) >= 0) {
                continue;
            }
            int j = n++;
            while (j > 0 && foundCounts[j - 1] < counts[a]) {
                found[j] = found[j - 1];
                foundCounts[j] = foundCounts[j - 1];
                j--;
            }
            found[j] = code;
            foundCounts[j] = counts[a];
        }
        String[] result = new String[n];
        for (int i = 0; i < n; i++) {
            result[i] = found[i];
        }
        return result;
    }

    /** The kind (MoneyAccount.BANK, EWALLET or CASH) for a choice in the add form, or null. */
    static String kindOf(String where) {
        if (CASH.equals(where)) {
            return MoneyAccount.CASH;
        }
        if (OTHER_BANK.equals(where) || PaymentApp.isBank(where)) {
            return MoneyAccount.BANK;
        }
        if (OTHER_WALLET.equals(where) || PaymentApp.isKnown(where) && !PaymentApp.MANUAL.equals(where)) {
            return MoneyAccount.EWALLET;
        }
        return null;
    }

    /** The app for a choice in the add form ("" for an account without notifications). */
    static String appOf(String where) {
        return CASH.equals(where) || OTHER_BANK.equals(where) || OTHER_WALLET.equals(where) ? "" : where;
    }

    /** "Bank account", "E-wallet" or "Cash". */
    static String kindLabel(String lang, String kind) {
        return t(lang, MoneyAccount.BANK.equals(kind) ? "Bank account" : MoneyAccount.EWALLET.equals(kind) ? "E-wallet" : "Cash");
    }

    /** The colour of an account in the charts. */
    static String ink(MoneyAccount a) {
        return MoneyAccount.CASH.equals(a.getKind()) ? "var(--good)" : Html.appInk(a.getApp());
    }

    /** The status chip: Confirmed or Estimated. */
    static String chip(String lang, boolean estimated) {
        return estimated ? "<span class=\"mm-chip est\">" + esc(t(lang, "Estimated")) + "</span>"
                : "<span class=\"mm-chip ok\">" + esc(t(lang, "Confirmed")) + "</span>";
    }

    /** The money card on the home page. */
    static String homeCard(String lang, UnifiedMoney m) {
        StringBuilder b = new StringBuilder("<section class=\"card mm-home\" aria-labelledby=\"mm-h\"><div class=\"mm-head\"><h2 id=\"mm-h\">")
                .append(esc(t(lang, "Your money"))).append("</h2>");
        if (m.accounts.length == 0) {
            return b.append("</div><p class=\"muted\">").append(esc(t(lang, "See every bank account, e-wallet and your cash in "
                    + "one total. You enter each balance once; payment notifications keep it up to date.")))
                    .append("</p><a class=\"button\" href=\"/money\">").append(esc(t(lang, "Add your accounts"))).append("</a></section>")
                    .toString();
        }
        b.append(chip(lang, m.anyEstimated)).append("</div><div class=\"mm-total\">").append(signed(m.total)).append("</div>")
                .append(split(lang, m)).append("<p class=\"muted small\">")
                .append(esc(m.anyEstimated ? t(lang, "Estimated from your confirmed balances and the notifications since.")
                        : t(lang, "As you confirmed them.")))
                .append(" <a href=\"/money\">").append(esc(t(lang, "Accounts"))).append(" →</a></p></section>");
        return b.toString();
    }

    /** The Unified Money page body. */
    static String page(String lang, UnifiedMoney m, BalanceChange[] history, String[] suggestedApps) {
        StringBuilder b = new StringBuilder("<h1>").append(esc(t(lang, "Your money"))).append("</h1><p class=\"muted\">")
                .append(esc(t(lang, "Banks, e-wallets and cash in one place."))).append("</p>");
        if (m.accounts.length == 0) {
            b.append("<section class=\"card mm-hero\"><h2>").append(esc(t(lang, "See all your money in one place")))
                    .append("</h2><ol class=\"mm-steps\"><li>").append(esc(t(lang, "Add each bank account, e-wallet and your cash.")))
                    .append("</li><li>").append(esc(t(lang, "Enter what each one holds today (check the bank or wallet app).")))
                    .append("</li><li>").append(esc(t(lang, "Payment notifications then keep the balances up to date, marked "
                            + "Estimated until you check them again."))).append("</li></ol></section>");
        } else {
            b.append(totalCard(lang, m));
            b.append("<section class=\"mm-list\" aria-label=\"").append(esc(t(lang, "Accounts"))).append("\">");
            for (int i = 0; i < m.accounts.length; i++) {
                b.append(accountCard(lang, m.accounts[i]));
            }
            b.append("</section>");
        }
        b.append(addForm(lang, m, suggestedApps));
        b.append(howItWorks(lang, m));
        if (history.length > 0) {
            b.append(historyTable(lang, history));
        }
        return b.toString();
    }

    private static String totalCard(String lang, UnifiedMoney m) {
        int changes = 0;
        for (int i = 0; i < m.accounts.length; i++) {
            changes += m.accounts[i].changes;
        }
        StringBuilder b = new StringBuilder("<section class=\"card mm-hero\" aria-labelledby=\"mm-t\"><div class=\"mm-head\"><h2 id=\"mm-t\">")
                .append(esc(t(lang, "Total money"))).append("</h2>").append(chip(lang, m.anyEstimated)).append("</div>")
                .append("<div class=\"mm-total big\">").append(signed(m.total)).append("</div><p class=\"muted small\">");
        if (m.anyEstimated) {
            b.append(esc(changes == 1 ? t(lang, "Your confirmed balances plus 1 payment notification since.")
                    : t(lang, "Your confirmed balances plus {0} payment notifications since.", changes)));
        } else {
            b.append(esc(t(lang, "Exactly the balances you confirmed: no notifications since.")));
        }
        b.append(' ').append(esc(t(lang, "BelanjaWise can't read your bank's live balance."))).append("</p>")
                .append("<h3 class=\"mm-sub\">").append(esc(t(lang, "Where it is"))).append("</h3>").append(split(lang, m))
                .append("<h3 class=\"mm-sub\">").append(esc(t(lang, "Last 30 days"))).append(" <span class=\"muted small\">")
                .append(esc(t(lang, "estimated from your transactions"))).append("</span></h3>").append(trend(lang, m));
        if (m.untracked > 0) {
            b.append("<p class=\"muted small\">").append(esc(m.untracked == 1 ? t(lang, "1 transfer came from or went to an "
                    + "account you haven't added, so it changes the total.") : t(lang, "{0} transfers came from or went to an "
                    + "account you haven't added, so they change the total.", m.untracked))).append("</p>");
        }
        return b.append("</section>").toString();
    }

    /** Positive balances as one bar split by account, with a key in words. */
    static String split(String lang, UnifiedMoney m) {
        long positive = 0;
        for (int i = 0; i < m.accounts.length; i++) {
            positive += Math.max(0, m.accounts[i].balance);
        }
        if (positive <= 0) {
            return "";
        }
        StringBuilder bar = new StringBuilder();
        StringBuilder key = new StringBuilder("<ul class=\"mm-key\">");
        StringBuilder label = new StringBuilder(t(lang, "Where your money is")).append(": ");
        for (int i = 0; i < m.accounts.length; i++) {
            UnifiedMoney.AccountView v = m.accounts[i];
            long share = Charts.percent(Math.max(0, v.balance), positive);
            String says = v.account.getName() + " " + signed(v.balance) + " (" + share + "%)";
            if (v.balance > 0) {
                bar.append("<span style=\"flex-grow:").append(v.balance).append(";background:").append(ink(v.account))
                        .append("\" data-tip=\"").append(esc(says)).append("\"></span>");
            }
            key.append("<li><i style=\"background:").append(ink(v.account)).append("\"></i><span>").append(esc(v.account.getName()))
                    .append("</span><b>").append(signed(v.balance)).append("</b><em>").append(share).append("%</em></li>");
            label.append(i == 0 ? "" : ", ").append(says);
        }
        return "<div class=\"mm-split\" role=\"img\" aria-label=\"" + esc(label.toString()) + "\">" + bar + "</div>"
                + key.append("</ul>");
    }

    /** The total over the last 30 days as a small line chart with its first and last values in words. */
    static String trend(String lang, UnifiedMoney m) {
        long[] v = m.trend;
        if (v.length < 2) {
            return "";
        }
        long min = v[0];
        long max = v[0];
        for (int i = 1; i < v.length; i++) {
            min = Math.min(min, v[i]);
            max = Math.max(max, v[i]);
        }
        long span = Math.max(1, max - min);
        int w = 600;
        int h = 120;
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            double x = 4 + (w - 8) * (double) i / (v.length - 1);
            double y = 8 + (h - 16) * (1 - (double) (v[i] - min) / span);
            line.append(i == 0 ? "M" : " L").append(String.format(java.util.Locale.ROOT, "%.1f %.1f", x, y));
        }
        String area = line + String.format(java.util.Locale.ROOT, " L%.1f %d L4 %d Z", (double) (w - 4), h, h);
        String first = m.trendDays[0];
        String last = m.trendDays[v.length - 1];
        String says = t(lang, "Total money from {0} to {1}: from {2} to {3} (lowest {4}, highest {5}).",
                I18n.dayMonth(lang, Integer.parseInt(first.substring(5, 7)), Integer.parseInt(first.substring(8))),
                I18n.dayMonth(lang, Integer.parseInt(last.substring(5, 7)), Integer.parseInt(last.substring(8))),
                signed(v[0]), signed(v[v.length - 1]), signed(min), signed(max));
        StringBuilder b = new StringBuilder("<figure class=\"mm-trend\"><svg viewBox=\"0 0 ").append(w).append(' ').append(h)
                .append("\" preserveAspectRatio=\"none\" role=\"img\" aria-label=\"").append(esc(says)).append("\">")
                .append("<path class=\"a\" d=\"").append(area).append("\"/><path class=\"l\" d=\"").append(line).append("\"/></svg>")
                .append("<figcaption><span>").append(esc(I18n.dayMonth(lang, Integer.parseInt(first.substring(5, 7)),
                        Integer.parseInt(first.substring(8))))).append(" · ").append(signed(v[0])).append("</span><span>")
                .append(esc(t(lang, "Today"))).append(" · ").append(signed(v[v.length - 1])).append("</span></figcaption></figure>");
        return b.toString();
    }

    private static String accountCard(String lang, UnifiedMoney.AccountView v) {
        MoneyAccount a = v.account;
        String confirmedOn = dayMonth(lang, a.getConfirmedDate());
        StringBuilder b = new StringBuilder("<article class=\"card mm-acc\"><div class=\"mm-row\"><i class=\"mm-dot\" style=\"background:")
                .append(ink(a)).append("\"></i><div class=\"mm-name\"><h3>").append(esc(a.getName())).append("</h3><span class=\"muted small\">")
                .append(esc(kindLabel(lang, a.getKind())));
        if (!a.getApp().isEmpty() && !PaymentApp.MANUAL.equals(a.getApp())) {
            b.append(" · ").append(esc(PaymentApp.label(a.getApp())));
        } else if (PaymentApp.MANUAL.equals(a.getApp())) {
            b.append(" · ").append(esc(t(lang, "payments you add by hand")));
        } else {
            b.append(" · ").append(esc(t(lang, "no notifications")));
        }
        b.append("</span></div><div class=\"mm-bal\">").append(signed(v.balance)).append(chip(lang, v.estimated)).append("</div></div>");
        b.append("<p class=\"muted small mm-why\">");
        if (v.estimated) {
            b.append(esc(v.changes == 1
                    ? t(lang, "Confirmed {0} on {1}, plus 1 notification since.", signed(a.getConfirmedSen()), confirmedOn)
                    : t(lang, "Confirmed {0} on {1}, plus {2} notifications since.", signed(a.getConfirmedSen()), confirmedOn,
                    v.changes)));
        } else {
            b.append(esc(t(lang, "You confirmed this balance on {0}.", confirmedOn)));
        }
        b.append("</p>");
        if (PaymentApp.MANUAL.equals(a.getApp())) {
            b.append("<p class=\"small\"><a href=\"/add#manual\">+ ").append(esc(t(lang, "Add a cash payment"))).append("</a></p>");
        }
        if (v.recent.length > 0) {
            b.append("<details class=\"mm-more\"><summary>").append(esc(t(lang, "What changed"))).append("</summary><ul class=\"mm-changes\">");
            for (int i = 0; i < v.recent.length; i++) {
                UnifiedMoney.Change c = v.recent[i];
                Transaction t = c.transaction;
                String note = "";
                if ("TRANSFER".equals(t.getType())) {
                    note = c.otherApp.isEmpty() || c.otherApp.equals("CARD") ? t(lang, "own-account transfer")
                            : t(lang, c.amount > 0 ? "from {0}" : "to {0}", PaymentApp.label(c.otherApp));
                }
                b.append("<li><span>").append(esc(dayMonth(lang, t.getDate()))).append("</span><span>").append(esc(t.getDescription()))
                        .append(note.isEmpty() ? "" : " <em>" + esc(note) + "</em>").append("</span><b class=\"")
                        .append(c.amount < 0 ? "out" : "in").append("\">").append(c.amount < 0 ? "−" : "+")
                        .append(Money.format(Math.abs(c.amount))).append("</b></li>");
            }
            b.append("</ul></details>");
        }
        b.append("<details class=\"mm-more\"><summary>").append(esc(t(lang, "Update balance"))).append("</summary>")
                .append("<form method=\"post\" action=\"/money/update\" class=\"mm-form\">").append(Html.hidden("id", "" + a.getId()))
                .append("<label>").append(esc(t(lang, "Real balance now (RM)"))).append("<input name=\"balance\" inputmode=\"decimal\" ")
                .append("required placeholder=\"").append(esc(Money.format(Math.max(0, v.balance)).substring(2).replace(",", "")))
                .append("\"></label><label>").append(esc(t(lang, "Name"))).append("<input name=\"name\" maxlength=\"40\" value=\"")
                .append(esc(a.getName())).append("\"></label><button>").append(esc(t(lang, "Save balance"))).append("</button></form>")
                .append("<form method=\"post\" action=\"/money/delete\" onsubmit=\"return confirm(this.dataset.q)\" data-q=\"")
                .append(esc(t(lang, "Remove this account from Unified Money? Your transactions stay."))).append("\">")
                .append(Html.hidden("id", "" + a.getId())).append("<button class=\"linkish\">").append(esc(t(lang, "Remove account")))
                .append("</button></form></details></article>");
        return b.toString();
    }

    private static String addForm(String lang, UnifiedMoney m, String[] suggestedApps) {
        StringBuilder b = new StringBuilder("<section class=\"card\" id=\"add-account\" aria-labelledby=\"mm-add\"><h2 id=\"mm-add\">")
                .append(esc(t(lang, m.accounts.length == 0 ? "Add your first account" : "Add an account"))).append("</h2>");
        if (suggestedApps.length > 0) {
            b.append("<p class=\"muted small\">").append(esc(t(lang, "Your payments come from:"))).append(' ');
            for (int i = 0; i < suggestedApps.length; i++) {
                b.append(i == 0 ? "" : ", ").append("<b>").append(esc(PaymentApp.label(suggestedApps[i]))).append("</b>");
            }
            b.append(". ").append(esc(t(lang, "Add them to follow their balances."))).append("</p>");
        }
        b.append("<form method=\"post\" action=\"/money/add\" class=\"mm-form\"><label>").append(esc(t(lang, "Where")))
                .append("<select name=\"where\" required><optgroup label=\"").append(esc(t(lang, "E-wallets"))).append("\">");
        for (int i = 0; i < WALLETS.length; i++) {
            b.append(option(WALLETS[i], PaymentApp.label(WALLETS[i]), suggestedApps.length > 0 && WALLETS[i].equals(suggestedApps[0])));
        }
        b.append(option(OTHER_WALLET, t(lang, "Other e-wallet (no notifications)"), false)).append("</optgroup><optgroup label=\"")
                .append(esc(t(lang, "Banks"))).append("\">");
        for (int i = 0; i < PaymentApp.ALL.length; i++) {
            String code = PaymentApp.ALL[i];
            if (PaymentApp.isBank(code) && !PaymentApp.OTHER_BANK.equals(code)) {
                b.append(option(code, PaymentApp.label(code), suggestedApps.length > 0 && code.equals(suggestedApps[0])));
            }
        }
        b.append(option(OTHER_BANK, t(lang, "Other bank (no notifications)"), false)).append("</optgroup><optgroup label=\"")
                .append(esc(t(lang, "Cash"))).append("\">").append(option(CASH, t(lang, "Cash in hand"), false))
                .append("</optgroup></select></label><label>").append(esc(t(lang, "Name (optional)")))
                .append("<input name=\"name\" maxlength=\"40\" placeholder=\"").append(esc(t(lang, "e.g. Maybank savings")))
                .append("\"></label><label>").append(esc(t(lang, "Balance now (RM)")))
                .append("<input name=\"balance\" inputmode=\"decimal\" required placeholder=\"0.00\"></label><button>")
                .append(esc(t(lang, "Add account"))).append("</button></form><p class=\"hint\">")
                .append(esc(t(lang, "Check the amount in your bank or wallet app. Only payments after this moment change it.")))
                .append("</p></section>");
        return b.toString();
    }

    private static String option(String value, String label, boolean selected) {
        return "<option value=\"" + esc(value) + "\"" + (selected ? " selected" : "") + ">" + esc(label) + "</option>";
    }

    private static String howItWorks(String lang, UnifiedMoney m) {
        return "<details class=\"card mm-how\"><summary><h2>" + esc(t(lang, "How the balances work")) + "</h2></summary><ul>"
                + "<li><b>" + esc(t(lang, "Confirmed")) + "</b> " + esc(t(lang, "is the amount you entered after checking your bank "
                + "or wallet app.")) + "</li><li><b>" + esc(t(lang, "Estimated")) + "</b> " + esc(t(lang, "adds the payments, "
                + "money received and refunds from that app's notifications since then.")) + "</li><li>"
                + esc(t(lang, "Moving money between your own accounts never changes the total, and when both apps notify, it "
                + "is counted once.")) + "</li><li>" + esc(t(lang, "Payments with a credit card change no balance until you pay "
                + "the card bill.")) + "</li><li>" + esc(t(lang, "Deleting a duplicate on the Transactions page fixes the balance "
                + "too. If an estimate looks wrong, open the account and enter the real balance: the difference is kept in the "
                + "history.")) + "</li></ul></details>";
    }

    private static String historyTable(String lang, BalanceChange[] history) {
        StringBuilder b = new StringBuilder("<section class=\"card\"><h2>").append(esc(t(lang, "Balance history")))
                .append("</h2><div class=\"table-scroll\"><table class=\"mm-hist\"><thead><tr><th>").append(esc(t(lang, "When")))
                .append("</th><th>").append(esc(t(lang, "Account"))).append("</th><th>").append(esc(t(lang, "Change")))
                .append("</th><th class=\"n\">").append(esc(t(lang, "Estimate"))).append("</th><th class=\"n\">")
                .append(esc(t(lang, "Real"))).append("</th><th class=\"n\">").append(esc(t(lang, "Difference")))
                .append("</th></tr></thead><tbody>");
        int shown = Math.min(20, history.length);
        for (int i = 0; i < shown; i++) {
            BalanceChange c = history[i];
            boolean opened = BalanceChange.OPENED.equals(c.getKind());
            b.append("<tr><td>").append(esc(c.getDateTime())).append("</td><td>").append(esc(c.getAccountName())).append("</td><td>")
                    .append(esc(t(lang, opened ? "Added" : "Balance corrected"))).append("</td><td class=\"n\">")
                    .append(opened ? "–" : signed(c.getEstimatedSen())).append("</td><td class=\"n\">").append(signed(c.getActualSen()))
                    .append("</td><td class=\"n\">").append(opened || c.difference() == 0 ? "–"
                            : (c.difference() > 0 ? "+" : "−") + Money.format(Math.abs(c.difference()))).append("</td></tr>");
        }
        return b.append("</tbody></table></div></section>").toString();
    }

    /** RM amount with a real minus sign for negatives. */
    static String signed(long sen) {
        return sen < 0 ? "−" + Money.format(-sen) : Money.format(sen);
    }

    private static String dayMonth(String lang, String date) {
        try {
            return I18n.dayMonth(lang, Integer.parseInt(date.substring(5, 7)), Integer.parseInt(date.substring(8, 10)));
        } catch (RuntimeException e) {
            return date;
        }
    }

    /** Styles for Unified Money (the app's glass look restyles .card itself). */
    static final String CSS = """
            .mm-head{display:flex;align-items:center;justify-content:space-between;gap:10px}
            .mm-head h2{margin:0}
            .mm-chip{display:inline-block;font-size:12px;font-weight:700;letter-spacing:.04em;padding:3px 9px;border-radius:99px;
            white-space:nowrap}
            .mm-chip.ok{background:var(--ok-bg);color:var(--good)}
            .mm-chip.est{background:var(--near-bg);color:var(--near)}
            .mm-total{font-size:30px;font-weight:800;margin:6px 0 10px;font-variant-numeric:tabular-nums}
            .mm-total.big{font-size:40px}
            .mm-sub{font-size:14px;margin:16px 0 6px;color:var(--ink-2)}
            .mm-split{display:flex;gap:2px;height:14px;border-radius:7px;overflow:hidden;background:var(--rule)}
            .mm-split span{min-width:3px}
            .mm-key{list-style:none;margin:10px 0 0;padding:0;display:grid;gap:6px}
            .mm-key li{display:grid;grid-template-columns:12px 1fr auto 3.2em;gap:8px;align-items:center;font-size:14px}
            .mm-key i{width:10px;height:10px;border-radius:3px;display:block}
            .mm-key b{font-variant-numeric:tabular-nums}.mm-key em{font-style:normal;color:var(--muted);text-align:right}
            .mm-trend{margin:0}.mm-trend svg{width:100%;height:120px;display:block}
            .mm-trend .l{fill:none;stroke:var(--link);stroke-width:2;vector-effect:non-scaling-stroke}
            .mm-trend .a{fill:color-mix(in srgb,var(--link) 14%,transparent);stroke:none}
            .mm-trend figcaption{display:flex;justify-content:space-between;font-size:12px;color:var(--muted);margin-top:4px}
            .mm-list{display:grid;gap:12px;margin:14px 0}
            .mm-acc{margin:0}
            .mm-row{display:grid;grid-template-columns:14px 1fr auto;gap:12px;align-items:center}
            .mm-dot{width:12px;height:12px;border-radius:50%;display:block}
            .mm-name h3{margin:0;font-size:17px}
            .mm-bal{text-align:right;font-size:20px;font-weight:800;font-variant-numeric:tabular-nums;display:grid;gap:4px;justify-items:end}
            .mm-why{margin:8px 0 0}
            .mm-more{margin-top:8px}.mm-more summary{cursor:pointer;color:var(--link);font-size:14px}
            .mm-changes{list-style:none;padding:0;margin:8px 0 0;display:grid;gap:6px}
            .mm-changes li{display:grid;grid-template-columns:4.5em 1fr auto;gap:8px;font-size:14px}
            .mm-changes em{color:var(--muted);font-style:normal;font-size:12px}
            .mm-changes b{font-variant-numeric:tabular-nums}.mm-changes b.out{color:var(--bad)}.mm-changes b.in{color:var(--good)}
            .mm-form{display:grid;gap:10px;grid-template-columns:repeat(auto-fit,minmax(180px,1fr));align-items:end;margin-top:8px}
            .mm-form label{display:grid;gap:4px;font-size:14px}
            .mm-steps{margin:8px 0 0;padding-left:20px;display:grid;gap:6px}
            .mm-how summary{cursor:pointer;list-style:none}.mm-how summary::-webkit-details-marker{display:none}
            .mm-how summary h2{display:inline;margin:0}.mm-how summary::after{content:" +";color:var(--muted)}
            .mm-how[open] summary::after{content:" −"}.mm-how[open] ul{margin-top:10px}
            .mm-how ul{margin:0;padding-left:18px;display:grid;gap:6px;font-size:14px}
            .mm-hist{width:100%;border-collapse:collapse;font-size:14px}
            .mm-hist th,.mm-hist td{padding:6px 8px;border-bottom:1px solid var(--rule);text-align:left}
            .mm-hist .n{text-align:right;font-variant-numeric:tabular-nums}
            .table-scroll{overflow-x:auto}
            body.app .mm-chip.ok{background:rgba(47,167,122,.18)}body.app .mm-chip.est{background:rgba(242,184,75,.2)}
            """;
}
