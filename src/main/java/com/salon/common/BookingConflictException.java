package com.salon.common;

/**
 * Approving or assigning would double-book a staff member. Mapped to HTTP 409;
 * the admin can retry with force=true to go ahead anyway.
 */
public class BookingConflictException extends RuntimeException {

    public BookingConflictException(String message) {
        super(message);
    }
}
