package com.pratham.ticketing.event;

import com.pratham.ticketing.booking.Booking;
import com.pratham.ticketing.booking.BookingStatus;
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

    static final Instant STARTS_AT = Instant.parse("2030-01-01T18:00:00Z");
    static final Instant BEFORE_START = STARTS_AT.minusSeconds(3600);

    static Event eventWithSeats(int seats) {
        return new Event(new EventDetails("CODE-1", "Show", "Hall", Category.THEATRE,
                STARTS_AT, new BigDecimal("100.00")), seats);
    }

    @Test
    void booking_takes_the_tickets_from_the_seats_and_records_the_price_paid() {
        Event event = eventWithSeats(10);

        Booking booking = event.book(7L, 3, BEFORE_START);

        assertThat(event.getSeatsAvailable()).isEqualTo(7);
        assertThat(booking.getUserId()).isEqualTo(7L);
        assertThat(booking.getTickets()).isEqualTo(3);
        assertThat(booking.getTotalPrice()).isEqualByComparingTo("300.00");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getBookedAt()).isEqualTo(BEFORE_START);
    }

    @Test
    void all_remaining_seats_can_be_booked() {
        Event event = eventWithSeats(3);

        event.book(7L, 3, BEFORE_START);

        assertThat(event.getSeatsAvailable()).isZero();
    }

    @Test
    void booking_more_tickets_than_seats_available_is_refused_and_changes_nothing() {
        Event event = eventWithSeats(3);

        assertThatThrownBy(() -> event.book(7L, 4, BEFORE_START))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Only 3 seats are available");
        assertThat(event.getSeatsAvailable()).isEqualTo(3);
    }

    @Test
    void a_sold_out_event_says_so() {
        Event event = eventWithSeats(0);

        assertThatThrownBy(() -> event.book(7L, 1, BEFORE_START))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This event is sold out");
    }

    @Test
    void an_event_that_has_started_cannot_be_booked() {
        Event event = eventWithSeats(10);

        assertThatThrownBy(() -> event.book(7L, 1, STARTS_AT))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This event has already started, so it can no longer be booked");
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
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
