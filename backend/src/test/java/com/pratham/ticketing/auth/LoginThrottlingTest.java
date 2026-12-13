package com.pratham.ticketing.auth;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Password guessing is slowed down: 5 failed sign-ins for one email from one address within 15 minutes
 * block further attempts from that address for that email until the window has passed.
 */
@DisplayName("Feature: repeated failed sign-ins are throttled")
class LoginThrottlingTest extends IntegrationTest {

    static final String ATTACKER = "203.0.113.7";
    static final String OWNER = "198.51.100.20";

    @BeforeEach
    void anAccount() throws Exception {
        register("Asha Rao", "asha@example.com", "s3cret-pass");
    }

    @Test
    void after_five_failures_even_the_right_password_is_refused_with_a_time_to_wait() throws Exception {
        failFiveTimes("asha@example.com", ATTACKER);

        loginFrom(ATTACKER, "asha@example.com", "s3cret-pass")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", matchesPattern("\\\\d+")))
                .andExpect(jsonPath("$.detail").value("Too many failed sign-in attempts. Try again in 15 minutes."));
    }

    @Test
    void four_failures_are_still_allowed_a_fifth_try() throws Exception {
        for (int i = 0; i < 4; i++) {
            loginFrom(ATTACKER, "asha@example.com", "wrong-" + i).andExpect(status().isUnauthorized());
        }
        loginFrom(ATTACKER, "asha@example.com", "s3cret-pass").andExpect(status().isOk());
    }

    @Test
    void the_owner_signing_in_from_another_address_is_not_locked_out() throws Exception {
        failFiveTimes("asha@example.com", ATTACKER);

        loginFrom(OWNER, "asha@example.com", "s3cret-pass").andExpect(status().isOk());
    }

    @Test
    void a_successful_sign_in_clears_the_earlier_failures() throws Exception {
        for (int i = 0; i < 4; i++) {
            loginFrom(OWNER, "asha@example.com", "typo-" + i);
        }
        loginFrom(OWNER, "asha@example.com", "s3cret-pass").andExpect(status().isOk());
        for (int i = 0; i < 4; i++) {
            loginFrom(OWNER, "asha@example.com", "typo-again-" + i);
        }

        loginFrom(OWNER, "asha@example.com", "s3cret-pass").andExpect(status().isOk());
    }

    @Test
    void failures_older_than_fifteen_minutes_no_longer_count() throws Exception {
        Timestamp sixteenMinutesAgo = Timestamp.from(Instant.now().minus(16, ChronoUnit.MINUTES));
        for (int i = 0; i < 5; i++) {
            jdbc.update("INSERT INTO login_failures (email, client_ip, failed_at) VALUES (?, ?, ?)",
                    "asha@example.com", ATTACKER, sixteenMinutesAgo);
        }

        loginFrom(ATTACKER, "asha@example.com", "s3cret-pass").andExpect(status().isOk());
    }

    @Test
    void unknown_emails_are_throttled_the_same_way_so_the_limit_reveals_nothing() throws Exception {
        failFiveTimes("nobody@example.com", ATTACKER);

        loginFrom(ATTACKER, "nobody@example.com", "anything").andExpect(status().isTooManyRequests());
    }

    @Test
    void email_letter_case_does_not_give_extra_attempts() throws Exception {
        failFiveTimes("asha@example.com", ATTACKER);

        loginFrom(ATTACKER, "ASHA@Example.com", "s3cret-pass").andExpect(status().isTooManyRequests());
    }

    private void failFiveTimes(String email, String address) throws Exception {
        for (int i = 0; i < 5; i++) {
            loginFrom(address, email, "wrong-" + i).andExpect(status().isUnauthorized());
        }
    }

    private ResultActions loginFrom(String address, String email, String password) throws Exception {
        return send(post("/api/auth/login").with(request -> {
            request.setRemoteAddr(address);
            return request;
        }), Map.of("email", email, "password", password));
    }
}
