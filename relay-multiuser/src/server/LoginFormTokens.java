package server;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

final class LoginFormTokens {
    private static final Duration LIFETIME = Duration.ofMinutes(15);
    private static final int MAX_PENDING = 4096;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> pending = new LinkedHashMap<>();

    synchronized String issue() {
        Instant now = Instant.now();
        pending.values().removeIf(expiry -> !expiry.isAfter(now));
        if (pending.size() >= MAX_PENDING) {
            Iterator<String> oldest = pending.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        pending.put(token, now.plus(LIFETIME));
        return token;
    }

    synchronized boolean consume(String token) {
        if (token == null) {
            return false;
        }
        Instant expiry = pending.remove(token);
        return expiry != null && expiry.isAfter(Instant.now());
    }
}