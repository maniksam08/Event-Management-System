package com.pratham.ticketing.booking;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a user books tickets for an event")
class BookingTicketsTest extends IntegrationTest {

    String admin;
    String asha;
    long concert; // 500 seats at 1499.00

    @BeforeEach
    void anUpcomingConcert() throws Exception {
        admin = adminToken();
        concert = createEvent(admin, event("ARJ-DEL-01"));
        asha = userToken("asha@example.com");
    }

    @Test
    void booking_two_tickets_confirms_the_booking_and_takes_two_seats() throws Exception {
        book(asha, concert, "{\"tickets\": 2}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.eventId").value(concert))
                .andExpect(jsonPath("$.tickets").value(2))
                .andExpect(jsonPath("$.totalPrice").value(2998.00))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.bookedAt", notNullValue()));

        assertThat(seatsOf(concert)).isEqualTo(498);
    }

    @Test
    void the_booking_is_stored_with_user_event_tickets_total_time_and_status() throws Exception {
        book(asha, concert, "{\"tickets\": 3}");

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT u.email, b.event_id, b.tickets, b.total_price, b.booked_at, b.status
                FROM bookings b JOIN users u ON u.id = b.user_id""");
        assertThat(row.get("email")).isEqualTo("asha@example.com");
        assertThat(row.get("event_id")).isEqualTo(concert);
        assertThat(row.get("tickets")).isEqualTo(3);
        assertThat((BigDecimal) row.get("total_price")).isEqualByComparingTo("4497.00");
        assertThat(row.get("booked_at")).isNotNull();
        assertThat(row.get("status")).isEqualTo("CONFIRMED");
    }

    @Test
    void the_total_keeps_the_price_at_the_time_of_booking_when_the_price_changes_later() throws Exception {
        book(asha, concert, "{\"tickets\": 2}");
        Map<String, Object> newPrice = event("ARJ-DEL-01");
        newPrice.remove("seatsAvailable");
        newPrice.put("ticketPrice", 9999);
        send(put("/api/events/" + concert).header("Authorization", bearer(admin)), newPrice)
                .andExpect(status().isOk());

        BigDecimal total = jdbc.queryForObject("SELECT total_price FROM bookings", BigDecimal.class);
        assertThat(total).isEqualByComparingTo("2998.00");
    }

    @Test
    void the_ticket_count_must_be_a_whole_number_of_at_least_one() throws Exception {
        for (String invalid : new String[]{"{\"tickets\": 0}", "{\"tickets\": -1}", "{\"tickets\": 2.5}",
                "{\"tickets\": \"2\"}", "{\"tickets\": null}", "{}"}) {
            book(asha, concert, invalid).andExpect(status().isBadRequest());
        }
        assertThat(seatsOf(concert)).isEqualTo(500);
        assertThat(bookingCount()).isZero();
    }

    @Test
    void asking_for_more_tickets_than_seats_available_is_rejected_and_nothing_changes() throws Exception {
        book(asha, concert, "{\"tickets\": 501}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Only 500 seats are available"));

        assertThat(seatsOf(concert)).isEqualTo(500);
        assertThat(bookingCount()).isZero();
    }

    @Test
    void an_event_that_has_already_started_cannot_be_booked() throws Exception {
        jdbc.update("UPDATE events SET starts_at = ? WHERE id = ?",
                java.sql.Timestamp.from(Instant.now().minus(1, ChronoUnit.MINUTES)), concert);

        book(asha, concert, "{\"tickets\": 1}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("This event has already started, so it can no longer be booked"));
        assertThat(seatsOf(concert)).isEqualTo(500);
    }

    @Test
    void booking_an_unknown_event_is_not_found() throws Exception {
        book(asha, 999999, "{\"tickets\": 1}").andExpect(status().isNotFound());
    }

    @Test
    void an_anonymous_visitor_cannot_book() throws Exception {
        mvc.perform(post("/api/events/" + concert + "/book")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tickets\": 1}"))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions book(String token, long eventId, String rawBody) throws Exception {
        return mvc.perform(post("/api/events/" + eventId + "/book")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawBody));
    }

    private int seatsOf(long eventId) {
        return jdbc.queryForObject("SELECT seats_available FROM events WHERE id = ?", Integer.class, eventId);
    }

    private int bookingCount() {
        return jdbc.queryForObject("SELECT count(*) FROM bookings", Integer.class);
    }
}
