package repository;

import java.util.ArrayList;
import java.util.List;
import model.User;

public class UserRepository {
    private final List<User> users = new ArrayList<>();

    public UserRepository() {
        users.add(new User("reporter01", "123", "Reporter", "Reporter01"));
        users.add(new User("admin01", "123", "Admin", "Admin01"));
        users.add(new User("teesee23", "123", "Developer", "Teesee23"));
        users.add(new User("dev02", "123", "Developer", "Dev02"));
    }

    public User findByUsername(String username) {
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(username)) {
                return user;
            }
        }
        return null;
    }

    public User findByCredentials(String username, String password) {
        User user = findByUsername(username);
        if (user == null) {
            return null;
        }
        if (!user.getPassword().equals(password)) {
            return null;
        }
        return user;
    }

    public boolean developerExists(String username) {
        User user = findByUsername(username);
        return user != null && user.getRole().equalsIgnoreCase("Developer");
    }

    public List<User> findDevelopers() {
        List<User> developers = new ArrayList<>();
        for (User user : users) {
            if (user.getRole().equalsIgnoreCase("Developer")) {
                developers.add(user);
            }
        }
        return developers;
    }
}
