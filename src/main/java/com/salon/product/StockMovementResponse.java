package com.salon.product;

import java.time.Instant;

public record StockMovementResponse(
        Long id,
        Long productId,
        StockMovementType type,
        int quantityChange,
        int quantityAfter,
        String note,
        String createdBy,
        Instant createdAt
) {
    static StockMovementResponse from(StockMovement m) {
        return new StockMovementResponse(
                m.getId(), m.getProduct().getId(), m.getType(), m.getQuantityChange(),
                m.getQuantityAfter(), m.getNote(), m.getCreatedBy(), m.getCreatedAt());
    }
}
