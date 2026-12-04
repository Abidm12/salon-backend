package com.salon.booking;

import jakarta.validation.constraints.Size;

/** The reason is saved as an internal note for the team; the customer is not messaged automatically. */
public record RejectRequest(@Size(max = 500) String reason) {}
