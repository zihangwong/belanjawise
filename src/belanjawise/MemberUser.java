package belanjawise;

/** A normal user: records spending and income, sets budgets, gets reports and AI advice. (Task 3, Person B) */
public class MemberUser extends User {

    /** @param passwordHash the stored hash from PasswordUtil.hashSecure() (older SHA-256 hashes still work) */
    public MemberUser(String username, String passwordHash) {
        super(username, passwordHash);
    }

    @Override
    public String getRole() {
        return "MEMBER";
    }

    /** Member menu: 1 Add expense, 2 Add income, 3 Paste notification, 4 View a month, 5 Search,
     *  6 Delete, 7 Change category, 8 Set budget, 9 Monthly report, 10 AI advice, 11 Change password,
     *  12 Import notifications from inbox.txt, 13 Set monthly income, 0 Logout. */
    @Override
    public void runMenu(App app) {
        while (true) {
            System.out.println();
            System.out.println("=== Member menu (" + getUsername() + ") ===");
            int choice = app.input().readMenuChoice(
                    "1) Add expense  2) Add income  3) Paste notification  4) View a month"
                            + "  5) Search  6) Delete a transaction  7) Change category  8) Set budget"
                            + "  9) Monthly report  10) AI spending advice  11) Change password"
                            + "  12) Import notifications from data/inbox.txt  13) Set monthly income"
                            + "  0) Logout > ", 0, 13);
            if (choice == 0) {
                return;
            }
            if (choice == 1) {
                addExpense(app);
            } else if (choice == 2) {
                addIncome(app);
            } else if (choice == 3) {
                pasteNotification(app);
            } else if (choice == 4) {
                viewMonth(app);
            } else if (choice == 5) {
                search(app);
            } else if (choice == 6) {
                deleteTransaction(app);
            } else if (choice == 7) {
                changeCategory(app);
            } else if (choice == 8) {
                setBudget(app);
            } else if (choice == 9) {
                monthlyReport(app);
            } else if (choice == 10) {
                aiAdvice(app);
            } else if (choice == 11) {
                changePassword(app);
            } else if (choice == 12) {
                importInbox(app);
            } else {
                setMonthlyIncome(app);
            }
        }
    }

    /** 1: description, then amount, then date; the category comes from App.addExpense. */
    private void addExpense(App app) {
        String description = app.input().readNonEmpty("Description: ");
        long amountSen = app.input().readMoney("Amount (e.g. RM12.50): ");
        String date = app.input().readDate("Date (yyyy-MM-dd, blank = today): ");
        app.addExpense(this, description, amountSen, date, "MANUAL");
    }

    /** 2: records money received under a chosen income category. */
    private void addIncome(App app) {
        String description = app.input().readNonEmpty("Description: ");
        long amountSen = app.input().readMoney("Amount (e.g. RM100): ");
        String date = app.input().readDate("Date (yyyy-MM-dd, blank = today): ");
        String category = app.input().readCategory("Category: ", Category.INCOME);
        Income income = new Income(app.transactions().nextId(), getUsername(), date,
                amountSen, category, description, "MANUAL");
        app.transactions().add(income);
        app.save();
        System.out.println("Income saved: " + income.describe());
    }

    /** 3: parses a pasted notification from any app; a bad paste returns to the menu with its message. */
    private void pasteNotification(App app) {
        System.out.println("Paste the payment notification (one line, or empty to cancel):");
        String text = app.input().readNonEmpty("> ");
        try {
            ParsedNotification n = app.notifications().read(text);
            String date = app.input().readDate("Date (yyyy-MM-dd, blank = today): ");
            storeNotification(app, n, date);
        } catch (InvalidInputException e) {
            System.out.println(e.getMessage());
        }
    }

    /** Stores one parsed notification as an expense, income or transfer, with the app as its source. */
    private void storeNotification(App app, ParsedNotification n, String date) {
        String merchant = n.getMerchant().isEmpty() ? PaymentApp.label(n.getApp()) : n.getMerchant();
        if (n.getType().equals("EXPENSE")) {
            app.addExpense(this, merchant, n.getAmountSen(), date, n.getApp());
        } else {
            Transaction t;
            if (n.getType().equals("INCOME")) {
                t = new Income(app.transactions().nextId(), getUsername(), date,
                        n.getAmountSen(), n.getFixedCategory(), merchant, n.getApp());
            } else {
                t = new Transfer(app.transactions().nextId(), getUsername(), date,
                        n.getAmountSen(), n.getFixedCategory(), merchant, n.getApp());
            }
            app.transactions().add(t);
            app.save();
            System.out.println("Saved: " + t.describe());
        }
    }

    /** 4: shows one month's transactions. */
    private void viewMonth(App app) {
        String month = app.input().readMonth("Month (yyyy-MM, blank = this month): ");
        Transaction[] list = app.transactions().forUserInMonth(getUsername(), month);
        System.out.println("Transactions in " + month + ":");
        for (int i = 0; i < list.length; i++) {
            System.out.println("  " + list[i].describe());
        }
    }

    /** 5: searches this user's transactions by keyword. */
    private void search(App app) {
        String keyword = app.input().readNonEmpty("Search for: ");
        Transaction[] list = app.transactions().search(getUsername(), keyword);
        System.out.println("Found " + list.length + ":");
        for (int i = 0; i < list.length; i++) {
            System.out.println("  " + list[i].describe());
        }
    }

    /** 6: deletes one of this user's own transactions by id. */
    private void deleteTransaction(App app) {
        int id = app.input().readMenuChoice("Transaction id to delete: ", 1, Integer.MAX_VALUE);
        if (app.transactions().delete(id, getUsername())) {
            app.save();
            System.out.println("Deleted #" + id + ".");
        } else {
            System.out.println("No transaction #" + id + " of yours.");
        }
    }

    /** 7: corrects the category of one transaction; the correction is learned. */
    private void changeCategory(App app) {
        int id = app.input().readMenuChoice("Transaction id: ", 1, Integer.MAX_VALUE);
        Transaction t = app.transactions().findById(id);
        if (t == null || !t.getUsername().equals(getUsername())) {
            System.out.println("No transaction #" + id + " of yours.");
            return;
        }
        String[] codes = Category.isIncomeCategory(t.getCategory()) ? Category.INCOME : Category.EXPENSE;
        String category = app.input().readCategory("New category: ", codes);
        t.setCategory(category);
        app.classifier().learn(getUsername(), t.getDescription(), category);
        app.save();
        System.out.println("Category changed and remembered for next time.");
    }

    /** 8: sets a monthly limit for one expense category. */
    private void setBudget(App app) {
        String category = app.input().readCategory("Category: ", Category.EXPENSE);
        long limitSen = app.input().readMoney("Monthly limit (e.g. RM500): ");
        app.budgets().setLimit(getUsername(), category, limitSen);
        app.save();
        System.out.println("Budget set: " + Category.label(category) + " " + Money.format(limitSen) + " per month.");
    }

    /** 9: prints the monthly report and saves it to data/reports. */
    private void monthlyReport(App app) {
        String month = app.input().readMonth("Month (yyyy-MM, blank = this month): ");
        String report = app.reports().monthlyReport(getUsername(), month);
        System.out.println(report);
        String path = app.files().saveReport(getUsername() + "_" + month + ".txt", report);
        System.out.println("Report saved to " + path);
    }

    /** 10: AI tips for the month (including savings tips when an income is set);
     *  when the AI is unavailable, rule-based tips are shown after the fallback line. */
    private void aiAdvice(App app) {
        String month = app.input().readMonth("Month (yyyy-MM, blank = this month): ");
        long incomeSen = app.profiles().getIncome(getUsername());
        try {
            String advice = app.advisor().monthlyAdvice(getUsername(),
                    app.reports().monthSummaryForAi(getUsername(), month), incomeSen);
            System.out.println(advice);
        } catch (AIServiceException e) {
            System.out.println("AI advice is unavailable right now (" + e.getMessage()
                    + "). Your report above still shows where your money went.");
            System.out.println(AdviceRules.basicAdvice(
                    app.transactions().forUserInMonth(getUsername(), month), incomeSen));
        }
    }

    /** 11: changes the password after checking the old one. */
    private void changePassword(App app) {
        String oldPassword = app.input().readNonEmpty("Current password: ");
        if (!checkPassword(oldPassword)) {
            System.out.println("Wrong password.");
            return;
        }
        String newPassword = app.input().readNonEmpty("New password: ");
        setPasswordHash(PasswordUtil.hashSecure(newPassword));
        app.save();
        System.out.println("Password changed.");
    }

    /** 12: imports every notification in data/inbox.txt, one line of result each, then empties the file. */
    private void importInbox(App app) {
        String[] blocks = app.files().readInbox();
        if (blocks.length == 0) {
            System.out.println("The inbox is empty.");
            return;
        }
        String date = app.input().readDate("Date for the imported notifications (yyyy-MM-dd, blank = today): ");
        int imported = 0;
        int skipped = 0;
        for (int i = 0; i < blocks.length; i++) {
            try {
                ParsedNotification n = app.notifications().read(blocks[i]);
                storeNotification(app, n, date);
                imported++;
            } catch (InvalidInputException e) {
                System.out.println("Skipped: " + e.getMessage());
                skipped++;
            }
        }
        System.out.println("Imported " + imported + ", skipped " + skipped);
        app.files().clearInbox();
        app.save();
    }

    /** 13: sets or changes the monthly income used for savings tips. */
    private void setMonthlyIncome(App app) {
        long incomeSen = app.input().readIncomeSen("Monthly income in RM (optional, press Enter to skip): ");
        if (incomeSen > 0) {
            app.profiles().setIncome(getUsername(), incomeSen);
            app.save();
            System.out.println("Monthly income set to " + Money.format(incomeSen) + ".");
        } else {
            System.out.println("Income unchanged.");
        }
    }
}
