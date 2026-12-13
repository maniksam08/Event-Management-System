package com.pratham.ticketing.event;

import com.pratham.ticketing.common.Idempotency;
import com.pratham.ticketing.common.PageQuery;
import com.pratham.ticketing.common.PageResponse;
import com.pratham.ticketing.event.EventDtos.AddSeatsRequest;
import com.pratham.ticketing.event.EventDtos.CreateEventRequest;
import com.pratham.ticketing.event.EventDtos.EventResponse;
import com.pratham.ticketing.event.EventDtos.UpdateEventRequest;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public PageResponse<EventResponse> list(@ParameterObject @Valid PageQuery page) {
        return eventService.list(page);
    }

    @GetMapping("/search")
    public PageResponse<EventResponse> search(@ParameterObject @Valid EventSearchCriteria criteria,
                                              @ParameterObject @Valid PageQuery page) {
        return eventService.search(criteria, page);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public EventResponse update(@PathVariable long id, @Valid @RequestBody UpdateEventRequest request) {
        return eventService.update(id, request);
    }

    @PostMapping("/{id}/add-seats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EventResponse> addSeats(@AuthenticationPrincipal Jwt admin, @PathVariable long id,
                                                  @RequestHeader(name = Idempotency.KEY_HEADER, required = false) UUID key,
                                                  @Valid @RequestBody AddSeatsRequest request) {
        EventService.SeatsAdded result = eventService.addSeats(Long.parseLong(admin.getSubject()), id, request.seats(), key);
        return Idempotency.respond(HttpStatus.OK, result.event(), result.replayed());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable long id) {
        eventService.delete(id);
    }
}
