package com.salon.notification;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Tells the salon team that a new booking request is waiting for them.
 * Published as an event after the DB commit. Customers are not messaged: they see a
 * confirmation on the page and the team calls them.
 */
public record BookingNotification(
        Long bookingId,
        String customerName,
        String customerPhone,
        String serviceName,
        LocalDate bookingDate,
        LocalTime bookingTime,
        String customerNote
) {}
