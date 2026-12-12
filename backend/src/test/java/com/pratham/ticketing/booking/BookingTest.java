package com.pratham.ticketing.booking;

import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.event.Event;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.pratham.ticketing.event.EventTest.BEFORE_START;
import static com.pratham.ticketing.event.EventTest.STARTS_AT;
import static com.pratham.ticketing.event.EventTest.eventWithSeats;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Fast unit tests for the Booking's own rules; no Spring, no database. */
@DisplayName("Booking (domain rules)")
class BookingTest {

    @Test
    void confirming_records_who_booked_how_many_tickets_when_and_the_price_paid() {
        Event event = eventWithSeats(10); // 100.00 per ticket

        Booking booking = Booking.confirm(7L, event, 3, BEFORE_START);

        assertThat(booking.getUserId()).isEqualTo(7L);
        assertThat(booking.getEvent()).isSameAs(event);
        assertThat(booking.getTickets()).isEqualTo(3);
        assertThat(booking.getTotalPrice()).isEqualByComparingTo("300.00");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getBookedAt()).isEqualTo(BEFORE_START);
        assertThat(event.getSeatsAvailable()).isEqualTo(7);
    }

    @Test
    void no_booking_is_made_when_the_event_refuses_the_seats() {
        Event event = eventWithSeats(10);

        assertThatThrownBy(() -> Booking.confirm(7L, event, 1, STARTS_AT)).isInstanceOf(ConflictException.class);
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
    }
}
