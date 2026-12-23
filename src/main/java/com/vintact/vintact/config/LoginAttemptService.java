package com.vintact.vintact.config;

import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import java.time.Duration;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.List;

@Service
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private final JdbcTemplate jdbc;

    public LoginAttemptService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean isBlocked(String username) {
        List<Timestamp> locks = jdbc.query("SELECT locked_until FROM login_attempts WHERE username=?", (rs, row) -> rs.getTimestamp(1), username);
        return !locks.isEmpty() && locks.get(0) != null && Instant.now().isBefore(locks.get(0).toInstant());
    }

    public void recordFailure(String username) {
        Instant lockedUntil = Instant.now().plus(LOCK_DURATION);
        int updated = jdbc.update("UPDATE login_attempts SET failures=failures+1, locked_until=CASE WHEN failures+1>=? THEN ? ELSE locked_until END, updated_at=CURRENT_TIMESTAMP WHERE username=?",
                MAX_FAILURES, Timestamp.from(lockedUntil), username);
        if (updated == 0) {
            try {
                jdbc.update("INSERT INTO login_attempts(username,failures,locked_until) VALUES(?,?,NULL)", username, 1);
            } catch (DuplicateKeyException ignored) {
                recordFailure(username);
            }
        }
    }

    public void clear(String username) { jdbc.update("DELETE FROM login_attempts WHERE username=?", username); }
}
