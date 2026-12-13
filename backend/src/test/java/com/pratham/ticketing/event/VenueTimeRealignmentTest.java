package com.pratham.ticketing.event;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * The venue's clock time is what was announced and printed on tickets, so it is the source of truth.
 * The exact moment is derived from it with the time-zone rules, and those rules can change (a country
 * dropping daylight saving, say). After a rule change, upcoming events keep their venue time and get a
 * corrected moment when the application starts with the new rules.
 */
@DisplayName("Feature: venue time stays fixed when time-zone rules change")
class VenueTimeRealignmentTest extends IntegrationTest {

    static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");
    static final LocalDateTime VENUE_TIME = LocalDate.now(KOLKATA).plusMonths(2).atTime(19, 30);

    @Autowired
    VenueTimeRealigner realigner;

    String admin;
    long eventId;

    @BeforeEach
    void anEventAnnouncedFor730pm() throws Exception {
        admin = adminToken();
        Map<String, Object> body = event("ARJ-DEL-01");
        body.put("localStartsAt", VENUE_TIME.toString());
        eventId = createEvent(admin, body);
    }

    @Test
    void the_database_holds_the_venue_time_exactly_as_announced() {
        String stored = jdbc.queryForObject("SELECT local_starts_at::text FROM events WHERE id = ?", String.class, eventId);
        String storedMoment = jdbc.queryForObject(
                "SELECT to_char(starts_at AT TIME ZONE 'UTC', 'YYYY-MM-DD\"T\"HH24:MI') FROM events WHERE id = ?",
                String.class, eventId);

        assertThat(stored).isEqualTo(VENUE_TIME.toString().replace('T', ' ') + ":00");
        assertThat(storedMoment).isEqualTo(VENUE_TIME.atZone(KOLKATA).toInstant().toString().substring(0, 16));
    }

    @Test
    void venue_times_written_outside_the_application_are_read_back_unchanged() throws Exception {
        jdbc.update("UPDATE events SET local_starts_at = ?::timestamp WHERE id = ?",
                VENUE_TIME.withHour(9).withMinute(0).toString(), eventId);

        mvc.perform(get("/api/events").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.items[0].localStartsAt").value(VENUE_TIME.withHour(9).withMinute(0) + ":00"));
    }

    @Test
    void the_announced_venue_time_is_kept_even_if_the_stored_moment_is_out_of_date() throws Exception {
        storedMomentIsOneHourOff(eventId);

        mvc.perform(get("/api/events").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.items[0].localStartsAt").value(VENUE_TIME + ":00"));
    }

    @Test
    void on_start_up_the_moment_is_recomputed_from_the_venue_time_with_the_current_rules() {
        storedMomentIsOneHourOff(eventId);

        realigner.run(null);

        assertThat(storedMoment(eventId)).isEqualTo(VENUE_TIME.atZone(KOLKATA).toInstant());
    }

    @Test
    void events_that_already_happened_are_left_as_they_were() {
        Instant happened = Instant.now().minus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        jdbc.update("""
                INSERT INTO events (code, name, venue, category, starts_at, local_starts_at, time_zone, ticket_price, seats_available)
                VALUES ('OLD-01', 'Old show', 'Hall', 'CONCERT', ?, ?, 'Asia/Kolkata', 100, 0)""",
                Timestamp.from(happened), LocalDateTime.ofInstant(happened, KOLKATA).plusHours(1));
        long oldId = jdbc.queryForObject("SELECT id FROM events WHERE code = 'OLD-01'", Long.class);

        realigner.run(null);

        assertThat(storedMoment(oldId)).isEqualTo(happened);
    }

    private void storedMomentIsOneHourOff(long id) {
        jdbc.update("UPDATE events SET starts_at = starts_at + interval '1 hour' WHERE id = ?", id);
    }

    private Instant storedMoment(long id) {
        return jdbc.queryForObject("SELECT starts_at FROM events WHERE id = ?", Timestamp.class, id).toInstant();
    }
}
