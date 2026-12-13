package com.pratham.ticketing.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;

/**
 * The descriptive part of an event that an admin can edit. Seats are managed separately.
 * localStartsAt is the venue's wall-clock start time in timeZone: the announced time, and the source of truth.
 */
public record EventDetails(String code, String name, String venue, Category category,
                           LocalDateTime localStartsAt, ZoneId timeZone, BigDecimal ticketPrice) {

    public EventDetails {
        code = code.trim().toUpperCase(Locale.ROOT); // codes are case-insensitive, stored upper-case
        name = name.trim();
        venue = venue.trim();
    }
}
