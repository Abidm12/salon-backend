package com.salon.product;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * One stock change. For STOCK_IN / STOCK_OUT, {@code quantity} is how many units (must be at least 1).
 * For ADJUSTMENT, {@code quantity} is the new total on the shelf (0 is allowed).
 */
public record StockAdjustmentRequest(
        @NotNull StockMovementType type,
        @NotNull @Min(0) @Max(1_000_000) Integer quantity,
        @Size(max = 255) String note
) {}
