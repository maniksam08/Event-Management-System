package com.pratham.ticketing.event;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: retrying 'add seats' never adds them twice")
class IdempotentAddSeatsTest extends IntegrationTest {

    @Autowired
    EventService eventService;

    String admin;
    long eventId; // 500 seats

    @BeforeEach
    void anEventWith500Seats() throws Exception {
        admin = adminToken();
        eventId = createEvent(admin, event("ARJ-DEL-01"));
    }

    @Test
    void the_same_key_twice_adds_the_seats_once_and_replays_the_answer() throws Exception {
        String key = UUID.randomUUID().toString();

        addSeats(key, 50)
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andExpect(jsonPath("$.seatsAvailable").value(550));
        addSeats(key, 50)
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.seatsAvailable").value(550));

        assertThat(seatsInDatabase()).isEqualTo(550);
    }

    @Test
    void reusing_a_key_for_a_different_number_of_seats_is_refused() throws Exception {
        String key = UUID.randomUUID().toString();
        addSeats(key, 50);

        addSeats(key, 80)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("These seats were already added with different details."));
        assertThat(seatsInDatabase()).isEqualTo(550);
    }

    @Test
    void every_addition_is_recorded_with_who_added_how_many_and_when() throws Exception {
        addSeats(UUID.randomUUID().toString(), 50);
        send(post("/api/events/" + eventId + "/add-seats").header("Authorization", bearer(admin)), Map.of("seats", 7));

        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT u.email, s.seats, s.added_at FROM seat_additions s JOIN users u ON u.id = s.added_by
                WHERE s.event_id = ? ORDER BY s.id""", eventId);
        assertThat(rows).extracting(r -> r.get("email")).containsOnly("admin@ticketing.test");
        assertThat(rows).extracting(r -> r.get("seats")).containsExactly(50, 7);
        assertThat(rows).allSatisfy(r -> assertThat(r.get("added_at")).isNotNull());
    }

    @Test
    void ten_simultaneous_retries_with_one_key_add_the_seats_once() throws Exception {
        long adminId = jdbc.queryForObject("SELECT id FROM users WHERE role = 'ADMIN'", Long.class);
        UUID key = UUID.randomUUID();
        CountDownLatch startTogether = new CountDownLatch(1);
        Callable<Integer> attempt = () -> {
            startTogether.await();
            return eventService.addSeats(adminId, eventId, 50, key).event().seatsAvailable();
        };

        try (ExecutorService pool = Executors.newFixedThreadPool(10)) {
            List<Future<Integer>> results = IntStream.range(0, 10).mapToObj(i -> pool.submit(attempt)).toList();
            startTogether.countDown();
            for (Future<Integer> result : results) {
                assertThat(result.get()).isEqualTo(550);
            }
        }
        assertThat(seatsInDatabase()).isEqualTo(550);
    }

    private ResultActions addSeats(String key, int seats) throws Exception {
        return mvc.perform(post("/api/events/" + eventId + "/add-seats")
                .header("Authorization", bearer(admin))
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"seats\": " + seats + "}"));
    }

    private int seatsInDatabase() {
        return jdbc.queryForObject("SELECT seats_available FROM events WHERE id = ?", Integer.class, eventId);
    }
}
