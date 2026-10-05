package com.salon.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Admin create/update payload. {@code active} defaults to true when omitted. Blank phone is stored as null. */
public record StaffRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Pattern(regexp = "^$|^[0-9+\\-\\s]{7,20}$", message = "must be a valid phone number")
        String phone,
        @Size(max = 120) String designation,
        @Size(max = 500) String notes,
        Boolean active
) {}
