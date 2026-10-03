package com.salon.product;

/**
 * Public view of a product (showcase only). Deliberately has NO price and NO stock
 * information: both are admin-only. Do not add them (PublicProductResponseTest guards this).
 */
public record PublicProductResponse(
        Long id,
        String name,
        String description,
        String category,
        String imageUrl,
        String modelUrl
) {
    static PublicProductResponse from(Product p) {
        return new PublicProductResponse(
                p.getId(), p.getName(), p.getDescription(), p.getCategory(), p.getImageUrl(), p.getModelUrl());
    }
}
