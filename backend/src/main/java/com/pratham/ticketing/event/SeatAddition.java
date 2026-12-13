package com.pratham.ticketing.event;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** One "add seats" action: who added how many seats to which event, and when. */
@Entity
@Table(name = "seat_additions")
public class SeatAddition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private Long eventId;

    @Column(name = "added_by", nullable = false)
    private Long addedBy;

    @Column(nullable = false)
    private int seats;

    @Column(name = "added_at", nullable = false)
    private Instant addedAt;

    @Column(name = "idempotency_key")
    private UUID idempotencyKey;

    protected SeatAddition() {
        // for JPA
    }

    SeatAddition(Long eventId, Long addedBy, int seats, Instant addedAt, UUID idempotencyKey) {
        this.eventId = eventId;
        this.addedBy = addedBy;
        this.seats = seats;
        this.addedAt = addedAt;
        this.idempotencyKey = idempotencyKey;
    }

    /** Whether a retried request asks for exactly what this addition already did. */
    boolean isSameRequestAs(long eventId, int seats) {
        return this.eventId == eventId && this.seats == seats;
    }
}
