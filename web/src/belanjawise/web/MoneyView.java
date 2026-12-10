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

    /** An account's mark: its app's logo, or a glyph for cash, a bank or a wallet without one. */
    static String accountLogo(MoneyAccount a) {
        String file = Logos.appFile(a.getApp());
        if (file == null) {
            file = Logos.fileFor(a.getName());
        }
        return file != null ? Logos.mark(file, "big") : Logos.glyph(MoneyAccount.CASH.equals(a.getKind()) ? "CASH"
                : MoneyAccount.BANK.equals(a.getKind()) ? "BANK" : "WALLET", "big");
    }

    /** The colour of an account in the charts. */
    static String ink(MoneyAccount a) {
        return MoneyAccount.CASH.equals(a.getKind()) ? "var(--good)" : Html.appInk(a.getApp());
    }

    /** The status chip: Confirmed or Estimated. */
    static String chip(String lang, boolean estimated) {
        return estimated ? Ui.chip("est", t(lang, "Estimated")) : Ui.chip("ok", t(lang, "Confirmed"));
    }

    /** The Money page body. */
    static String page(String lang, UnifiedMoney m, BalanceChange[] history, String[] suggestedApps) {
        StringBuilder b = new StringBuilder(Ui.pageHead(esc(t(lang, "Banks, e-wallets and cash in one place.")),
                esc(t(lang, "Money")), m.accounts.length == 0 ? "" : "<a class=\"button\" href=\"#add-account\">" + Ui.icon("plus")
                        + "<span>" + esc(t(lang, "Add account")) + "</span></a>"));
        b.append("<div class=\"bento\">");
        if (m.accounts.length == 0) {
            b.append("<section class=\"card hero s7\"><div class=\"hero-top\"><h2>").append(esc(t(lang, "Total money")))
                    .append("</h2></div><p class=\"hero-ask\">").append(esc(t(lang, "See all your money in one place")))
                    .append("</p><ol class=\"hero-steps\"><li>").append(esc(t(lang, "Add each bank account, e-wallet and your cash.")))
                    .append("</li><li>").append(esc(t(lang, "Enter what each one holds today (check the bank or wallet app).")))
                    .append("</li><li>").append(esc(t(lang, "Payment notifications then keep the balances up to date, marked "
                            + "Estimated until you check them again."))).append("</li></ol></section>")
                    .append(addForm(lang, m, suggestedApps, "s5")).append(howItWorks(lang, "s12"));
            return b.append("</div>").toString();
        }
        b.append(totalCard(lang, m)).append(whereCard(lang, m));
        for (int i = 0; i < m.accounts.length; i++) {
            b.append(accountCard(lang, m.accounts[i]));
        }
        b.append(addForm(lang, m, suggestedApps, "s4"));
        // fill the grid's last row: what is left beside the account tiles and the add form (each a third)
        int rest = (12 - (4 * m.accounts.length + 4) % 12) % 12;
        if (history.length == 0) {
            b.append(howItWorks(lang, rest == 4 ? "s4" : rest == 8 ? "s8" : "s12"));
        } else if (rest == 4) {
            b.append(howItWorks(lang, "s4")).append(historyTable(lang, history, "s12"));
        } else if (rest == 8) {
            b.append(historyTable(lang, history, "s8")).append(howItWorks(lang, "s12"));
        } else {
            b.append(historyTable(lang, history, "s8")).append(howItWorks(lang, "s4"));
        }
        return b.append("</div>").toString();
    }

    /** The total, the page's focus: the number, what it is made of, and the last 30 days. */
    private static String totalCard(String lang, UnifiedMoney m) {
        int changes = 0;
        for (int i = 0; i < m.accounts.length; i++) {
            changes += m.accounts[i].changes;
        }
        StringBuilder b = new StringBuilder("<section class=\"card hero mm-hero s8\" id=\"mm-total\" aria-labelledby=\"mm-t\">")
                .append("<div class=\"hero-top\"><h2 id=\"mm-t\">").append(esc(t(lang, "Total money"))).append("</h2>")
                .append("<span class=\"hero-chip\">").append(esc(t(lang, m.anyEstimated ? "Estimated" : "Confirmed")))
                .append("</span></div>");
        b.append("<p class=\"hero-num\">").append(Skin.fig(m.total, "xl")).append("</p><p class=\"hero-line\">");
        if (m.anyEstimated) {
            b.append(esc(changes == 1 ? t(lang, "Your confirmed balances plus 1 payment notification since.")
                    : t(lang, "Your confirmed balances plus {0} payment notifications since.", changes)));
        } else {
            b.append(esc(t(lang, "Exactly the balances you confirmed: no notifications since.")));
        }
        b.append(' ').append(esc(t(lang, "BelanjaWise can't read your bank's live balance."))).append("</p>");
        String trend = trend(lang, m);
        if (!trend.isEmpty()) {
            b.append("<div class=\"hero-foot\"><p class=\"hero-k\">").append(esc(t(lang, "Last 30 days"))).append(" \u00b7 ")
                    .append(esc(t(lang, "estimated from your transactions"))).append("</p>").append(trend).append("</div>");
        }
        if (m.untracked > 0) {
            b.append("<p class=\"hero-alt\">").append(esc(m.untracked == 1 ? t(lang, "1 transfer came from or went to an "
                    + "account you haven't added, so it changes the total.") : t(lang, "{0} transfers came from or went to an "
                    + "account you haven't added, so they change the total.", m.untracked))).append("</p>");
        }
        return b.append("</section>").toString();
    }

    /** Where the money is: a donut of the positive balances with a table of every account. */
    private static String whereCard(String lang, UnifiedMoney m) {
        int n = m.accounts.length;
        String[] names = new String[n];
        String[] inks = new String[n];
        long[] values = new long[n];
        long positive = 0;
        for (int i = 0; i < n; i++) {
            names[i] = m.accounts[i].account.getName();
            inks[i] = ink(m.accounts[i].account);
            values[i] = m.accounts[i].balance;
            positive += Math.max(0, values[i]);
        }
        StringBuilder b = new StringBuilder("<section class=\"card s4\" id=\"mm-where\" aria-labelledby=\"mm-w\"><div class=\"card-h\">")
                .append("<h2 id=\"mm-w\">").append(esc(t(lang, "Where it is"))).append("</h2></div>");
        if (positive <= 0) {
            return b.append("<p class=\"muted\">").append(esc(t(lang, "No positive balances yet."))).append("</p></section>").toString();
        }
        return b.append(Charts.donut(lang, t(lang, "Where your money is"), names, inks, values, signed(m.total), t(lang, "in total")))
                .append("</section>").toString();
    }

    /** The total over the last 30 days as an interactive line over a striped area. */
    static String trend(String lang, UnifiedMoney m) {
        long[] v = m.trend;
        if (v.length < 2) {
            return "";
        }
        long min = v[0];
        long max = v[0];
        String[] tips = new String[v.length];
        for (int i = 0; i < v.length; i++) {
            min = Math.min(min, v[i]);
            max = Math.max(max, v[i]);
            tips[i] = dayMonth(lang, m.trendDays[i]) + ": " + signed(v[i]);
        }
        String first = dayMonth(lang, m.trendDays[0]);
        String last = dayMonth(lang, m.trendDays[v.length - 1]);
        String says = t(lang, "Total money from {0} to {1}: from {2} to {3} (lowest {4}, highest {5}).", first, last,
                signed(v[0]), signed(v[v.length - 1]), signed(min), signed(max));
        return Charts.trend(says, v, null, v.length, tips, new String[] {first, t(lang, "Today")}, false);
    }

    private static String accountCard(String lang, UnifiedMoney.AccountView v) {
        MoneyAccount a = v.account;
        String confirmedOn = dayMonth(lang, a.getConfirmedDate());
        StringBuilder b = new StringBuilder("<article class=\"card mm-acc s4\"><div class=\"mm-row\">")
                .append(accountLogo(a)).append("<div class=\"mm-name\"><h3>").append(esc(a.getName())).append("</h3><span class=\"muted small\">")
                .append(esc(kindLabel(lang, a.getKind())));
        if (!a.getApp().isEmpty() && !PaymentApp.MANUAL.equals(a.getApp())) {
            b.append(" · ").append(esc(PaymentApp.label(a.getApp())));
        } else if (PaymentApp.MANUAL.equals(a.getApp())) {
            b.append(" · ").append(esc(t(lang, "payments you add by hand")));
        } else {
            b.append(" · ").append(esc(t(lang, "no notifications")));
        }
        b.append("</span></div>").append(chip(lang, v.estimated)).append("</div><p class=\"mm-bal\">").append(Skin.fig(v.balance, "m"))
                .append("</p>");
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
            b.append("<details class=\"disclose\"><summary>").append(esc(t(lang, "What changed"))).append("</summary><ul class=\"mm-changes\">");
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
        b.append("<details class=\"disclose\"><summary>").append(esc(t(lang, "Update balance"))).append("</summary>")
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

    private static String addForm(String lang, UnifiedMoney m, String[] suggestedApps, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card ").append(cls).append("\" id=\"add-account\" aria-labelledby=\"mm-add\">")
                .append("<div class=\"card-h\"><h2 id=\"mm-add\">")
                .append(esc(t(lang, m.accounts.length == 0 ? "Add your first account" : "Add an account"))).append("</h2>")
                .append(Ui.icon("plus")).append("</div>");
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

    private static String howItWorks(String lang, String cls) {
        return "<section class=\"card " + cls + "\"><details class=\"disclose mm-how\"><summary>" + Ui.icon("info")
                + esc(t(lang, "How the balances work")) + "</summary><ul>"
                + "<li><b>" + esc(t(lang, "Confirmed")) + "</b> " + esc(t(lang, "is the amount you entered after checking your bank "
                + "or wallet app.")) + "</li><li><b>" + esc(t(lang, "Estimated")) + "</b> " + esc(t(lang, "adds the payments, "
                + "money received and refunds from that app's notifications since then.")) + "</li><li>"
                + esc(t(lang, "Moving money between your own accounts never changes the total, and when both apps notify, it "
                + "is counted once.")) + "</li><li>" + esc(t(lang, "Payments with a credit card change no balance until you pay "
                + "the card bill.")) + "</li><li>" + esc(t(lang, "Deleting a duplicate on the Transactions page fixes the balance "
                + "too. If an estimate looks wrong, open the account and enter the real balance: the difference is kept in the "
                + "history.")) + "</li></ul></details></section>";
    }

    private static String historyTable(String lang, BalanceChange[] history, String cls) {
        StringBuilder b = new StringBuilder("<section class=\"card ").append(cls).append("\" id=\"mm-history\"><div class=\"card-h\"><h2>")
                .append(esc(t(lang, "Balance history"))).append("</h2></div><div class=\"table-scroll\"><table class=\"mm-hist\"><thead><tr><th>").append(esc(t(lang, "When")))
                .append("</th><th>").append(esc(t(lang, "Account"))).append("</th><th>").append(esc(t(lang, "Change")))
                .append("</th><th class=\"num\">").append(esc(t(lang, "Estimate"))).append("</th><th class=\"num\">")
                .append(esc(t(lang, "Real"))).append("</th><th class=\"num\">").append(esc(t(lang, "Difference")))
                .append("</th></tr></thead><tbody>");
        int shown = Math.min(20, history.length);
        for (int i = 0; i < shown; i++) {
            BalanceChange c = history[i];
            boolean opened = BalanceChange.OPENED.equals(c.getKind());
            b.append("<tr><td>").append(esc(c.getDateTime())).append("</td><td>").append(esc(c.getAccountName())).append("</td><td>")
                    .append(esc(t(lang, opened ? "Added" : "Balance corrected"))).append("</td><td class=\"num\">")
                    .append(opened ? "–" : signed(c.getEstimatedSen())).append("</td><td class=\"num\">").append(signed(c.getActualSen()))
                    .append("</td><td class=\"num\">").append(opened || c.difference() == 0 ? "–"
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

    /** Styles for the Money page. */
    static final String CSS = """
            .mm-hero .trend{--spark:var(--hero-ink);--grid:var(--hero-line);--axis:var(--hero-line);--muted:var(--hero-2);--surface:var(--hero-bg);
            --text-2:var(--hero-ink);--tr-h:132px}
            .hero-k{margin:0 0 2px;font-size:12.5px;color:var(--hero-2)}
            .hero-steps{margin:16px 0 0;padding-left:20px;display:grid;gap:8px;font-size:15px}
            .mm-row{display:grid;grid-template-columns:40px minmax(0,1fr) auto;gap:12px;align-items:center}
            .mm-name{min-width:0}.mm-name h3{margin:0;font-size:15.5px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .mm-name span{display:block;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            .mm-bal{margin:16px 0 2px;font-size:28px;font-weight:700;letter-spacing:-.03em;line-height:1.1;font-variant-numeric:tabular-nums}
            .mm-why{margin:0 0 4px}
            .mm-acc .disclose{border-top:1px solid var(--line)}
            .mm-acc .disclose+.disclose{margin-top:0}
            .mm-changes{list-style:none;padding:0;margin:0 0 10px;display:grid;gap:8px}
            .mm-changes li{display:grid;grid-template-columns:4.2em minmax(0,1fr) auto;gap:8px;font-size:13.5px}
            .mm-changes li>span:first-child{color:var(--muted)}
            .mm-changes em{color:var(--muted);font-style:normal;font-size:12px}
            .mm-changes b{font-variant-numeric:tabular-nums;font-weight:650}.mm-changes b.in{color:var(--good)}
            .mm-form{display:grid;gap:10px;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));align-items:end;margin:4px 0 8px}
            .mm-form label{display:grid;gap:6px;margin:0}
            .mm-how>summary .gi{width:18px;height:18px}
            .mm-how ul{margin:0 0 6px;padding-left:18px;display:grid;gap:8px;font-size:14px;color:var(--text-2)}
            .mm-how b{color:var(--text)}
            .card>.disclose.mm-how:first-child{border-top:0;margin-top:-10px;margin-bottom:-10px}
            .mm-hist td,.mm-hist th{white-space:nowrap}
            """;
}
