package belanjawise;

/**
 * A person who can log in. Abstract parent of AdminUser and MemberUser:
 * after login the program calls runMenu(app) and each role shows its own menu (polymorphism).
 */
public abstract class User {

    private final String username;
    private String passwordHash;

    /**
     * @param passwordHash the stored hash, from PasswordUtil.hashSecure() (or an older PasswordUtil.hash())
     */
    protected User(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
    }

    /** Login name. */
    public String getUsername() {
        return username;
    }

    /** SHA-256 hex of the password. The plain password is never stored. */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** Replaces the stored hash (used by "Change password"). */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /** True if the plain password matches the stored hash. */
    public boolean checkPassword(String plain) {
        return PasswordUtil.verify(plain, passwordHash);
    }

    /** "ADMIN" or "MEMBER". */
    public abstract String getRole();

    /** Shows this role's menu until the user logs out. */
    public abstract void runMenu(App app);
}
