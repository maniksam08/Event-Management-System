package com.pratham.ticketing.event;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Converts between the wall-clock time at a venue and the exact moment it denotes.
 * Daylight saving makes this a partial function: a skipped hour has no moment at all, and a repeated
 * hour has two. Skipped times are rejected by validation; for repeated ones the earlier moment is used.
 */
final class VenueTime {

    private VenueTime() {
    }

    static boolean exists(LocalDateTime venueTime, ZoneId zone) {
        return !zone.getRules().getValidOffsets(venueTime).isEmpty();
    }

    static Instant toInstant(LocalDateTime venueTime, ZoneId zone) {
        return venueTime.atZone(zone).toInstant();
    }

    static LocalDateTime atVenue(Instant moment, ZoneId zone) {
        return LocalDateTime.ofInstant(moment, zone);
    }
}
