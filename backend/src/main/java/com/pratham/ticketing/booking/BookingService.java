package com.pratham.ticketing.booking;

import com.pratham.ticketing.booking.BookingDtos.BookingResponse;
import com.pratham.ticketing.common.NotFoundException;
import com.pratham.ticketing.common.UnprocessableRequestException;
import com.pratham.ticketing.event.Event;
import com.pratham.ticketing.event.EventRepository;
import com.pratham.ticketing.event.EventService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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
     * <p>
     * With an idempotency key, the existing-booking check runs <em>after</em> the lock is taken: a retry that
     * races its own original waits behind it and then finds the committed booking instead of booking again.
     * The unique index on (user, key) covers the remaining case of one key reused for a different event.
     */
    @Transactional
    public BookingResult book(long userId, long eventId, int tickets, UUID idempotencyKey) {
        Event event = events.findByIdForUpdate(eventId).orElseThrow(() -> EventService.notFound(eventId));
        Instant now = clock.instant();
        Optional<Booking> earlier = idempotencyKey == null
                ? Optional.empty()
                : bookings.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
        if (earlier.isPresent()) {
            return replay(earlier.get(), eventId, tickets, now);
        }
        try {
            Booking booking = bookings.saveAndFlush(Booking.confirm(userId, event, tickets, now, idempotencyKey));
            return new BookingResult(BookingResponse.from(booking, now), false);
        } catch (DataIntegrityViolationException keyAlreadyUsed) {
            throw keyReused();
        }
    }

    private static BookingResult replay(Booking earlier, long eventId, int tickets, Instant now) {
        if (!earlier.isSameRequestAs(eventId, tickets)) {
            throw keyReused();
        }
        return new BookingResult(BookingResponse.from(earlier, now), true);
    }

    /** @param replayed true when this answer repeats an earlier booking made with the same idempotency key */
    public record BookingResult(BookingResponse booking, boolean replayed) {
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

    private static UnprocessableRequestException keyReused() {
        return new UnprocessableRequestException(
                "This booking was already submitted with different details. Check your bookings.");
    }
}
