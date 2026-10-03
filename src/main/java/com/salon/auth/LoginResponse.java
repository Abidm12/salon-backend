package com.salon.auth;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInMs,
        String email,
        String fullName
) {}
