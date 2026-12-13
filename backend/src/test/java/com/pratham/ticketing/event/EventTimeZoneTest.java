package com.pratham.ticketing.event;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;

import static com.pratham.ticketing.support.EventFixtures.event;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * An event happens at a venue, so its start is the wall-clock time at that venue. The admin types that
 * time with the venue's time zone, and every ticket shows it, wherever the admin or the buyer happens to be.
 */
@DisplayName("Feature: event times are venue times")
class EventTimeZoneTest extends IntegrationTest {

    static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");
    static final ZoneId LONDON = ZoneId.of("Europe/London");
    static final LocalDate IN_TWO_MONTHS = LocalDate.now(KOLKATA).plusMonths(2);

    String admin;

    @BeforeEach
    void signInAsAdmin() throws Exception {
        admin = adminToken();
    }

    @Test
    void the_admin_enters_venue_time_and_it_is_stored_as_the_exact_moment() throws Exception {
        LocalDateTime sevenThirtyPm = IN_TWO_MONTHS.atTime(19, 30);

        create(at("ARJ-DEL-01", sevenThirtyPm, "Asia/Kolkata"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.timeZone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.localStartsAt").value(sevenThirtyPm + ":00"))
                .andExpect(jsonPath("$.startsAt").value(sevenThirtyPm.atZone(KOLKATA).toInstant().toString()));
    }

    @Test
    void the_same_clock_time_at_a_venue_in_another_zone_is_a_different_moment() throws Exception {
        LocalDateTime sevenThirtyPm = IN_TWO_MONTHS.atTime(19, 30);

        create(at("WEMBLEY-01", sevenThirtyPm, "Europe/London"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.localStartsAt").value(sevenThirtyPm + ":00"))
                .andExpect(jsonPath("$.startsAt").value(sevenThirtyPm.atZone(LONDON).toInstant().toString()));
    }

    @Test
    void moving_an_event_to_a_venue_in_another_zone_keeps_its_clock_time_and_moves_the_moment() throws Exception {
        LocalDateTime sevenThirtyPm = IN_TWO_MONTHS.atTime(19, 30);
        long id = createEvent(admin, at("TOUR-01", sevenThirtyPm, "Asia/Kolkata"));
        Map<String, Object> moved = at("TOUR-01", sevenThirtyPm, "Europe/London");
        moved.remove("seatsAvailable");

        send(put("/api/events/" + id).header("Authorization", bearer(admin)), moved)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeZone").value("Europe/London"))
                .andExpect(jsonPath("$.startsAt").value(sevenThirtyPm.atZone(LONDON).toInstant().toString()));
    }

    @Test
    void the_time_zone_must_be_a_real_region_not_a_fixed_offset() throws Exception {
        for (String zone : new String[]{"Mars/Olympus_Mons", "+05:30", "IST", ""}) {
            create(at("X-01", IN_TWO_MONTHS.atTime(19, 30), zone))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.timeZone").value("must be a region time zone such as Asia/Kolkata"));
        }
    }

    @Test
    void a_clock_time_that_does_not_exist_at_the_venue_is_rejected() throws Exception {
        // UK clocks jump from 01:00 to 02:00 on the last Sunday of March, so 01:30 never happens that night.
        LocalDate clocksGoForward = LocalDate.of(IN_TWO_MONTHS.getYear() + 1, 3, 1)
                .with(TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY));

        create(at("X-01", clocksGoForward.atTime(1, 30), "Europe/London"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.localStartsAt")
                        .value("does not exist in Europe/London: the clocks go forward at that time"));
    }

    @Test
    void in_the_hour_repeated_when_clocks_go_back_the_earlier_moment_is_used() throws Exception {
        // UK clocks go back from 02:00 BST to 01:00 GMT on the last Sunday of October, so 01:30 happens twice:
        // first at 00:30 UTC (BST), then at 01:30 UTC (GMT). The first one is used.
        LocalDate clocksGoBack = LocalDate.of(IN_TWO_MONTHS.getYear() + 1, 10, 1)
                .with(TemporalAdjusters.lastInMonth(DayOfWeek.SUNDAY));

        create(at("X-01", clocksGoBack.atTime(1, 30), "Europe/London"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startsAt").value(clocksGoBack + "T00:30:00Z"))
                .andExpect(jsonPath("$.localStartsAt").value(clocksGoBack + "T01:30:00"));
    }

    @Test
    void an_event_cannot_be_moved_into_the_past() throws Exception {
        long id = createEvent(admin, event("ARJ-DEL-01"));
        Map<String, Object> earlier = at("ARJ-DEL-01",
                LocalDateTime.now(KOLKATA).minusDays(1).truncatedTo(ChronoUnit.MINUTES), "Asia/Kolkata");
        earlier.remove("seatsAvailable");

        send(put("/api/events/" + id).header("Authorization", bearer(admin)), earlier)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.localStartsAt").value("must be in the future"));
    }

    @Test
    void a_venue_time_carrying_a_utc_marker_or_offset_is_refused_rather_than_misread() throws Exception {
        String at = IN_TWO_MONTHS.atTime(14, 0).toString();
        for (String withZone : new String[]{at + ":00Z", at + ":00+05:30"}) {
            Map<String, Object> body = at("X-01", IN_TWO_MONTHS.atTime(19, 30), "Asia/Kolkata");
            body.put("localStartsAt", withZone);

            create(body).andExpect(status().isBadRequest());
        }
        org.assertj.core.api.Assertions.assertThat(
                jdbc.queryForObject("SELECT count(*) FROM events", Integer.class)).isZero();
    }

    @Test
    void the_past_is_judged_by_the_clock_at_the_venue() throws Exception {
        // An hour ago in India is still hours ahead in UTC, so a server reading it as UTC would wrongly accept it.
        LocalDateTime anHourAgoInIndia = LocalDateTime.now(KOLKATA).minusHours(1).truncatedTo(ChronoUnit.MINUTES);

        create(at("X-01", anHourAgoInIndia, "Asia/Kolkata"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.localStartsAt").value("must be in the future"));
    }

    @Test
    void bookings_show_the_venue_time_zone() throws Exception {
        long id = createEvent(admin, event("ARJ-DEL-01"));
        String asha = userToken("asha@example.com");

        send(post("/api/events/" + id + "/book").header("Authorization", bearer(asha)), Map.of("tickets", 1))
                .andExpect(jsonPath("$.eventTimeZone").value("Asia/Kolkata"));
        mvc.perform(get("/api/bookings/me").header("Authorization", bearer(asha)))
                .andExpect(jsonPath("$[0].eventTimeZone").value("Asia/Kolkata"));
    }

    @Test
    void searching_by_date_uses_the_date_printed_on_the_ticket_not_the_utc_date() throws Exception {
        // 1:00 am in India is still the previous evening in UTC.
        LocalDate ticketDate = IN_TWO_MONTHS.plusDays(1);
        createEvent(admin, at("LATE-SHOW", ticketDate.atTime(LocalTime.of(1, 0)), "Asia/Kolkata"));
        String asha = userToken("asha@example.com");

        searchDates(asha, ticketDate).andExpect(jsonPath("$.items[*].code", contains("LATE-SHOW")));
        searchDates(asha, ticketDate.minusDays(1)).andExpect(jsonPath("$.items[*].code", empty()));
    }

    private ResultActions searchDates(String token, LocalDate day) throws Exception {
        return mvc.perform(get("/api/events/search").header("Authorization", bearer(token))
                .param("from", day.toString()).param("to", day.toString()));
    }

    private ResultActions create(Map<String, Object> body) throws Exception {
        return send(post("/api/events").header("Authorization", bearer(admin)), body);
    }

    private static Map<String, Object> at(String code, LocalDateTime venueTime, String zone) {
        Map<String, Object> body = event(code);
        body.put("localStartsAt", venueTime.toString());
        body.put("timeZone", zone);
        return body;
    }
}
