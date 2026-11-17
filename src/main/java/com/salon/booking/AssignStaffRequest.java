package com.salon.booking;

import jakarta.validation.constraints.NotNull;

public record AssignStaffRequest(@NotNull Long staffId, Boolean force) {}
