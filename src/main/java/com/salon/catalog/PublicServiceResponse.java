package com.salon.catalog;

/**
 * Public view of a service. Deliberately has NO price field:
 * prices are admin-only. Do not add one (PublicServiceResponseTest guards this).
 */
public record PublicServiceResponse(
        Long id,
        String name,
        String description,
        int durationMinutes
) {
    static PublicServiceResponse from(SalonService s) {
        return new PublicServiceResponse(s.getId(), s.getName(), s.getDescription(), s.getDurationMinutes());
    }
}
