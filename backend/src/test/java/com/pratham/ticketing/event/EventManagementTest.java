package com.pratham.ticketing.event;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: an admin manages events")
class EventManagementTest extends IntegrationTest {

    static final Instant NEXT_MONTH = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

    String admin;

    @BeforeEach
    void signInAsAdmin() throws Exception {
        admin = adminToken();
    }

    static Map<String, Object> event(String code) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("name", "Arijit Singh Live");
        body.put("venue", "JLN Stadium, Delhi");
        body.put("category", "CONCERT");
        body.put("startsAt", NEXT_MONTH.toString());
        body.put("ticketPrice", 1499.00);
        body.put("seatsAvailable", 500);
        return body;
    }

    ResultActions create(Map<String, Object> body) throws Exception {
        return send(post("/api/events").header("Authorization", bearer(admin)), body);
    }

    long createdId(Map<String, Object> body) throws Exception {
        return json.readTree(create(body).andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    @Nested
    @DisplayName("Adding an event")
    class Adding {

        @Test
        void an_admin_adds_an_event_with_all_its_details() throws Exception {
            create(event("ARJ-DEL-01"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.code").value("ARJ-DEL-01"))
                    .andExpect(jsonPath("$.name").value("Arijit Singh Live"))
                    .andExpect(jsonPath("$.venue").value("JLN Stadium, Delhi"))
                    .andExpect(jsonPath("$.category").value("CONCERT"))
                    .andExpect(jsonPath("$.startsAt").value(NEXT_MONTH.toString()))
                    .andExpect(jsonPath("$.ticketPrice").value(1499.00))
                    .andExpect(jsonPath("$.seatsAvailable").value(500));
        }

        @Test
        void an_event_code_already_in_use_is_rejected_even_in_different_letter_case() throws Exception {
            create(event("ARJ-DEL-01"));

            create(event("arj-del-01"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Event code ARJ-DEL-01 is already in use"));
        }

        @Test
        void incomplete_or_invalid_details_are_rejected_field_by_field() throws Exception {
            Map<String, Object> body = event("bad code!");
            body.put("name", " ");
            body.put("startsAt", "2020-01-01T10:00:00Z");
            body.put("ticketPrice", -1);
            body.put("seatsAvailable", -5);

            create(body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.code").exists())
                    .andExpect(jsonPath("$.errors.name").exists())
                    .andExpect(jsonPath("$.errors.startsAt").exists())
                    .andExpect(jsonPath("$.errors.ticketPrice").exists())
                    .andExpect(jsonPath("$.errors.seatsAvailable").exists());
        }

        @Test
        void an_unknown_category_is_rejected() throws Exception {
            Map<String, Object> body = event("ARJ-DEL-01");
            body.put("category", "CIRCUS");

            create(body).andExpect(status().isBadRequest());
        }

        @Test
        void a_regular_user_cannot_add_events() throws Exception {
            send(post("/api/events").header("Authorization", bearer(userToken("asha@example.com"))), event("X-01"))
                    .andExpect(status().isForbidden());
        }

        @Test
        void an_anonymous_visitor_cannot_add_events() throws Exception {
            send(post("/api/events"), event("X-01")).andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Updating an event")
    class Updating {

        @Test
        void an_admin_updates_an_events_details() throws Exception {
            long id = createdId(event("ARJ-DEL-01"));
            Map<String, Object> changes = event("ARJ-DEL-02");
            changes.remove("seatsAvailable");
            changes.put("venue", "Indira Gandhi Arena, Delhi");
            changes.put("ticketPrice", 1999.50);

            send(put("/api/events/" + id).header("Authorization", bearer(admin)), changes)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("ARJ-DEL-02"))
                    .andExpect(jsonPath("$.venue").value("Indira Gandhi Arena, Delhi"))
                    .andExpect(jsonPath("$.ticketPrice").value(1999.50))
                    .andExpect(jsonPath("$.seatsAvailable").value(500));
        }

        @Test
        void keeping_its_own_code_is_fine_but_taking_another_events_code_is_rejected() throws Exception {
            long id = createdId(event("ARJ-DEL-01"));
            createdId(event("OTHER-01"));

            send(put("/api/events/" + id).header("Authorization", bearer(admin)), event("ARJ-DEL-01"))
                    .andExpect(status().isOk());
            send(put("/api/events/" + id).header("Authorization", bearer(admin)), event("OTHER-01"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Event code OTHER-01 is already in use"));
        }

        @Test
        void updating_an_event_that_does_not_exist_is_not_found() throws Exception {
            send(put("/api/events/999999").header("Authorization", bearer(admin)), event("ARJ-DEL-01"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Event 999999 not found"));
        }

        @Test
        void a_regular_user_cannot_update_events() throws Exception {
            long id = createdId(event("ARJ-DEL-01"));

            send(put("/api/events/" + id).header("Authorization", bearer(userToken("asha@example.com"))), event("X-01"))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Deleting an event")
    class Deleting {

        @Test
        void an_admin_deletes_an_event_and_it_disappears_from_the_list() throws Exception {
            long id = createdId(event("ARJ-DEL-01"));

            mvc.perform(delete("/api/events/" + id).header("Authorization", bearer(admin)))
                    .andExpect(status().isNoContent());
            mvc.perform(get("/api/events").header("Authorization", bearer(admin)))
                    .andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        void deleting_an_event_that_does_not_exist_is_not_found() throws Exception {
            mvc.perform(delete("/api/events/999999").header("Authorization", bearer(admin)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void a_regular_user_cannot_delete_events() throws Exception {
            long id = createdId(event("ARJ-DEL-01"));

            mvc.perform(delete("/api/events/" + id).header("Authorization", bearer(userToken("asha@example.com"))))
                    .andExpect(status().isForbidden());
        }
    }
}
