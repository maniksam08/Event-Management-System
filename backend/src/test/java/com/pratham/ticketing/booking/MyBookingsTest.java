package com.pratham.ticketing.booking;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static com.pratham.ticketing.support.EventFixtures.NEXT_MONTH;
import static com.pratham.ticketing.support.EventFixtures.event;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a user views their bookings")
class MyBookingsTest extends IntegrationTest {

    String asha;
    String ravi;
    long concert;
    long summit;

    @BeforeEach
    void twoUsersAndTwoEvents() throws Exception {
        String admin = adminToken();
        concert = createEvent(admin, event("ARJ-DEL-01"));
        Map<String, Object> summitBody = event("JAVA-SUM-01");
        summitBody.put("name", "Java Summit");
        summit = createEvent(admin, summitBody);
        asha = userToken("asha@example.com");
        ravi = userToken("ravi@example.com");
    }

    @Test
    void a_user_sees_only_their_own_bookings_newest_first_with_event_details() throws Exception {
        book(asha, concert, 2);
        book(ravi, concert, 1);
        book(asha, summit, 4);

        mvc.perform(get("/api/bookings/me").header("Authorization", bearer(asha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].eventCode", contains("JAVA-SUM-01", "ARJ-DEL-01")))
                .andExpect(jsonPath("$[*].tickets", contains(4, 2)))
                .andExpect(jsonPath("$[0].eventName").value("Java Summit"))
                .andExpect(jsonPath("$[0].venue").value("JLN Stadium, Delhi"))
                .andExpect(jsonPath("$[0].eventStartsAt").value(NEXT_MONTH.toString()))
                .andExpect(jsonPath("$[0].totalPrice").value(5996.00))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"));
    }

    @Test
    void a_user_without_bookings_gets_an_empty_list() throws Exception {
        mvc.perform(get("/api/bookings/me").header("Authorization", bearer(asha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void each_booking_says_whether_it_can_still_be_cancelled() throws Exception {
        book(asha, concert, 1);
        book(asha, summit, 1);
        jdbc.update("UPDATE events SET starts_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(1, ChronoUnit.HOURS)), concert);

        mvc.perform(get("/api/bookings/me").header("Authorization", bearer(asha)))
                .andExpect(jsonPath("$[*].eventCode", contains("JAVA-SUM-01", "ARJ-DEL-01")))
                .andExpect(jsonPath("$[*].cancellable", contains(true, false)));
    }

    @Test
    void an_anonymous_visitor_has_no_bookings_to_see() throws Exception {
        mvc.perform(get("/api/bookings/me")).andExpect(status().isUnauthorized());
    }

    private void book(String token, long eventId, int tickets) throws Exception {
        send(post("/api/events/" + eventId + "/book").header("Authorization", bearer(token)),
                Map.of("tickets", tickets))
                .andExpect(status().isCreated());
    }
}
