package com.pratham.ticketing.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.pratham.ticketing.support.EventFixtures.event;
import static com.pratham.ticketing.support.EventFixtures.venueTime;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lists come in pages, so a large catalogue never means one huge response or query. */
@DisplayName("Feature: events are listed and searched page by page")
class EventPagingTest extends IntegrationTest {

    static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MINUTES);

    String user;

    @BeforeEach
    void twentyFiveUpcomingEvents() throws Exception {
        String admin = adminToken();
        for (int i = 1; i <= 25; i++) {
            Map<String, Object> body = event(String.format("EV-%02d", i));
            body.put("name", i % 5 == 0 ? "Comedy Night " + i : "Concert " + i);
            body.put("localStartsAt", venueTime(NOW.plus(i, ChronoUnit.DAYS)));
            createEvent(admin, body);
        }
        user = userToken("asha@example.com");
    }

    @Test
    void the_first_page_has_twenty_events_soonest_first_and_says_how_many_there_are() throws Exception {
        list(Map.of())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.items[0].code").value("EV-01"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalItems").value(25))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void walking_through_the_pages_returns_every_event_exactly_once_in_order() throws Exception {
        List<String> seen = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            seen.addAll(codes(list(Map.of("page", page, "size", 10))));
        }

        assertThat(seen).hasSize(25).doesNotHaveDuplicates().isSorted().startsWith("EV-01").endsWith("EV-25");
    }

    @Test
    void a_page_past_the_end_is_empty_but_still_reports_the_total() throws Exception {
        list(Map.of("page", 5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalItems").value(25));
    }

    @Test
    void events_starting_at_the_same_moment_are_neither_repeated_nor_skipped_between_pages() throws Exception {
        jdbc.update("UPDATE events SET starts_at = (SELECT min(starts_at) FROM events), "
                + "local_starts_at = (SELECT min(local_starts_at) FROM events)");
        List<String> seen = new ArrayList<>();
        for (int page = 0; page < 25; page++) {
            seen.addAll(codes(list(Map.of("page", page, "size", 1))));
        }

        assertThat(seen).hasSize(25).doesNotHaveDuplicates();
    }

    @Test
    void search_results_are_paged_too() throws Exception {
        mvc.perform(get("/api/events/search").header("Authorization", bearer(user))
                        .param("name", "comedy").param("size", "2"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].code").value("EV-05"))
                .andExpect(jsonPath("$.totalItems").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void page_numbers_and_sizes_outside_the_allowed_range_are_rejected() throws Exception {
        list(Map.of("page", -1)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.page").exists());
        list(Map.of("size", 0)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.size").exists());
        list(Map.of("size", 101)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.size").exists());
        list(Map.of("size", "lots")).andExpect(status().isBadRequest());
    }

    @Test
    void name_and_venue_searches_can_use_a_trigram_index_instead_of_reading_every_row() {
        // With sequential scans switched off, PostgreSQL uses an index if one can serve "contains" at all.
        String plan = String.join("\n", jdbc.execute((java.sql.Connection connection) -> {
            try (var statement = connection.createStatement()) {
                statement.execute("SET enable_seqscan = off");
                List<String> lines = new ArrayList<>();
                for (String column : new String[]{"name", "venue"}) {
                    try (var rs = statement.executeQuery(
                            "EXPLAIN SELECT id FROM events WHERE lower(" + column + ") LIKE '%summit%' ESCAPE '\\'")) {
                        while (rs.next()) {
                            lines.add(rs.getString(1));
                        }
                    }
                }
                statement.execute("RESET enable_seqscan");
                return lines;
            }
        }));

        assertThat(plan).contains("idx_events_name_trgm").contains("idx_events_venue_trgm");
    }

    private ResultActions list(Map<String, Object> params) throws Exception {
        var request = get("/api/events").header("Authorization", bearer(user));
        params.forEach((name, value) -> request.param(name, String.valueOf(value)));
        return mvc.perform(request);
    }

    private List<String> codes(ResultActions response) throws Exception {
        JsonNode items = json.readTree(response.andReturn().getResponse().getContentAsString()).get("items");
        List<String> codes = new ArrayList<>();
        items.forEach(item -> codes.add(item.get("code").asText()));
        return codes;
    }
}
