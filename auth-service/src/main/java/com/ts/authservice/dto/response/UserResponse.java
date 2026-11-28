package com.ts.authservice.dto.response;

import com.ts.authservice.entity.Role;
import com.ts.authservice.entity.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        Role role,
        UserStatus status,
        Instant emailVerifiedAt,
        Instant createdAt
) {
}