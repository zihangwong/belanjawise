package belanjawise;

/** All users, kept in a plain User[] array with a counter. (Task 2, Person A) */
public class UserStore {

    private User[] users = new User[100];
    private int count = 0;

    /** Adds a user. Returns false if the username already exists (case-insensitive). */
    public boolean add(User user) {
        if (find(user.getUsername()) != null) {
            return false;
        }
        if (count == users.length) {
            User[] bigger = new User[users.length * 2];
            for (int i = 0; i < count; i++) {
                bigger[i] = users[i];
            }
            users = bigger;
        }
        users[count] = user;
        count++;
        return true;
    }

    /** Finds a user by name (case-insensitive), or null. */
    public User find(String username) {
        int index = indexOf(username);
        return index < 0 ? null : users[index];
    }

    /** Removes a user. Returns false if not found. */
    public boolean delete(String username) {
        int index = indexOf(username);
        if (index < 0) {
            return false;
        }
        for (int i = index; i < count - 1; i++) {
            users[i] = users[i + 1];
        }
        count--;
        users[count] = null;
        return true;
    }

    /** Number of users. */
    public int size() {
        return count;
    }

    /** The user at position index (0 to size()-1). */
    public User get(int index) {
        return users[index];
    }

    /** How many users have this role ("ADMIN" or "MEMBER"). */
    public int countByRole(String role) {
        int total = 0;
        for (int i = 0; i < count; i++) {
            if (users[i].getRole().equals(role)) {
                total++;
            }
        }
        return total;
    }

    /** Position of the user with this name (case-insensitive), or -1. */
    private int indexOf(String username) {
        for (int i = 0; i < count; i++) {
            if (users[i].getUsername().equalsIgnoreCase(username)) {
                return i;
            }
        }
        return -1;
    }
}
