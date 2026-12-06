package belanjawise;

/** A normal user: records spending and income, sets budgets, gets reports and AI advice. (Task 3, Person B) */
public class MemberUser extends User {

    /** @param passwordHash SHA-256 hex from PasswordUtil.hash() */
    public MemberUser(String username, String passwordHash) {
        super(username, passwordHash);
    }

    @Override
    public String getRole() {
        return "MEMBER";
    }

    /** Member menu: 1 Add expense, 2 Add income, 3 Paste TNG notification, 4 View a month, 5 Search,
     *  6 Delete, 7 Change category, 8 Set budget, 9 Monthly report, 10 AI advice, 11 Change password, 0 Logout. */
    @Override
    public void runMenu(App app) {
        while (true) {
            System.out.println();
            System.out.println("=== Member menu (" + getUsername() + ") ===");
            int choice = app.input().readMenuChoice(
                    "1) Add expense  2) Add income  3) Paste TNG notification  4) View a month"
                            + "  5) Search  6) Delete a transaction  7) Change category  8) Set budget"
                            + "  9) Monthly report  10) AI spending advice  11) Change password  0) Logout > ", 0, 11);
            if (choice == 0) {
                return;
            }
            if (choice == 1) {
                addExpense(app);
            } else if (choice == 2) {
                addIncome(app);
            } else if (choice == 3) {
                pasteTng(app);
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
            } else {
                changePassword(app);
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

    /** 3: parses a pasted TNG notification; a bad paste returns to the menu with its message. */
    private void pasteTng(App app) {
        System.out.println("Paste the TNG notification (one line, or empty to cancel):");
        String text = app.input().readNonEmpty("> ");
        try {
            ParsedNotification n = app.parser().parse(text);
            String date = app.input().readDate("Date (yyyy-MM-dd, blank = today): ");
            String merchant = n.getMerchant().isEmpty() ? "TNG" : n.getMerchant();
            if (n.getType().equals("EXPENSE")) {
                app.addExpense(this, merchant, n.getAmountSen(), date, "TNG");
            } else {
                Transaction t;
                if (n.getType().equals("INCOME")) {
                    t = new Income(app.transactions().nextId(), getUsername(), date,
                            n.getAmountSen(), n.getFixedCategory(), merchant, "TNG");
                } else {
                    t = new Transfer(app.transactions().nextId(), getUsername(), date,
                            n.getAmountSen(), n.getFixedCategory(), merchant, "TNG");
                }
                app.transactions().add(t);
                app.save();
                System.out.println("Saved: " + t.describe());
            }
        } catch (InvalidInputException e) {
            System.out.println(e.getMessage());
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

    /** 10: AI tips for the month, with a clear message when the AI is unavailable. */
    private void aiAdvice(App app) {
        String month = app.input().readMonth("Month (yyyy-MM, blank = this month): ");
        try {
            String advice = app.advisor().monthlyAdvice(getUsername(),
                    app.reports().monthSummaryForAi(getUsername(), month));
            System.out.println(advice);
        } catch (AIServiceException e) {
            System.out.println("AI advice is unavailable right now (" + e.getMessage()
                    + "). Your report above still shows where your money went.");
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
        setPasswordHash(PasswordUtil.hash(newPassword));
        app.save();
        System.out.println("Password changed.");
    }
}
