package com.pratham.ticketing.booking;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A retried request (e.g. the response was lost on a flaky connection) must not book twice.
 * Clients send the same Idempotency-Key for every attempt of one booking.
 */
@DisplayName("Feature: retrying a booking never books twice")
class IdempotentBookingTest extends IntegrationTest {

    @Autowired
    BookingService bookingService;

    String admin;
    String asha;
    long concert; // 500 seats

    @BeforeEach
    void anUpcomingConcert() throws Exception {
        admin = adminToken();
        concert = createEvent(admin, event("ARJ-DEL-01"));
        asha = userToken("asha@example.com");
    }

    @Test
    void sending_the_same_booking_twice_with_one_key_books_once_and_replays_the_first_answer() throws Exception {
        UUID key = UUID.randomUUID();

        MvcResult first = book(asha, key.toString(), 2)
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andReturn();
        long bookingId = json.readTree(first.getResponse().getContentAsString()).get("id").asLong();

        book(asha, key.toString(), 2)
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.id").value(bookingId))
                .andExpect(jsonPath("$.tickets").value(2));

        assertThat(bookingCount()).isEqualTo(1);
        assertThat(seatsLeft()).isEqualTo(498);
    }

    @Test
    void reusing_a_key_for_different_details_is_refused_and_changes_nothing() throws Exception {
        UUID key = UUID.randomUUID();
        book(asha, key.toString(), 2);

        book(asha, key.toString(), 5)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail")
                        .value("This booking was already submitted with different details. Check your bookings."));

        assertThat(bookingCount()).isEqualTo(1);
        assertThat(seatsLeft()).isEqualTo(498);
    }

    @Test
    void different_keys_are_different_bookings() throws Exception {
        book(asha, UUID.randomUUID().toString(), 1).andExpect(status().isCreated());
        book(asha, UUID.randomUUID().toString(), 1).andExpect(status().isCreated());

        assertThat(bookingCount()).isEqualTo(2);
    }

    @Test
    void keys_belong_to_one_user_so_another_user_with_the_same_key_gets_their_own_booking() throws Exception {
        String key = UUID.randomUUID().toString();
        book(asha, key, 1);

        book(userToken("ravi@example.com"), key, 1)
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist("Idempotent-Replayed"));

        assertThat(bookingCount()).isEqualTo(2);
    }

    @Test
    void a_refused_booking_does_not_use_up_its_key() throws Exception {
        String key = UUID.randomUUID().toString();
        book(asha, key, 501).andExpect(status().isConflict());
        send(post("/api/events/" + concert + "/add-seats").header("Authorization", bearer(admin)),
                java.util.Map.of("seats", 1));

        book(asha, key, 501).andExpect(status().isCreated());
    }

    @Test
    void retrying_after_the_booking_was_cancelled_replays_the_cancelled_booking_instead_of_booking_again() throws Exception {
        String key = UUID.randomUUID().toString();
        String booked = book(asha, key, 2).andReturn().getResponse().getContentAsString();
        long bookingId = json.readTree(booked).get("id").asLong();
        mvc.perform(post("/api/bookings/" + bookingId + "/cancel").header("Authorization", bearer(asha)))
                .andExpect(status().isOk());

        book(asha, key, 2)
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.id").value(bookingId))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(bookingCount()).isEqualTo(1);
        assertThat(seatsLeft()).isEqualTo(500);
    }

    @Test
    void the_key_is_optional_for_clients_that_do_not_send_one() throws Exception {
        mvc.perform(post("/api/events/" + concert + "/book")
                        .header("Authorization", bearer(asha))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tickets\": 1}"))
                .andExpect(status().isCreated());
    }

    @Test
    void a_key_that_is_not_a_uuid_is_a_bad_request() throws Exception {
        book(asha, "not-a-uuid", 1)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Idempotency-Key must be a UUID"));
        assertThat(bookingCount()).isZero();
    }

    @Test
    void ten_simultaneous_retries_with_one_key_still_book_once() throws Exception {
        long ashaId = jdbc.queryForObject("SELECT id FROM users WHERE email = 'asha@example.com'", Long.class);
        UUID key = UUID.randomUUID();
        CountDownLatch startTogether = new CountDownLatch(1);
        Callable<Long> attempt = () -> {
            startTogether.await();
            return bookingService.book(ashaId, concert, 2, key).booking().id();
        };

        List<Long> bookingIds;
        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<Future<Long>> results = java.util.stream.IntStream.range(0, 10).mapToObj(i -> pool.submit(attempt)).toList();
            startTogether.countDown();
            bookingIds = results.stream().map(f -> {
                try {
                    return f.get();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).toList();
        }

        assertThat(bookingIds).containsOnly(bookingIds.getFirst());
        assertThat(bookingCount()).isEqualTo(1);
        assertThat(seatsLeft()).isEqualTo(498);
    }

    private ResultActions book(String token, String key, int tickets) throws Exception {
        return mvc.perform(post("/api/events/" + concert + "/book")
                .header("Authorization", bearer(token))
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tickets\": " + tickets + "}"));
    }

    private int bookingCount() {
        return jdbc.queryForObject("SELECT count(*) FROM bookings", Integer.class);
    }

    private int seatsLeft() {
        return jdbc.queryForObject("SELECT seats_available FROM events WHERE id = ?", Integer.class, concert);
    }
}
