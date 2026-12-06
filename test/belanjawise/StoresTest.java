package belanjawise;

/** Tests for Task 2 (Person A): PasswordUtil, UserStore, TransactionStore, BudgetStore, RuleStore. */
public class StoresTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        passwordHash();
        userStore();
        transactionStoreGrowsPastStartingSize();
        transactionStoreQueries();
        transactionStoreDelete();
        budgetStore();
        keywordRules();
        merchantRules();
        profileStore();
    }

    private static void profileStore() {
        ProfileStore profiles = new ProfileStore();
        Check.equal("income unset is 0", 0L, profiles.getIncome("ali"));
        profiles.setIncome("ali", 300000);
        profiles.setIncome("ALI", 350000);
        profiles.setIncome("bob", 200000);
        Check.equal("setIncome replaces (case-insensitive)", 2, profiles.size());
        Check.equal("getIncome newest", 350000L, profiles.getIncome("ali"));
        Check.isTrue("deleteForUser ali", profiles.deleteForUser("ali"));
        Check.equal("ali income gone", 0L, profiles.getIncome("ali"));
        Check.equal("bob kept", "bob", profiles.get(0).getUsername());
    }

    private static void passwordHash() {
        Check.equal("sha256 of admin123",
                "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9", PasswordUtil.hash("admin123"));
    }

    private static void userStore() {
        UserStore users = new UserStore();
        Check.isTrue("add ali", users.add(new MemberUser("ali", "h")));
        Check.isTrue("add ALI again is refused", !users.add(new MemberUser("ALI", "h")));
        Check.isTrue("add admin", users.add(new AdminUser("admin", "h")));
        Check.equal("find is case-insensitive", "ali", users.find("Ali").getUsername());
        Check.equal("countByRole MEMBER", 1, users.countByRole("MEMBER"));
        Check.equal("size", 2, users.size());
        Check.isTrue("delete ali", users.delete("ali"));
        Check.isTrue("ali gone", users.find("ali") == null);
        Check.isTrue("delete unknown is false", !users.delete("nobody"));
        Check.equal("admin moved to index 0", "admin", users.get(0).getUsername());
    }

    private static void transactionStoreGrowsPastStartingSize() {
        TransactionStore store = new TransactionStore();
        Check.equal("nextId on empty store", 1, store.nextId());
        for (int i = 1; i <= 250; i++) {
            store.add(new Expense(i, "ali", "2026-12-01", 100, "FOOD", "item " + i, "MANUAL"));
        }
        Check.equal("250 transactions kept", 250, store.size());
        Check.isTrue("findById 250 after growing", store.findById(250) != null);
        Check.equal("first one still there", "item 1", store.get(0).getDescription());
    }

    private static void transactionStoreQueries() {
        TransactionStore store = new TransactionStore();
        store.add(new Expense(1, "ali", "2026-12-01", 100, "FOOD", "Kopi", "MANUAL"));
        store.add(new Expense(2, "ali", "2026-11-30", 100, "FOOD", "November kopi", "MANUAL"));
        store.add(new Expense(3, "bob", "2026-12-02", 100, "FOOD", "Bob lunch", "MANUAL"));
        store.add(new Expense(4, "ali", "2026-12-05", 1250, "FOOD", "RESTORAN AH SENG", "TNG"));

        Transaction[] dec = store.forUserInMonth("ali", "2026-12");
        Check.equal("forUserInMonth size", 2, dec.length);
        Check.equal("forUserInMonth oldest first", 1, dec[0].getId());
        Check.equal("forUserInMonth second", 4, dec[1].getId());
        Check.equal("forUser size", 3, store.forUser("ali").length);
        Check.equal("inMonth covers all users", 3, store.inMonth("2026-12").length);

        Transaction[] found = store.search("ali", "ah seng");
        Check.equal("search finds one", 1, found.length);
        Check.equal("search finds restoran", "RESTORAN AH SENG", found[0].getDescription());
        Check.equal("search is per user", 0, store.search("bob", "ah seng").length);

        store.add(new Expense(300, "ali", "2026-12-06", 100, "FOOD", "x", "MANUAL"));
        Check.equal("nextId after id 300", 301, store.nextId());
    }

    private static void transactionStoreDelete() {
        TransactionStore store = new TransactionStore();
        for (int i = 1; i <= 5; i++) {
            store.add(new Expense(i, i == 3 ? "bob" : "ali", "2026-12-01", 100, "FOOD", "t" + i, "MANUAL"));
        }
        Check.isTrue("delete someone else's is refused", !store.delete(5, "someoneElse"));
        Check.isTrue("delete own", store.delete(5, "ali"));
        Check.isTrue("deleted one is gone", store.findById(5) == null);
        Check.equal("size after delete", 4, store.size());
        Check.equal("nextId keeps highest id ever", 6, store.nextId());
        Check.equal("deleteAllForUser ali", 3, store.deleteAllForUser("ali"));
        Check.equal("only bob left", "bob", store.get(0).getUsername());
        Check.equal("size after deleteAll", 1, store.size());
    }

    private static void budgetStore() {
        BudgetStore budgets = new BudgetStore();
        budgets.setLimit("ali", "FOOD", 30000);
        budgets.setLimit("ali", "FOOD", 50000);
        budgets.setLimit("bob", "FOOD", 10000);
        Check.equal("setLimit replaces", 2, budgets.size());
        Check.equal("getLimit newest value", 50000L, budgets.getLimit("ali", "FOOD"));
        Check.equal("getLimit unset is 0", 0L, budgets.getLimit("ali", "BILLS"));
        Check.equal("forUser ali", 1, budgets.forUser("ali").length);
        Check.equal("deleteAllForUser ali", 1, budgets.deleteAllForUser("ali"));
        Check.equal("bob's budget kept", 10000L, budgets.getLimit("bob", "FOOD"));
    }

    private static void keywordRules() {
        RuleStore rules = new RuleStore();
        Check.isTrue("addKeyword mamak", rules.addKeyword("mamak", "FOOD"));
        Check.isTrue("addKeyword MAMAK again is refused", !rules.addKeyword("MAMAK", "FOOD"));
        Check.equal("keyword stored upper-case", "MAMAK", rules.keywordAt(0).getKeyword());
        Check.equal("keywordCount", 1, rules.keywordCount());
        Check.isTrue("deleteKeyword is case-insensitive", rules.deleteKeyword("Mamak"));
        Check.equal("keywordCount after delete", 0, rules.keywordCount());
    }

    private static void merchantRules() {
        RuleStore rules = new RuleStore();
        rules.learn("ali", "RESTORAN AH SENG", "FOOD");
        rules.learn("ali", "RESTORAN AH SENG", "SHOPPING");
        rules.learn("bob", "RESTORAN AH SENG", "FOOD");
        Check.equal("learn replaces", 2, rules.merchantRuleCount());
        Check.equal("learnedCategory newest", "SHOPPING", rules.learnedCategory("ali", "RESTORAN AH SENG"));
        Check.isTrue("learnedCategory unknown is null", rules.learnedCategory("ali", "NOPE") == null);
        Check.equal("deleteAllForUser ali", 1, rules.deleteAllForUser("ali"));
        Check.equal("bob's rule kept", "FOOD", rules.learnedCategory("bob", "RESTORAN AH SENG"));
    }
}
