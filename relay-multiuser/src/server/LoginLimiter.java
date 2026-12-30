package server;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public final class LoginLimiter {
    private static final int MAX_FAILURES = 10;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private final Map<String, Bucket> buckets = new HashMap<>();

    public synchronized boolean isBlocked(String client) {
        Bucket bucket = buckets.get(client);
        if (bucket == null || bucket.startedAt().plus(WINDOW).isBefore(Instant.now())) {
            buckets.remove(client);
            return false;
        }
        return bucket.failures() >= MAX_FAILURES;
    }

    public synchronized void failed(String client) {
        Instant now = Instant.now();
        Bucket bucket = buckets.get(client);
        if (bucket == null || bucket.startedAt().plus(WINDOW).isBefore(now)) {
            buckets.put(client, new Bucket(now, 1));
        } else {
            buckets.put(client, new Bucket(bucket.startedAt(), bucket.failures() + 1));
        }
    }

    public synchronized void succeeded(String client) {
        buckets.remove(client);
    }

    private record Bucket(Instant startedAt, int failures) { }
}