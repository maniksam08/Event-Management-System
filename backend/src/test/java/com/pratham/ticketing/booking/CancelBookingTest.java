package com.pratham.ticketing.booking;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a user cancels a booking")
class CancelBookingTest extends IntegrationTest {

    @Autowired
    BookingService bookingService;

    String asha;
    long concert;    // 500 seats
    long bookingId;  // asha's 3 tickets, so 497 seats left

    @BeforeEach
    void ashaHasBookedThreeTickets() throws Exception {
        concert = createEvent(adminToken(), event("ARJ-DEL-01"));
        asha = userToken("asha@example.com");
        String booked = send(post("/api/events/" + concert + "/book").header("Authorization", bearer(asha)),
                Map.of("tickets", 3)).andReturn().getResponse().getContentAsString();
        bookingId = json.readTree(booked).get("id").asLong();
    }

    @Test
    void cancelling_marks_the_booking_cancelled_and_returns_the_tickets() throws Exception {
        cancel(asha, bookingId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt", notNullValue()))
                .andExpect(jsonPath("$.cancellable").value(false));

        assertThat(seatsLeft()).isEqualTo(500);
    }

    @Test
    void another_user_cannot_cancel_it() throws Exception {
        cancel(userToken("ravi@example.com"), bookingId)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You can only cancel your own bookings"));

        assertThat(statusOfBooking()).isEqualTo("CONFIRMED");
        assertThat(seatsLeft()).isEqualTo(497);
    }

    @Test
    void a_booking_cannot_be_cancelled_twice() throws Exception {
        cancel(asha, bookingId);

        cancel(asha, bookingId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This booking is already cancelled"));
        assertThat(seatsLeft()).isEqualTo(500);
    }

    @Test
    void a_booking_cannot_be_cancelled_once_the_event_has_started() throws Exception {
        jdbc.update("UPDATE events SET starts_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(1, ChronoUnit.MINUTES)), concert);

        cancel(asha, bookingId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("This event has already started, so the booking can no longer be cancelled"));
        assertThat(statusOfBooking()).isEqualTo("CONFIRMED");
    }

    @Test
    void cancelling_an_unknown_booking_is_not_found() throws Exception {
        cancel(asha, 999999)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Booking 999999 not found"));
    }

    @Test
    void an_anonymous_visitor_cannot_cancel() throws Exception {
        mvc.perform(post("/api/bookings/" + bookingId + "/cancel")).andExpect(status().isUnauthorized());
    }

    @Test
    void two_simultaneous_cancellations_return_the_tickets_only_once() throws Exception {
        long ashaId = jdbc.queryForObject("SELECT id FROM users WHERE email = 'asha@example.com'", Long.class);
        CountDownLatch startTogether = new CountDownLatch(1);
        Callable<Boolean> attempt = () -> {
            startTogether.await();
            try {
                bookingService.cancel(ashaId, bookingId);
                return true;
            } catch (RuntimeException alreadyCancelled) {
                return false;
            }
        };

        int succeeded = 0;
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> results = List.of(pool.submit(attempt), pool.submit(attempt));
            startTogether.countDown();
            for (Future<Boolean> result : results) {
                succeeded += result.get() ? 1 : 0;
            }
        }

        assertThat(succeeded).isEqualTo(1);
        assertThat(seatsLeft()).isEqualTo(500);
    }

    private ResultActions cancel(String token, long id) throws Exception {
        return mvc.perform(post("/api/bookings/" + id + "/cancel").header("Authorization", bearer(token)));
    }

    private int seatsLeft() {
        return jdbc.queryForObject("SELECT seats_available FROM events WHERE id = ?", Integer.class, concert);
    }

    private String statusOfBooking() {
        return jdbc.queryForObject("SELECT status FROM bookings WHERE id = ?", String.class, bookingId);
    }
}
