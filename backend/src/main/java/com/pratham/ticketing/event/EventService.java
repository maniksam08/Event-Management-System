package com.pratham.ticketing.event;

import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.common.NotFoundException;
import com.pratham.ticketing.event.EventDtos.CreateEventRequest;
import com.pratham.ticketing.event.EventDtos.EventResponse;
import com.pratham.ticketing.event.EventDtos.UpdateEventRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
public class EventService {

    private static final Sort SOONEST_FIRST = Sort.by("startsAt");

    private final EventRepository events;
    private final Clock clock;

    public EventService(EventRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    /** Upcoming events, soonest first. Listing is just a search with no filters. */
    @Transactional(readOnly = true)
    public List<EventResponse> list() {
        return search(EventSearchCriteria.NONE);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> search(EventSearchCriteria criteria) {
        criteria.requireConsistentRanges();
        return events.findAll(EventSpecifications.upcomingMatching(criteria, clock.instant()), SOONEST_FIRST)
                .stream().map(EventResponse::from).toList();
    }

    @Transactional
    public EventResponse create(CreateEventRequest request) {
        EventDetails details = request.details();
        if (events.existsByCode(details.code())) {
            throw codeInUse(details.code());
        }
        return EventResponse.from(saveGuardingCode(new Event(details, request.seatsAvailable())));
    }

    @Transactional
    public EventResponse update(long id, UpdateEventRequest request) {
        Event event = events.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        EventDetails details = request.details();
        if (events.existsByCodeAndIdNot(details.code(), id)) {
            throw codeInUse(details.code());
        }
        event.updateDetails(details);
        return EventResponse.from(saveGuardingCode(event));
    }

    @Transactional
    public EventResponse addSeats(long id, int seats) {
        Event event = events.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        event.addSeats(seats);
        return EventResponse.from(event);
    }

    /** Locked like a booking, so no booking can slip in between the check and the delete. */
    @Transactional
    public void delete(long id) {
        Event event = events.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        long confirmed = events.countConfirmedBookings(id);
        if (confirmed > 0) {
            throw new ConflictException("Event has " + confirmed + " confirmed booking(s) and cannot be deleted");
        }
        events.delete(event); // cancelled bookings go with it (ON DELETE CASCADE)
    }

    /** The pre-check above can lose a race; the unique constraint is the real guarantee. */
    private Event saveGuardingCode(Event event) {
        try {
            return events.saveAndFlush(event);
        } catch (DataIntegrityViolationException e) {
            throw codeInUse(event.getCode());
        }
    }

    public static NotFoundException notFound(long id) {
        return new NotFoundException("Event " + id + " not found");
    }

    private static ConflictException codeInUse(String code) {
        return new ConflictException("Event code " + code + " is already in use");
    }
}
