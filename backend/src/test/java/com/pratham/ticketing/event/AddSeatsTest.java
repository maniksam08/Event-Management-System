package com.pratham.ticketing.event;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: an admin adds seats to an event")
class AddSeatsTest extends IntegrationTest {

    String admin;
    long eventId;

    @BeforeEach
    void anEventWith500Seats() throws Exception {
        admin = adminToken();
        String created = send(post("/api/events").header("Authorization", bearer(admin)),
                EventManagementTest.event("ARJ-DEL-01")).andReturn().getResponse().getContentAsString();
        eventId = json.readTree(created).get("id").asLong();
    }

    @Test
    void adding_seats_increases_the_seats_available() throws Exception {
        addSeats("{\"seats\": 50}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsAvailable").value(550));
    }

    @Test
    void the_number_of_seats_must_be_a_whole_number_of_at_least_one() throws Exception {
        for (String invalid : new String[]{"{\"seats\": 0}", "{\"seats\": -3}", "{\"seats\": 2.5}",
                "{\"seats\": \"10\"}", "{}", "not json"}) {
            addSeats(invalid).andExpect(status().isBadRequest());
        }
        assertThat(seatsInDatabase()).isEqualTo(500);
    }

    @Test
    void seats_cannot_grow_past_the_per_event_maximum() throws Exception {
        addSeats("{\"seats\": " + Event.MAX_SEATS + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An event cannot have more than 1000000 seats available"));
        assertThat(seatsInDatabase()).isEqualTo(500);
    }

    @Test
    void adding_seats_to_an_unknown_event_is_not_found() throws Exception {
        send(post("/api/events/999999/add-seats").header("Authorization", bearer(admin)), Map.of("seats", 5))
                .andExpect(status().isNotFound());
    }

    @Test
    void a_regular_user_cannot_add_seats() throws Exception {
        send(post("/api/events/" + eventId + "/add-seats")
                .header("Authorization", bearer(userToken("asha@example.com"))), Map.of("seats", 5))
                .andExpect(status().isForbidden());
    }

    private ResultActions addSeats(String rawBody) throws Exception {
        return mvc.perform(post("/api/events/" + eventId + "/add-seats")
                .header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(rawBody));
    }

    private int seatsInDatabase() {
        return jdbc.queryForObject("SELECT seats_available FROM events WHERE id = ?", Integer.class, eventId);
    }
}
