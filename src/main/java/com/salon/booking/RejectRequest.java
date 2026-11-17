package com.salon.booking;

import jakarta.validation.constraints.Size;

/** Shown to the customer in the rejection message, so keep it short and polite. */
public record RejectRequest(@Size(max = 500) String reason) {}
