package com.salon.booking;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Admin view of a booking.
 * clashCount: for a Pending or Approved booking, how many OTHER approved bookings overlap its time
 * (only the same staff member's if one is assigned, otherwise any staff). Above 0 means the admin should check.
 */
public record BookingResponse(
        Long id,
        String customerName,
        String customerPhone,
        Long serviceId,
        String serviceName,
        int durationMinutes,
        Long staffId,
        String staffName,
        LocalDate bookingDate,
        @JsonFormat(pattern = "HH:mm") LocalTime bookingTime,
        @JsonFormat(pattern = "HH:mm") LocalTime endTime,
        String customerNote,
        BookingStatus status,
        BigDecimal actualAmount,
        String adminNote,
        CancelledBy cancelledBy,
        int clashCount,
        Instant createdAt,
        Instant updatedAt
) {
    static BookingResponse from(Booking b, int clashCount) {
        int duration = b.getService().getDurationMinutes();
        LocalTime end = LocalDateTime.of(b.getBookingDate(), b.getBookingTime()).plusMinutes(duration).toLocalTime();
        return new BookingResponse(
                b.getId(), b.getCustomerName(), b.getCustomerPhone(),
                b.getService().getId(), b.getService().getName(), duration,
                b.getStaff() == null ? null : b.getStaff().getId(),
                b.getStaff() == null ? null : b.getStaff().getFullName(),
                b.getBookingDate(), b.getBookingTime(), end,
                b.getCustomerNote(), b.getStatus(), b.getActualAmount(), b.getAdminNote(), b.getCancelledBy(),
                clashCount, b.getCreatedAt(), b.getUpdatedAt());
    }
}
