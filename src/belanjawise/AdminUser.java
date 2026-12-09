package belanjawise;

/** An administrator: manages users and keyword rules, sees system reports and the AI log. (Task 3, Person B) */
public class AdminUser extends User {

    /** @param passwordHash the stored hash from PasswordUtil.hashSecure() (older SHA-256 hashes still work) */
    public AdminUser(String username, String passwordHash) {
        super(username, passwordHash);
    }

    @Override
    public String getRole() {
        return "ADMIN";
    }

    /** Admin menu: 1 List users, 2 Delete user, 3 List keywords, 4 Add keyword, 5 Delete keyword,
     *  6 System report, 7 View AI log, 0 Logout. */
    @Override
    public void runMenu(App app) {
        while (true) {
            System.out.println();
            System.out.println("=== Admin menu (" + getUsername() + ") ===");
            int choice = app.input().readMenuChoice(
                    "1) List users  2) Delete user  3) List keyword rules  4) Add keyword rule"
                            + "  5) Delete keyword rule  6) System report  7) View AI log  0) Logout > ", 0, 7);
            if (choice == 0) {
                return;
            }
            if (choice == 1) {
                listUsers(app);
            } else if (choice == 2) {
                deleteUser(app);
            } else if (choice == 3) {
                listKeywords(app);
            } else if (choice == 4) {
                addKeyword(app);
            } else if (choice == 5) {
                deleteKeyword(app);
            } else if (choice == 6) {
                systemReport(app);
            } else {
                viewAiLog(app);
            }
        }
    }

    /** Shows every account with its role. */
    private void listUsers(App app) {
        System.out.println("Users:");
        for (int i = 0; i < app.users().size(); i++) {
            User u = app.users().get(i);
            System.out.println("  " + u.getUsername() + " (" + u.getRole() + ")");
        }
    }

    /** Deletes a user and all their data (transactions, budgets, rules, profile);
     *  the logged-in admin cannot delete itself. */
    private void deleteUser(App app) {
        String username = app.input().readNonEmpty("Username to delete: ");
        if (username.equalsIgnoreCase(getUsername())) {
            System.out.println("You cannot delete your own account.");
            return;
        }
        if (app.users().find(username) == null) {
            System.out.println("No such user.");
            return;
        }
        app.transactions().deleteAllForUser(username);
        app.budgets().deleteAllForUser(username);
        app.rules().deleteAllForUser(username);
        app.profiles().deleteForUser(username);
        app.users().delete(username);
        app.save();
        System.out.println("Deleted " + username + " and all their data.");
    }

    /** Lists the shared keyword rules. */
    private void listKeywords(App app) {
        System.out.println("Keyword rules:");
        for (int i = 0; i < app.rules().keywordCount(); i++) {
            KeywordRule r = app.rules().keywordAt(i);
            System.out.println("  " + r.getKeyword() + " -> " + Category.label(r.getCategory()));
        }
    }

    /** Adds one keyword rule. */
    private void addKeyword(App app) {
        String keyword = app.input().readNonEmpty("Keyword: ");
        String category = app.input().readCategory("Category: ", Category.EXPENSE);
        if (app.rules().addKeyword(keyword, category)) {
            app.save();
            System.out.println("Keyword rule added.");
        } else {
            System.out.println("That keyword already exists.");
        }
    }

    /** Deletes one keyword rule. */
    private void deleteKeyword(App app) {
        String keyword = app.input().readNonEmpty("Keyword to delete: ");
        if (app.rules().deleteKeyword(keyword)) {
            app.save();
            System.out.println("Keyword rule deleted.");
        } else {
            System.out.println("No such keyword rule.");
        }
    }

    /** Prints the system report for a month and saves it to data/reports. */
    private void systemReport(App app) {
        String month = app.input().readMonth("Month (yyyy-MM, blank = this month): ");
        String report = app.reports().systemReport(month);
        System.out.println(report);
        String path = app.files().saveReport("system_" + month + ".txt", report);
        app.save();
        System.out.println("Report saved to " + path);
    }

    /** Shows the AI log. */
    private void viewAiLog(App app) {
        System.out.println(app.files().readAiLog());
    }
}
