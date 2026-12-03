package belanjawise;

/** All users, kept in a plain User[] array with a counter. (Task 2, Person A) */
public class UserStore {

    /** Adds a user. Returns false if the username already exists (case-insensitive). */
    public boolean add(User user) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Finds a user by name (case-insensitive), or null. */
    public User find(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Removes a user. Returns false if not found. */
    public boolean delete(String username) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** Number of users. */
    public int size() {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** The user at position index (0 to size()-1). */
    public User get(int index) {
        throw new UnsupportedOperationException("TODO Task 2");
    }

    /** How many users have this role ("ADMIN" or "MEMBER"). */
    public int countByRole(String role) {
        throw new UnsupportedOperationException("TODO Task 2");
    }
}
