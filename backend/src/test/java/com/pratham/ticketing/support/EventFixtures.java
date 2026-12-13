package com.pratham.ticketing.support;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/** Builds valid event request bodies that individual tests tweak. */
public final class EventFixtures {

    public static final ZoneId VENUE_ZONE = ZoneId.of("Asia/Kolkata");
    public static final Instant NEXT_MONTH = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

    private EventFixtures() {
    }

    /** A valid, mutable "create event" body: 500 seats at 1499.00, a month from now, in Indian time. */
    public static Map<String, Object> event(String code) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("name", "Arijit Singh Live");
        body.put("venue", "JLN Stadium, Delhi");
        body.put("category", "CONCERT");
        body.put("localStartsAt", venueTime(NEXT_MONTH));
        body.put("timeZone", VENUE_ZONE.getId());
        body.put("ticketPrice", 1499.00);
        body.put("seatsAvailable", 500);
        return body;
    }

    /** The wall-clock time at the venue for a given moment, as the admin would type it. */
    public static String venueTime(Instant moment) {
        return LocalDateTime.ofInstant(moment, VENUE_ZONE).toString();
    }
}
