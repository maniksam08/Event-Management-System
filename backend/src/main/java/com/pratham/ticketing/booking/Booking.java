package com.pratham.ticketing.booking;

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

    protected Booking() {
        // for JPA
    }

    private Booking(Long userId, Event event, int tickets, BigDecimal totalPrice, Instant bookedAt) {
        this.userId = userId;
        this.event = event;
        this.tickets = tickets;
        this.totalPrice = totalPrice;
        this.status = BookingStatus.CONFIRMED;
        this.bookedAt = bookedAt;
    }

    /** Reserves the seats on the event and returns the confirmed booking. Nothing changes if the event refuses. */
    public static Booking confirm(Long userId, Event event, int tickets, Instant now) {
        event.reserveSeats(tickets, now);
        BigDecimal total = event.getTicketPrice().multiply(BigDecimal.valueOf(tickets));
        return new Booking(userId, event, tickets, total, now);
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
