package repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import model.User;

public class UserRepository {
    private final List<User> users;

    public UserRepository() {
        users = new ArrayList<>();
        seedUsers();
    }

    private void seedUsers() {
        users.add(new User("reporter", "Reporter"));
        users.add(new User("admin", "Admin"));
        users.add(new User("dev", "Developer"));
    }

    public User findByUsername(String username) {
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(username)) {
                return user;
            }
        }
        return null;
    }

    public boolean developerExists(String username) {
        User user = findByUsername(username);
        return user != null && user.getRole().equalsIgnoreCase("Developer");
    }

    public List<User> getAllUsers() {
        return Collections.unmodifiableList(users);
    }
}
