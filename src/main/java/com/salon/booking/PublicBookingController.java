package com.salon.booking;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Customer-facing booking endpoints. Both are open (see SecurityConfig). */
@RestController
@RequestMapping("/api/public")
public class PublicBookingController {

    private final BookingService bookingService;
    private final BookingRateLimiter rateLimiter;

    public PublicBookingController(BookingService bookingService, BookingRateLimiter rateLimiter) {
        this.bookingService = bookingService;
        this.rateLimiter = rateLimiter;
    }

    /** Time slots, closed days and booking window, so the form is built from the server's settings. */
    @GetMapping("/booking-settings")
    public BookingSettingsResponse settings() {
        return bookingService.settings();
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public PublicBookingResponse create(@Valid @RequestBody BookingRequest request, HttpServletRequest http) {
        rateLimiter.check(http.getRemoteAddr());

        // Honeypot: bots fill every field. Pretend it worked, save nothing.
        if (request.website() != null && !request.website().isBlank()) {
            return new PublicBookingResponse(null, BookingStatus.PENDING, PublicBookingResponse.RECEIVED_MESSAGE);
        }
        return bookingService.create(request);
    }
}
