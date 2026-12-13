package com.pratham.ticketing.booking;

import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Feature: many users race for the last seats")
class ConcurrentBookingTest extends IntegrationTest {

    @Autowired
    BookingService bookingService;

    @Test
    void twenty_users_booking_the_last_five_seats_at_once_never_oversell() throws Exception {
        var body = event("LAST-SEATS");
        body.put("seatsAvailable", 5);
        long eventId = createEvent(adminToken(), body);
        List<Long> userIds = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            userToken("racer" + i + "@example.com");
            userIds.add(jdbc.queryForObject("SELECT id FROM users WHERE email = ?", Long.class,
                    "racer" + i + "@example.com"));
        }

        CountDownLatch startTogether = new CountDownLatch(1);
        List<Callable<Boolean>> attempts = userIds.stream().<Callable<Boolean>>map(userId -> () -> {
            startTogether.await();
            try {
                bookingService.book(userId, eventId, 1, null);
                return true;
            } catch (ConflictException soldOut) {
                return false;
            }
        }).toList();

        int succeeded = 0;
        try (ExecutorService pool = Executors.newFixedThreadPool(userIds.size())) {
            List<Future<Boolean>> results = attempts.stream().map(pool::submit).toList();
            startTogether.countDown();
            for (Future<Boolean> result : results) {
                succeeded += result.get() ? 1 : 0;
            }
        }

        assertThat(succeeded).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT seats_available FROM events WHERE id = ?", Integer.class, eventId))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM bookings", Integer.class)).isEqualTo(5);
    }
}
