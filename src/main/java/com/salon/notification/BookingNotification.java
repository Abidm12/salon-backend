package com.salon.notification;

import java.time.LocalDate;
import java.time.LocalTime;

/** A message the customer should receive about their booking. Published as an event after the DB commit. */
public record BookingNotification(
        Type type,
        Long bookingId,
        String customerName,
        String customerPhone,
        String serviceName,
        LocalDate bookingDate,
        LocalTime bookingTime,
        String reason
) {
    public enum Type { RECEIVED, APPROVED, REJECTED }
}
