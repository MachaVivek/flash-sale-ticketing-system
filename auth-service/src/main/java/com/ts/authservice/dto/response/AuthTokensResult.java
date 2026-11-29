package com.ts.authservice.dto.response;

public record AuthTokensResult(
        LoginResponse response,
        String rawRefreshToken
) {
}