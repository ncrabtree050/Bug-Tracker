package tests;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;
import server.AccountService;
import server.IssueService;
import server.Models.Issue;
import server.Models.Role;
import server.Models.User;
import server.PasswordHasher;
import server.ServerConfig;
import server.WebApp;

public final class SyntheticLoginServer {
    private static final char[] SYNTHETIC_PASSWORD = "synthetic-only-test-value".toCharArray();
    private static final User SYNTHETIC_USER = new User(901, "synthetic_admin", "Synthetic Admin", Role.REPORTER, true);

    private SyntheticLoginServer() {
    }

    public static void main(String[] args) throws Exception {
        AccountService fakeAccounts = new AccountService(null, new PasswordHasher()) {
            @Override
            public User authenticate(String username, char[] password) {
                return SYNTHETIC_USER.username().equals(username) && Arrays.equals(password, SYNTHETIC_PASSWORD)
                        ? SYNTHETIC_USER : null;
            }

            @Override
            public User currentUser(long id) {
                return id == SYNTHETIC_USER.id() ? SYNTHETIC_USER : null;
            }
        };
        IssueService fakeIssues = new IssueService(null) {
            @Override
            public List<Issue> list(User user, String query, String status, String sort, String direction) {
                return List.of();
            }
        };
        InetSocketAddress address = new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0);
        ServerConfig config = new ServerConfig(address, false,
                "jdbc:postgresql://127.0.0.1:1/synthetic_test", "synthetic", "synthetic");
        HttpServer server = new WebApp(config, fakeAccounts, fakeIssues).createServer(address);
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0)));
        System.out.println("Synthetic browser test server ready at http://127.0.0.1:" + server.getAddress().getPort());
    }
}
