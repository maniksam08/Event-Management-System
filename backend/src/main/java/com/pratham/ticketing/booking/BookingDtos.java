package com.pratham.ticketing.booking;

import com.pratham.ticketing.event.Event;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

/** Request and response shapes of the bookings API. */
public final class BookingDtos {

    private BookingDtos() {
    }

    public record BookTicketsRequest(@NotNull @Min(1) @Max(Event.MAX_SEATS) Integer tickets) {
    }

    public record BookingResponse(Long id, Long eventId, String eventCode, String eventName, String venue,
                                  Instant eventStartsAt, String eventTimeZone, int tickets, BigDecimal totalPrice,
                                  BookingStatus status, Instant bookedAt, @Schema(nullable = true) Instant cancelledAt,
                                  boolean cancellable) {

        static BookingResponse from(Booking booking, Instant now) {
            Event event = booking.getEvent();
            return new BookingResponse(booking.getId(), event.getId(), event.getCode(), event.getName(),
                    event.getVenue(), event.getStartsAt(), event.getTimeZone().getId(), booking.getTickets(), booking.getTotalPrice(),
                    booking.getStatus(), booking.getBookedAt(), booking.getCancelledAt(),
                    booking.isCancellableAt(now));
        }
    }
}
