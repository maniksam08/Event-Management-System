package com.pratham.ticketing.event;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/** Request and response shapes of the events API. */
public final class EventDtos {

    private static final String CODE_PATTERN = "^[A-Za-z0-9-]{3,20}$";
    private static final String CODE_MESSAGE = "must be 3-20 letters, digits or dashes";

    private EventDtos() {
    }

    public record CreateEventRequest(
            @NotBlank @Pattern(regexp = CODE_PATTERN, message = CODE_MESSAGE) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 150) String venue,
            @NotNull Category category,
            @NotNull @Future Instant startsAt,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal ticketPrice,
            @NotNull @PositiveOrZero @Max(Event.MAX_SEATS) Integer seatsAvailable) {

        EventDetails details() {
            return new EventDetails(code, name, venue, category, startsAt, ticketPrice);
        }
    }

    /** Same as create minus seats: seats change only through add-seats and bookings. */
    public record UpdateEventRequest(
            @NotBlank @Pattern(regexp = CODE_PATTERN, message = CODE_MESSAGE) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 150) String venue,
            @NotNull Category category,
            @NotNull @Future Instant startsAt,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal ticketPrice) {

        EventDetails details() {
            return new EventDetails(code, name, venue, category, startsAt, ticketPrice);
        }
    }

    public record AddSeatsRequest(@NotNull @Min(1) @Max(Event.MAX_SEATS) Integer seats) {
    }

    public record EventResponse(Long id, String code, String name, String venue, Category category,
                                Instant startsAt, BigDecimal ticketPrice, int seatsAvailable) {

        static EventResponse from(Event event) {
            return new EventResponse(event.getId(), event.getCode(), event.getName(), event.getVenue(),
                    event.getCategory(), event.getStartsAt(), event.getTicketPrice(), event.getSeatsAvailable());
        }
    }
}
