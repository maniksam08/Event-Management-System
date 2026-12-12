package com.pratham.ticketing.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;

/** The descriptive part of an event that an admin can edit. Seats are managed separately. */
public record EventDetails(String code, String name, String venue, Category category,
                           Instant startsAt, BigDecimal ticketPrice) {

    public EventDetails {
        code = code.trim().toUpperCase(Locale.ROOT); // codes are case-insensitive, stored upper-case
        name = name.trim();
        venue = venue.trim();
    }
}
