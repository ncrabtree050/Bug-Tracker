package server;

import java.net.InetAddress;
import java.net.InetSocketAddress;

public record ServerConfig(InetSocketAddress address, boolean secureCookie,
                           String databaseUrl, String databaseUser, String databasePassword) {
    static ServerConfig fromEnvironment() {
        String url = required("BUGTRACKER_DB_URL");
        if (!url.startsWith("jdbc:postgresql:")) {
            throw new IllegalArgumentException("BUGTRACKER_DB_URL must use the jdbc:postgresql: scheme.");
        }
        String user = required("BUGTRACKER_DB_USER");
        String password = required("BUGTRACKER_DB_PASSWORD");
        String bind = value("BUGTRACKER_BIND", "127.0.0.1");
        int port;
        try {
            port = Integer.parseInt(value("BUGTRACKER_PORT", "8080"));
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("BUGTRACKER_PORT must be between 1 and 65535.");
        }
        boolean secureCookie = Boolean.parseBoolean(value("BUGTRACKER_COOKIE_SECURE", "false"));
        try {
            InetAddress address = InetAddress.getByName(bind);
            if (!address.isLoopbackAddress()) {
                throw new IllegalArgumentException(
                        "BUGTRACKER_BIND must be loopback. Use a TLS reverse proxy for remote browser access.");
            }
            return new ServerConfig(new InetSocketAddress(address, port), secureCookie, url, user, password);
        } catch (java.net.UnknownHostException ex) {
            throw new IllegalArgumentException("BUGTRACKER_BIND is not a valid local address.", ex);
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Set the required environment variable " + name + ".");
        }
        return value;
    }

    private static String value(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}