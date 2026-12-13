package com.pratham.ticketing.auth;

import com.pratham.ticketing.common.TooManyRequestsException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Slows down password guessing: after {@value #MAX_FAILURES} failed sign-ins for one email from one client
 * address within {@link #WINDOW}, that pair must wait until the oldest failure leaves the window.
 * Keyed by email <em>and</em> address, so an attacker can't lock the real owner out from elsewhere.
 * Each call commits on its own, so a failure is recorded even though the login request then fails.
 */
@Component
class LoginThrottle {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final JdbcTemplate jdbc;
    private final Clock clock;

    LoginThrottle(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    void requireAllowed(String email, String clientIp) {
        Instant now = clock.instant();
        record Recent(int count, Timestamp oldest) {
        }
        Recent recent = jdbc.queryForObject("""
                SELECT count(*), min(failed_at) FROM login_failures
                WHERE email = ? AND client_ip = ? AND failed_at > ?""",
                (rs, row) -> new Recent(rs.getInt(1), rs.getTimestamp(2)),
                email, clientIp, Timestamp.from(now.minus(WINDOW)));
        if (recent != null && recent.count() >= MAX_FAILURES) {
            Duration wait = Duration.between(now, recent.oldest().toInstant().plus(WINDOW));
            long minutes = Math.max(1, (wait.toSeconds() + 59) / 60);
            throw new TooManyRequestsException(
                    "Too many failed sign-in attempts. Try again in " + minutes + (minutes == 1 ? " minute." : " minutes."),
                    wait);
        }
    }

    void recordFailure(String email, String clientIp) {
        Instant now = clock.instant();
        jdbc.update("INSERT INTO login_failures (email, client_ip, failed_at) VALUES (?, ?, ?)",
                email, clientIp, Timestamp.from(now));
        jdbc.update("DELETE FROM login_failures WHERE failed_at < ?", Timestamp.from(now.minus(WINDOW)));
    }

    void clear(String email, String clientIp) {
        jdbc.update("DELETE FROM login_failures WHERE email = ? AND client_ip = ?", email, clientIp);
    }
}
