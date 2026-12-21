package com.vintact.vintact.config;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String username) {
        Attempt attempt = attempts.get(username);
        if (attempt == null) return false;
        if (attempt.lockedUntil != null && Instant.now().isBefore(attempt.lockedUntil)) return true;
        if (attempt.lockedUntil != null) attempts.remove(username);
        return false;
    }

    public void recordFailure(String username) { attempts.compute(username, (key, old) -> { Attempt next = old == null ? new Attempt() : old; next.failures++; if (next.failures >= MAX_FAILURES) next.lockedUntil = Instant.now().plus(LOCK_DURATION); return next; }); }
    public void clear(String username) { attempts.remove(username); }
    private static final class Attempt { int failures; Instant lockedUntil; }
}
