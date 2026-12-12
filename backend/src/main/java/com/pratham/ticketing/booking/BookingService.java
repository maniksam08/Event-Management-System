package com.pratham.ticketing.booking;

import com.pratham.ticketing.booking.BookingDtos.BookingResponse;
import com.pratham.ticketing.common.NotFoundException;
import com.pratham.ticketing.event.Event;
import com.pratham.ticketing.event.EventRepository;
import com.pratham.ticketing.event.EventService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class BookingService {

    private final BookingRepository bookings;
    private final EventRepository events;
    private final Clock clock;

    public BookingService(BookingRepository bookings, EventRepository events, Clock clock) {
        this.bookings = bookings;
        this.events = events;
        this.clock = clock;
    }

    /**
     * The event row stays locked until commit, so concurrent bookings for the same event queue up
     * and each one sees the seats left by the previous one: no overselling. Different events don't block each other.
     */
    @Transactional
    public BookingResponse book(long userId, long eventId, int tickets) {
        Event event = events.findByIdForUpdate(eventId).orElseThrow(() -> EventService.notFound(eventId));
        Instant now = clock.instant();
        Booking booking = bookings.save(Booking.confirm(userId, event, tickets, now));
        return BookingResponse.from(booking, now);
    }

    /**
     * Locks the booking's event before reading the booking. Every change to a booking goes through its
     * event's lock, so two simultaneous cancels are applied one after the other and the second sees
     * CANCELLED. Locking event-then-booking everywhere (delete does the same) also rules out deadlocks.
     */
    @Transactional
    public BookingResponse cancel(long userId, long bookingId) {
        long eventId = bookings.findEventIdOf(bookingId).orElseThrow(() -> bookingNotFound(bookingId));
        events.findByIdForUpdate(eventId);
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> bookingNotFound(bookingId));
        Instant now = clock.instant();
        booking.cancel(userId, now);
        return BookingResponse.from(booking, now);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> bookingsOf(long userId) {
        Instant now = clock.instant();
        return bookings.findAllByUserIdNewestFirst(userId).stream()
                .map(booking -> BookingResponse.from(booking, now))
                .toList();
    }

    private static NotFoundException bookingNotFound(long id) {
        return new NotFoundException("Booking " + id + " not found");
    }
}
