package com.pratham.ticketing.booking;

import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.common.ForbiddenException;
import com.pratham.ticketing.event.Event;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false)
    private int tickets;

    /** Ticket price at the time of booking x tickets; later price changes don't affect it. */
    @Column(name = "total_price", nullable = false)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(name = "booked_at", nullable = false)
    private Instant bookedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    /** Set when the client sent an Idempotency-Key; a retry with the same key finds this booking. */
    @Column(name = "idempotency_key")
    private UUID idempotencyKey;

    protected Booking() {
        // for JPA
    }

    private Booking(Long userId, Event event, int tickets, BigDecimal totalPrice, Instant bookedAt, UUID idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
        this.userId = userId;
        this.event = event;
        this.tickets = tickets;
        this.totalPrice = totalPrice;
        this.status = BookingStatus.CONFIRMED;
        this.bookedAt = bookedAt;
    }

    /** Reserves the seats on the event and returns the confirmed booking. Nothing changes if the event refuses. */
    public static Booking confirm(Long userId, Event event, int tickets, Instant now) {
        return confirm(userId, event, tickets, now, null);
    }

    /** As {@link #confirm(Long, Event, int, Instant)}, remembering the client's idempotency key (may be null). */
    public static Booking confirm(Long userId, Event event, int tickets, Instant now, UUID idempotencyKey) {
        event.reserveSeats(tickets, now);
        BigDecimal total = event.getTicketPrice().multiply(BigDecimal.valueOf(tickets));
        return new Booking(userId, event, tickets, total, now, idempotencyKey);
    }

    /** Whether a retried request asks for exactly what this booking already is. */
    public boolean isSameRequestAs(long eventId, int tickets) {
        return event.getId() == eventId && this.tickets == tickets;
    }

    /** Cancels on behalf of {@code requesterId}, returning the tickets; refuses without changing anything. */
    public void cancel(Long requesterId, Instant now) {
        if (!userId.equals(requesterId)) {
            throw new ForbiddenException("You can only cancel your own bookings");
        }
        if (status == BookingStatus.CANCELLED) {
            throw new ConflictException("This booking is already cancelled");
        }
        if (event.hasStartedBy(now)) {
            throw new ConflictException("This event has already started, so the booking can no longer be cancelled");
        }
        status = BookingStatus.CANCELLED;
        cancelledAt = now;
        event.releaseSeats(tickets);
    }

    /** Only a confirmed booking for an event that hasn't started yet can be cancelled. */
    public boolean isCancellableAt(Instant now) {
        return status == BookingStatus.CONFIRMED && !event.hasStartedBy(now);
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public Event getEvent() {
        return event;
    }

    public int getTickets() {
        return tickets;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getBookedAt() {
        return bookedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}
