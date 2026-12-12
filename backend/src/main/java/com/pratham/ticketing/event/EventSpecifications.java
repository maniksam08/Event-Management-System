package com.pratham.ticketing.event;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.Instant;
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
        if (criteria.from() != null) {
            filters.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startsAt"), criteria.from()));
        }
        if (criteria.to() != null) {
            filters.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("startsAt"), criteria.to()));
        }
        if (criteria.minPrice() != null) {
            filters.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("ticketPrice"), criteria.minPrice()));
        }
        if (criteria.maxPrice() != null) {
            filters.add((root, query, cb) -> cb.lessThanOrEqualTo(root.get("ticketPrice"), criteria.maxPrice()));
        }
        return Specification.allOf(filters);
    }

    /** Case-insensitive "contains". User input is escaped so "100%" means the text 100%, not a wildcard. */
    private static Specification<Event> contains(String attribute, String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), "%" + escaped + "%", ESCAPE);
    }
}
