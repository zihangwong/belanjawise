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
        throw new UnsupportedOperationException("TODO Task 3");
    }
}
