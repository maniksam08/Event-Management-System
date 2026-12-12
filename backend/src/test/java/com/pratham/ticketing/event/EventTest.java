package com.pratham.ticketing.event;

import com.pratham.ticketing.common.ConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Fast unit tests for the Event's own rules; no Spring, no database. */
@DisplayName("Event (domain rules)")
class EventTest {

    static Event eventWithSeats(int seats) {
        return new Event(new EventDetails("CODE-1", "Show", "Hall", Category.THEATRE,
                Instant.parse("2030-01-01T18:00:00Z"), new BigDecimal("100.00")), seats);
    }

    @Test
    void adding_seats_increases_the_seats_available() {
        Event event = eventWithSeats(10);

        event.addSeats(50);

        assertThat(event.getSeatsAvailable()).isEqualTo(60);
    }

    @Test
    void seats_cannot_grow_past_the_per_event_maximum() {
        Event event = eventWithSeats(Event.MAX_SEATS - 5);

        assertThatThrownBy(() -> event.addSeats(6))
                .isInstanceOf(ConflictException.class)
                .hasMessage("An event cannot have more than 1000000 seats available");
        assertThat(event.getSeatsAvailable()).isEqualTo(Event.MAX_SEATS - 5);
    }
}
