package com.pratham.ticketing.event;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Request and response shapes of the events API. */
public final class EventDtos {

    private static final String CODE_PATTERN = "^[A-Za-z0-9-]{3,20}$";
    private static final String CODE_MESSAGE = "must be 3-20 letters, digits or dashes";

    private EventDtos() {
    }

    /**
     * localStartsAt is the wall-clock time at the venue, e.g. 2027-01-10T19:30, read in timeZone.
     * Parsing is strict: a value with Z or an offset is a different kind of time and is refused, not truncated.
     */
    @ValidVenueTime
    public record CreateEventRequest(
            @NotBlank @Pattern(regexp = CODE_PATTERN, message = CODE_MESSAGE) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 150) String venue,
            @NotNull Category category,
            @NotNull @JsonFormat(lenient = OptBoolean.FALSE) LocalDateTime localStartsAt,
            @RegionTimeZone String timeZone,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal ticketPrice,
            @NotNull @PositiveOrZero @Max(Event.MAX_SEATS) Integer seatsAvailable) implements ValidVenueTime.Input {

        EventDetails details() {
            return EventDtos.details(code, name, venue, category, localStartsAt, timeZone, ticketPrice);
        }
    }

    /** Same as create minus seats: seats change only through add-seats and bookings. */
    @ValidVenueTime
    public record UpdateEventRequest(
            @NotBlank @Pattern(regexp = CODE_PATTERN, message = CODE_MESSAGE) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 150) String venue,
            @NotNull Category category,
            @NotNull @JsonFormat(lenient = OptBoolean.FALSE) LocalDateTime localStartsAt,
            @RegionTimeZone String timeZone,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal ticketPrice) implements ValidVenueTime.Input {

        EventDetails details() {
            return EventDtos.details(code, name, venue, category, localStartsAt, timeZone, ticketPrice);
        }
    }

    private static EventDetails details(String code, String name, String venue, Category category,
                                        LocalDateTime localStartsAt, String timeZone, BigDecimal ticketPrice) {
        ZoneId zone = ZoneId.of(timeZone);
        return new EventDetails(code, name, venue, category, VenueTime.toInstant(localStartsAt, zone), zone, ticketPrice);
    }

    public record AddSeatsRequest(@NotNull @Min(1) @Max(Event.MAX_SEATS) Integer seats) {
    }

    /** startsAt is the exact moment; localStartsAt is how the venue's clocks read then (for display and editing). */
    public record EventResponse(Long id, String code, String name, String venue, Category category,
                                Instant startsAt, String timeZone, LocalDateTime localStartsAt,
                                BigDecimal ticketPrice, int seatsAvailable) {

        static EventResponse from(Event event) {
            ZoneId zone = event.getTimeZone();
            return new EventResponse(event.getId(), event.getCode(), event.getName(), event.getVenue(),
                    event.getCategory(), event.getStartsAt(), zone.getId(), VenueTime.atVenue(event.getStartsAt(), zone),
                    event.getTicketPrice(), event.getSeatsAvailable());
        }
    }
}
