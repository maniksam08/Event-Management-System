package com.pratham.ticketing.booking;

import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.common.ForbiddenException;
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

    @Test
    void the_owner_cancelling_marks_it_cancelled_and_returns_the_tickets() {
        Event event = eventWithSeats(10);
        Booking booking = Booking.confirm(7L, event, 3, BEFORE_START);

        booking.cancel(7L, BEFORE_START.plusSeconds(60));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getCancelledAt()).isEqualTo(BEFORE_START.plusSeconds(60));
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
        assertThat(booking.isCancellableAt(BEFORE_START.plusSeconds(60))).isFalse();
    }

    @Test
    void nobody_else_can_cancel_it() {
        Event event = eventWithSeats(10);
        Booking booking = Booking.confirm(7L, event, 3, BEFORE_START);

        assertThatThrownBy(() -> booking.cancel(8L, BEFORE_START))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("You can only cancel your own bookings");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(7);
    }

    @Test
    void it_cannot_be_cancelled_twice() {
        Event event = eventWithSeats(10);
        Booking booking = Booking.confirm(7L, event, 3, BEFORE_START);
        booking.cancel(7L, BEFORE_START);

        assertThatThrownBy(() -> booking.cancel(7L, BEFORE_START))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This booking is already cancelled");
        assertThat(event.getSeatsAvailable()).isEqualTo(10);
    }

    @Test
    void it_cannot_be_cancelled_once_the_event_has_started() {
        Event event = eventWithSeats(10);
        Booking booking = Booking.confirm(7L, event, 3, BEFORE_START);

        assertThatThrownBy(() -> booking.cancel(7L, STARTS_AT))
                .isInstanceOf(ConflictException.class)
                .hasMessage("This event has already started, so the booking can no longer be cancelled");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(event.getSeatsAvailable()).isEqualTo(7);
    }
}
