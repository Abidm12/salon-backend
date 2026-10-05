package com.salon.staff;

import java.time.Instant;

/** Admin view of a staff member. There is no public staff endpoint. */
public record StaffResponse(
        Long id,
        String fullName,
        String phone,
        String designation,
        String notes,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    static StaffResponse from(Staff s) {
        return new StaffResponse(
                s.getId(), s.getFullName(), s.getPhone(), s.getDesignation(), s.getNotes(),
                s.isActive(), s.getCreatedAt(), s.getUpdatedAt());
    }
}
