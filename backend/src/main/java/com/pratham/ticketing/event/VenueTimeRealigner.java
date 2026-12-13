package com.pratham.ticketing.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Time-zone rules ship with the JDK, so they can only change across a restart. At start-up, every event that
 * hasn't happened yet gets its exact moment recomputed from its venue time; normally nothing changes.
 * Each event is locked and committed on its own, so bookings are never held up for long.
 */
@Component
public class VenueTimeRealigner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VenueTimeRealigner.class);
    /** Stored moments may be off by a few hours at most; this margin keeps borderline events in scope. */
    private static final Duration MARGIN = Duration.ofDays(1);

    private final EventRepository events;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public VenueTimeRealigner(EventRepository events, TransactionTemplate transaction, Clock clock) {
        this.events = events;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        Instant now = clock.instant();
        int changed = 0;
        for (Long id : events.findIdsStartingAfter(now.minus(MARGIN))) {
            Boolean moved = transaction.execute(tx -> events.findByIdForUpdate(id)
                    .filter(event -> !event.getStartsAt().isBefore(now.minus(MARGIN)))
                    .map(this::realign)
                    .orElse(false));
            changed += Boolean.TRUE.equals(moved) ? 1 : 0;
        }
        if (changed > 0) {
            log.warn("Time-zone rules changed: recomputed the start moment of {} upcoming event(s)", changed);
        }
    }

    private boolean realign(Event event) {
        Instant before = event.getStartsAt();
        if (!event.realignStartWithZoneRules()) {
            return false;
        }
        log.warn("Event {} ({} at {} {}) moved from {} to {}", event.getId(), event.getCode(),
                event.getLocalStartsAt(), event.getTimeZone(), before, event.getStartsAt());
        return true;
    }
}
