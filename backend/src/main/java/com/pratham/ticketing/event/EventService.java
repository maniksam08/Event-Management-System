package com.pratham.ticketing.event;

import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.common.NotFoundException;
import com.pratham.ticketing.common.PageQuery;
import com.pratham.ticketing.common.PageResponse;
import com.pratham.ticketing.common.UnprocessableRequestException;
import com.pratham.ticketing.event.EventDtos.CreateEventRequest;
import com.pratham.ticketing.event.EventDtos.EventResponse;
import com.pratham.ticketing.event.EventDtos.UpdateEventRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class EventService {

    /** id breaks ties, so events sharing a start time keep a fixed order and pages never overlap or skip. */
    private static final Sort SOONEST_FIRST = Sort.by("startsAt").and(Sort.by("id"));

    private final EventRepository events;
    private final SeatAdditionRepository seatAdditions;
    private final Clock clock;

    public EventService(EventRepository events, SeatAdditionRepository seatAdditions, Clock clock) {
        this.events = events;
        this.seatAdditions = seatAdditions;
        this.clock = clock;
    }

    /** Upcoming events, soonest first. Listing is just a search with no filters. */
    @Transactional(readOnly = true)
    public PageResponse<EventResponse> list(PageQuery page) {
        return search(EventSearchCriteria.NONE, page);
    }

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> search(EventSearchCriteria criteria, PageQuery page) {
        criteria.requireConsistentRanges();
        return PageResponse.of(
                events.findAll(EventSpecifications.upcomingMatching(criteria, clock.instant()), page.toPageRequest(SOONEST_FIRST)),
                EventResponse::from);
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

    /**
     * Adds seats and records who did it. Like booking, an idempotency key is checked after the event
     * lock is taken, so a retry that races its original waits for it and then replays it.
     * A replay answers with the event as it is now; the seats are not added again.
     */
    @Transactional
    public SeatsAdded addSeats(long adminId, long id, int seats, UUID idempotencyKey) {
        Event event = events.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        Optional<SeatAddition> earlier = idempotencyKey == null
                ? Optional.empty()
                : seatAdditions.findByAddedByAndIdempotencyKey(adminId, idempotencyKey);
        if (earlier.isPresent()) {
            if (!earlier.get().isSameRequestAs(id, seats)) {
                throw seatsKeyReused();
            }
            return new SeatsAdded(EventResponse.from(event), true);
        }
        event.addSeats(seats);
        try {
            seatAdditions.saveAndFlush(new SeatAddition(id, adminId, seats, clock.instant(), idempotencyKey));
        } catch (DataIntegrityViolationException keyAlreadyUsed) {
            throw seatsKeyReused(); // same key used for another event at the same moment
        }
        return new SeatsAdded(EventResponse.from(event), false);
    }

    /** @param replayed true when this answer repeats an earlier addition made with the same idempotency key */
    public record SeatsAdded(EventResponse event, boolean replayed) {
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

    private static UnprocessableRequestException seatsKeyReused() {
        return new UnprocessableRequestException("These seats were already added with different details.");
    }
}
