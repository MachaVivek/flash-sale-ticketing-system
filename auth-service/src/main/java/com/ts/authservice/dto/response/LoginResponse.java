package com.ts.authservice.dto.response;

public record LoginResponse(
        String accessToken,
        long expiresIn,
        UserResponse user
) {
}