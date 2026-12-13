package com.pratham.ticketing.event;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Translates search criteria into a JPA query; only the filters that were given are applied. */
final class EventSpecifications {

    private static final char ESCAPE = '\\';

    private EventSpecifications() {
    }

    static Specification<Event> upcomingMatching(EventSearchCriteria criteria, Instant now) {
        List<Specification<Event>> filters = new ArrayList<>();
        filters.add((root, query, cb) -> cb.greaterThan(root.get("startsAt"), now));
        if (StringUtils.hasText(criteria.name())) {
            filters.add(contains("name", criteria.name()));
        }
        if (StringUtils.hasText(criteria.venue())) {
            filters.add(contains("venue", criteria.venue()));
        }
        if (criteria.category() != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("category"), criteria.category()));
        }
        // Whole venue-local days: from 00:00 on 'from' up to (not including) 00:00 the day after 'to'.
        if (criteria.from() != null) {
            LocalDateTime start = criteria.from().atStartOfDay();
            filters.add((root, query, cb) -> cb.greaterThanOrEqualTo(venueClock(root, cb), start));
        }
        if (criteria.to() != null) {
            LocalDateTime endExclusive = criteria.to().plusDays(1).atStartOfDay();
            filters.add((root, query, cb) -> cb.lessThan(venueClock(root, cb), endExclusive));
        }
        if (criteria.minPrice() != null) {
            filters.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("ticketPrice"), criteria.minPrice()));
        }
        if (criteria.maxPrice() != null) {
            filters.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("ticketPrice"), criteria.maxPrice()));
        }
        return Specification.allOf(filters);
    }

    /** What the venue's clocks read when the event starts: PostgreSQL's timezone(zone, instant). */
    private static Expression<LocalDateTime> venueClock(Root<Event> root, CriteriaBuilder cb) {
        return cb.function("timezone", LocalDateTime.class, root.get("timeZone"), root.get("startsAt"));
    }

    /** Case-insensitive "contains". User input is escaped so "100%" means the text 100%, not a wildcard. */
    private static Specification<Event> contains(String attribute, String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), "%" + escaped + "%", ESCAPE);
    }
}
