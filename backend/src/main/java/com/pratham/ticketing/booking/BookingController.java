package com.pratham.ticketing.booking;

import com.pratham.ticketing.booking.BookingDtos.BookTicketsRequest;
import com.pratham.ticketing.booking.BookingDtos.BookingResponse;
import com.pratham.ticketing.booking.BookingService.BookingResult;
import com.pratham.ticketing.common.Idempotency;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** A replayed retry answers exactly like the original (201 + the same booking), marked with a header. */
    @PostMapping("/api/events/{eventId}/book")
    public ResponseEntity<BookingResponse> book(@AuthenticationPrincipal Jwt user, @PathVariable long eventId,
                                                @RequestHeader(name = Idempotency.KEY_HEADER, required = false) UUID key,
                                                @Valid @RequestBody BookTicketsRequest request) {
        BookingResult result = bookingService.book(userId(user), eventId, request.tickets(), key);
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.CREATED);
        if (result.replayed()) {
            response.header(Idempotency.REPLAYED_HEADER, "true");
        }
        return response.body(result.booking());
    }

    @GetMapping("/api/bookings/me")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal Jwt user) {
        return bookingService.bookingsOf(userId(user));
    }

    @PostMapping("/api/bookings/{bookingId}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal Jwt user, @PathVariable long bookingId) {
        return bookingService.cancel(userId(user), bookingId);
    }

    /** The token's subject is the user's id (see TokenService). */
    private static long userId(Jwt user) {
        return Long.parseLong(user.getSubject());
    }
}
