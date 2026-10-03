package com.salon.catalog;

import jakarta.validation.constraints.NotNull;

public record ActiveRequest(@NotNull Boolean active) {}
