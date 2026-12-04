package com.salon.booking;

/** What the customer gets back after submitting the form. id is null if the request was dropped as a bot. */
public record PublicBookingResponse(Long id, BookingStatus status, String message) {

    static final String RECEIVED_MESSAGE =
            "Thank you! Your booking request has been received. Our team will reach out to you soon to confirm it.";
}
