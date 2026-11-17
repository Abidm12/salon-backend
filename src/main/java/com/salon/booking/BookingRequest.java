package com.salon.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Public booking form. {@code website} is a honeypot: real users never see or fill it,
 * so a non-empty value means a bot and the request is silently dropped.
 */
public record BookingRequest(
        @NotBlank @Size(max = 120) String customerName,
        @NotBlank
        @Pattern(regexp = "^(\\+?91[\\s-]?|0)?[6-9][0-9]{9}$", message = "must be a valid 10-digit Indian mobile number")
        String customerPhone,
        @NotNull Long serviceId,
        @NotNull LocalDate bookingDate,
        @NotNull LocalTime bookingTime,
        @Size(max = 500) String note,
        @Size(max = 200) String website
) {}
