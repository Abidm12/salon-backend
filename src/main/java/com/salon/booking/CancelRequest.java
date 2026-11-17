package com.salon.booking;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CancelRequest(@NotNull CancelledBy cancelledBy, @Size(max = 500) String reason) {}
