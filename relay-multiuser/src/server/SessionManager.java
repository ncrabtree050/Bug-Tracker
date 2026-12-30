package server;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import server.Models.User;

public final class SessionManager {
    public static final Duration LIFETIME = Duration.ofHours(8);
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public Session create(User user) {
        String id = token(32);
        Session session = new Session(id, token(32), user, Instant.now().plus(LIFETIME));
        sessions.put(id, session);
        return session;
    }

    public Session find(String id) {
        if (id == null) {
            return null;
        }
        Session session = sessions.get(id);
        if (session != null && session.expiresAt().isAfter(Instant.now()) && session.user().active()) {
            return session;
        }
        sessions.remove(id);
        return null;
    }

    public Session refresh(String id, User currentUser) {
        Session session = sessions.get(id);
        if (session == null) {
            return null;
        }
        Session refreshed = new Session(session.id(), session.csrfToken(), currentUser, session.expiresAt());
        sessions.put(id, refreshed);
        return refreshed;
    }

    public void revoke(String id) {
        if (id != null) {
            sessions.remove(id);
        }
    }

    public void revokeUser(long userId) {
        sessions.entrySet().removeIf(entry -> entry.getValue().user().id() == userId);
    }

    private String token(int bytes) {
        byte[] value = new byte[bytes];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    public record Session(String id, String csrfToken, User user, Instant expiresAt) { }
}