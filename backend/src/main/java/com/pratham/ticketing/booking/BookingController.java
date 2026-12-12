package com.pratham.ticketing.booking;

import com.pratham.ticketing.booking.BookingDtos.BookTicketsRequest;
import com.pratham.ticketing.booking.BookingDtos.BookingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/api/events/{eventId}/book")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@AuthenticationPrincipal Jwt user, @PathVariable long eventId,
                                @Valid @RequestBody BookTicketsRequest request) {
        return bookingService.book(userId(user), eventId, request.tickets());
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
