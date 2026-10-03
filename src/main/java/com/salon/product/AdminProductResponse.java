package com.salon.product;

import java.math.BigDecimal;
import java.time.Instant;

/** Admin view: includes price, stock and internal fields. */
public record AdminProductResponse(
        Long id,
        String name,
        String description,
        String category,
        BigDecimal price,
        String imageUrl,
        String modelUrl,
        int stockQuantity,
        int lowStockThreshold,
        boolean lowStock,
        boolean active,
        int displayOrder,
        Instant createdAt,
        Instant updatedAt
) {
    static AdminProductResponse from(Product p) {
        return new AdminProductResponse(
                p.getId(), p.getName(), p.getDescription(), p.getCategory(), p.getPrice(),
                p.getImageUrl(), p.getModelUrl(), p.getStockQuantity(), p.getLowStockThreshold(),
                p.isLowStock(), p.isActive(), p.getDisplayOrder(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
