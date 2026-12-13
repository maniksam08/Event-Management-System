package com.pratham.ticketing.event;

import com.pratham.ticketing.common.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "events")
public class Event {

    /** Upper bound per event; keeps seat arithmetic far away from integer overflow. */
    public static final int MAX_SEATS = 1_000_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String venue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    /** The announced start on the venue's clock, in {@link #timeZone}. The source of truth. */
    @Column(name = "local_starts_at", nullable = false)
    private LocalDateTime localStartsAt;

    /** The exact moment, derived from localStartsAt and the zone's rules; stored for queries and sorting. */
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "time_zone", nullable = false)
    private String timeZone;

    @Column(name = "ticket_price", nullable = false)
    private BigDecimal ticketPrice;

    @Column(name = "seats_available", nullable = false)
    private int seatsAvailable;

    protected Event() {
        // for JPA
    }

    public Event(EventDetails details, int seatsAvailable) {
        updateDetails(details);
        this.seatsAvailable = seatsAvailable;
    }

    public void updateDetails(EventDetails details) {
        this.code = details.code();
        this.name = details.name();
        this.venue = details.venue();
        this.category = details.category();
        this.localStartsAt = details.localStartsAt();
        this.timeZone = details.timeZone().getId();
        this.startsAt = VenueTime.toInstant(localStartsAt, details.timeZone());
        this.ticketPrice = details.ticketPrice();
    }

    public void addSeats(int seats) {
        if (seats > MAX_SEATS - seatsAvailable) { // subtraction form cannot overflow
            throw new ConflictException("An event cannot have more than " + MAX_SEATS + " seats available");
        }
        seatsAvailable += seats;
    }

    /** Takes tickets from the seats available, or refuses without changing anything. */
    public void reserveSeats(int tickets, Instant now) {
        if (hasStartedBy(now)) {
            throw new ConflictException("This event has already started, so it can no longer be booked");
        }
        if (seatsAvailable == 0) {
            throw new ConflictException("This event is sold out");
        }
        if (tickets > seatsAvailable) {
            throw new ConflictException("Only " + seatsAvailable + " seats are available");
        }
        seatsAvailable -= tickets;
    }

    /** Gives back the seats of a cancelled booking. */
    public void releaseSeats(int tickets) {
        seatsAvailable += tickets;
    }

    public boolean hasStartedBy(Instant now) {
        return !startsAt.isAfter(now);
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getVenue() {
        return venue;
    }

    public Category getCategory() {
        return category;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    /**
     * Recomputes the exact moment from the venue time with the time-zone rules this JVM has now.
     * Returns whether it changed, which happens only after a rule change (e.g. a country drops daylight saving).
     */
    public boolean realignStartWithZoneRules() {
        Instant current = VenueTime.toInstant(localStartsAt, getTimeZone());
        if (current.equals(startsAt)) {
            return false;
        }
        startsAt = current;
        return true;
    }

    public LocalDateTime getLocalStartsAt() {
        return localStartsAt;
    }

    public ZoneId getTimeZone() {
        return ZoneId.of(timeZone);
    }

    public BigDecimal getTicketPrice() {
        return ticketPrice;
    }

    public int getSeatsAvailable() {
        return seatsAvailable;
    }
}
