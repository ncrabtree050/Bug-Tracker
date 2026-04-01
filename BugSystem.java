import java.util.ArrayList;

public class BugSystem {
    ArrayList<User> users = new ArrayList<>();

    public BugSystem() {
        users.add(new User("reporter", "Reporter"));
        users.add(new User("admin", "Admin"));
        users.add(new User("dev", "Developer"));
    }

    public User login(String username) {
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username)) {
                return u;
            }
        }
        return null;
    }
}
