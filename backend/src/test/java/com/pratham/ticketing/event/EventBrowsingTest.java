package com.pratham.ticketing.event;

import com.pratham.ticketing.support.EventFixtures;
import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a user browses and searches upcoming events")
class EventBrowsingTest extends IntegrationTest {

    static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    String user;

    @BeforeEach
    void someEventsExist() throws Exception {
        String admin = adminToken();
        addEvent(admin, "ARIJIT-01", "Arijit Singh Live", "JLN Stadium, Delhi", "CONCERT", 10, 1499);
        addEvent(admin, "JAVA-SUM-01", "Java Summit", "Bangalore International Centre", "CONFERENCE", 20, 4999);
        addEvent(admin, "IPL-FINAL", "IPL Final", "Wankhede Stadium, Mumbai", "SPORTS", 5, 2500);
        // An event that already happened can't be created through the API, so insert it directly.
        jdbc.update("""
                INSERT INTO events (code, name, venue, category, starts_at, local_starts_at, time_zone, ticket_price, seats_available)
                VALUES ('OLD-SHOW', 'Yesterday''s Stadium Show', 'Old Stadium', 'CONCERT', ?, ?, 'Asia/Kolkata', 999, 10)
                """, java.sql.Timestamp.from(NOW.minus(1, ChronoUnit.DAYS)),
                java.time.LocalDateTime.ofInstant(NOW.minus(1, ChronoUnit.DAYS), EventFixtures.VENUE_ZONE));
        user = userToken("asha@example.com");
    }

    @Test
    void the_list_shows_only_upcoming_events_soonest_first() throws Exception {
        browse(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].code", contains("IPL-FINAL", "ARIJIT-01", "JAVA-SUM-01")));
    }

    @Test
    void events_are_only_visible_to_signed_in_users() throws Exception {
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/events/search")).andExpect(status().isUnauthorized());
    }

    @Test
    void searching_by_part_of_the_name_ignores_letter_case() throws Exception {
        search("name", "summit").andExpect(jsonPath("$.items[*].code", contains("JAVA-SUM-01")));
    }

    @Test
    void searching_by_venue_matches_any_venue_containing_the_text() throws Exception {
        search("venue", "stadium").andExpect(jsonPath("$.items[*].code", contains("IPL-FINAL", "ARIJIT-01")));
    }

    @Test
    void sql_wildcards_in_search_text_are_treated_as_plain_characters() throws Exception {
        search("name", "%").andExpect(jsonPath("$.items.length()").value(0));
        search("venue", "_").andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void searching_by_category() throws Exception {
        search("category", "SPORTS").andExpect(jsonPath("$.items[*].code", contains("IPL-FINAL")));
    }

    @Test
    void searching_by_date_range() throws Exception {
        browse(get("/api/events/search")
                .param("from", venueDate(7))
                .param("to", venueDate(15)))
                .andExpect(jsonPath("$.items[*].code", contains("ARIJIT-01")));
    }

    @Test
    void a_date_range_can_be_open_at_either_end() throws Exception {
        search("from", venueDate(7)).andExpect(jsonPath("$.items[*].code", contains("ARIJIT-01", "JAVA-SUM-01")));
        search("to", venueDate(7)).andExpect(jsonPath("$.items[*].code", contains("IPL-FINAL")));
    }

    @Test
    void searching_by_price_range_includes_both_ends() throws Exception {
        browse(get("/api/events/search").param("minPrice", "1499").param("maxPrice", "2500"))
                .andExpect(jsonPath("$.items[*].code", contains("IPL-FINAL", "ARIJIT-01")));
    }

    @Test
    void filters_combine() throws Exception {
        browse(get("/api/events/search").param("venue", "stadium").param("maxPrice", "2000"))
                .andExpect(jsonPath("$.items[*].code", contains("ARIJIT-01")));
    }

    @Test
    void searching_without_filters_returns_every_upcoming_event_and_never_past_ones() throws Exception {
        browse(get("/api/events/search"))
                .andExpect(jsonPath("$.items[*].code", containsInAnyOrder("IPL-FINAL", "ARIJIT-01", "JAVA-SUM-01")));
    }

    @Test
    void a_range_whose_start_is_after_its_end_is_rejected() throws Exception {
        browse(get("/api/events/search").param("minPrice", "3000").param("maxPrice", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("minPrice must not be greater than maxPrice"));
        browse(get("/api/events/search")
                .param("from", venueDate(9))
                .param("to", venueDate(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("from must not be after to"));
    }

    @Test
    void malformed_filters_are_rejected() throws Exception {
        search("category", "CIRCUS").andExpect(status().isBadRequest());
        search("from", "next tuesday").andExpect(status().isBadRequest());
        search("minPrice", "-5").andExpect(status().isBadRequest());
    }

    /** The calendar date at the (Indian) venues, daysFromNow days ahead. */
    private static String venueDate(int daysFromNow) {
        return java.time.LocalDate.ofInstant(NOW.plus(daysFromNow, ChronoUnit.DAYS), EventFixtures.VENUE_ZONE).toString();
    }

    private ResultActions search(String filter, String value) throws Exception {
        return browse(get("/api/events/search").param(filter, value));
    }

    private ResultActions browse(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", bearer(user)));
    }

    private void addEvent(String admin, String code, String name, String venue, String category,
                          int daysFromNow, int price) throws Exception {
        send(post("/api/events").header("Authorization", bearer(admin)), Map.of(
                "code", code, "name", name, "venue", venue, "category", category,
                "localStartsAt", EventFixtures.venueTime(NOW.plus(daysFromNow, ChronoUnit.DAYS)), "timeZone", "Asia/Kolkata",
                "ticketPrice", price, "seatsAvailable", 100))
                .andExpect(status().isCreated());
    }
}
