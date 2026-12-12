package com.salon.booking;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Body for marking a booking Completed. The admin panel pre-fills the amount with the service price. */
public record CompleteRequest(
        @NotNull
        @DecimalMin(value = "0.00", message = "must not be negative")
        @Digits(integer = 8, fraction = 2, message = "must have at most 2 decimal places")
        BigDecimal actualAmount
) {}
