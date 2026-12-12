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

import java.util.List;

@Service
public class EventService {

    private final EventRepository events;

    public EventService(EventRepository events) {
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> list() {
        return events.findAll(Sort.by("startsAt")).stream().map(EventResponse::from).toList();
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
    public void delete(long id) {
        Event event = events.findById(id).orElseThrow(() -> notFound(id));
        events.delete(event);
    }

    /** The pre-check above can lose a race; the unique constraint is the real guarantee. */
    private Event saveGuardingCode(Event event) {
        try {
            return events.saveAndFlush(event);
        } catch (DataIntegrityViolationException e) {
            throw codeInUse(event.getCode());
        }
    }

    static NotFoundException notFound(long id) {
        return new NotFoundException("Event " + id + " not found");
    }

    private static ConflictException codeInUse(String code) {
        return new ConflictException("Event code " + code + " is already in use");
    }
}
