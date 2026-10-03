package com.salon.catalog;

import java.math.BigDecimal;
import java.time.Instant;

/** Admin view: includes price and internal fields. */
public record AdminServiceResponse(
        Long id,
        String name,
        String description,
        int durationMinutes,
        BigDecimal price,
        boolean active,
        int displayOrder,
        Instant createdAt,
        Instant updatedAt
) {
    static AdminServiceResponse from(SalonService s) {
        return new AdminServiceResponse(
                s.getId(), s.getName(), s.getDescription(), s.getDurationMinutes(), s.getPrice(),
                s.isActive(), s.getDisplayOrder(), s.getCreatedAt(), s.getUpdatedAt());
    }
}
