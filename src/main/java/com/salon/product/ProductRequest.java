package com.salon.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Admin create/update payload. Stock is NOT part of this: it starts at 0 and
 * changes only via POST /api/admin/products/{id}/stock so every change is logged.
 * {@code active} defaults to true, {@code displayOrder} to 0, {@code lowStockThreshold} to 5.
 */
public record ProductRequest(
        @NotBlank @Size(max = 150) String name,
        @Size(max = 1000) String description,
        @Size(max = 80) String category,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @Size(max = 500) String imageUrl,
        @Size(max = 500) String modelUrl,
        @Min(0) Integer lowStockThreshold,
        Boolean active,
        @Min(0) Integer displayOrder
) {}
