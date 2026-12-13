package com.pratham.ticketing.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Locale;

/**
 * The descriptive part of an event that an admin can edit. Seats are managed separately.
 * startsAt is the exact moment; timeZone is the venue's, used to show and enter it as venue time.
 */
public record EventDetails(String code, String name, String venue, Category category,
                           Instant startsAt, ZoneId timeZone, BigDecimal ticketPrice) {

    public EventDetails {
        code = code.trim().toUpperCase(Locale.ROOT); // codes are case-insensitive, stored upper-case
        name = name.trim();
        venue = venue.trim();
    }
}
