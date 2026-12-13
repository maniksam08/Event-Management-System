package com.pratham.ticketing.event;

import com.pratham.ticketing.common.InvalidRequestException;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Optional search filters, bound from query parameters. Every filter is optional and they combine with AND.
 * Date and price ranges include both ends. Dates are calendar dates at each event's venue: the date on the ticket.
 */
public record EventSearchCriteria(
        String name,
        String venue,
        Category category,
        LocalDate from,
        LocalDate to,
        @DecimalMin("0") BigDecimal minPrice,
        @DecimalMin("0") BigDecimal maxPrice) {

    static final EventSearchCriteria NONE = new EventSearchCriteria(null, null, null, null, null, null, null);

    void requireConsistentRanges() {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("from must not be after to");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidRequestException("minPrice must not be greater than maxPrice");
        }
    }
}
