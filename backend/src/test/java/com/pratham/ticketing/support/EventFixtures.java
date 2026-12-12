package com.pratham.ticketing.support;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/** Builds valid event request bodies that individual tests tweak. */
public final class EventFixtures {

    public static final Instant NEXT_MONTH = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);

    private EventFixtures() {
    }

    /** A valid, mutable "create event" body: 500 seats at 1499.00, a month from now. */
    public static Map<String, Object> event(String code) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("name", "Arijit Singh Live");
        body.put("venue", "JLN Stadium, Delhi");
        body.put("category", "CONCERT");
        body.put("startsAt", NEXT_MONTH.toString());
        body.put("ticketPrice", 1499.00);
        body.put("seatsAvailable", 500);
        return body;
    }
}
