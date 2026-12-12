package com.pratham.ticketing.booking;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a booking never waits forever on a busy event")
class BusyEventTest extends IntegrationTest {

    @Autowired
    TransactionTemplate transaction;

    @Test
    void when_the_event_stays_locked_too_long_the_user_is_told_to_retry() throws Exception {
        long eventId = createEvent(adminToken(), event("BUSY-01"));
        String asha = userToken("asha@example.com");
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> slowTransaction = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(tx -> {
            jdbc.queryForList("SELECT id FROM events WHERE id = ? FOR UPDATE", eventId);
            locked.countDown();
            awaitAtMost(release, 8); // releases on its own, so a missing timeout fails the test instead of hanging it
        }));
        awaitAtMost(locked, 8);

        long started = System.nanoTime();
        try {
            send(post("/api/events/" + eventId + "/book").header("Authorization", bearer(asha)), Map.of("tickets", 1))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(header().string("Retry-After", "2"))
                    .andExpect(jsonPath("$.detail").value("This event is very busy right now. Please try again."));
        } finally {
            release.countDown();
            slowTransaction.join();
        }

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(5));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM bookings", Integer.class)).isZero();
    }

    private static void awaitAtMost(CountDownLatch latch, int seconds) {
        try {
            latch.await(seconds, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
