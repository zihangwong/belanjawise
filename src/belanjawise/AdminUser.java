package belanjawise;

/** An administrator: manages users and keyword rules, sees system reports and the AI log. (Task 3, Person B) */
public class AdminUser extends User {

    /** @param passwordHash SHA-256 hex from PasswordUtil.hash() */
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
        throw new UnsupportedOperationException("TODO Task 3");
    }
}
